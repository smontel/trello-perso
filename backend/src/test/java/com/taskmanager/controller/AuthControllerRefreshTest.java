package com.taskmanager.controller;

import com.taskmanager.entity.RefreshToken;
import com.taskmanager.entity.User;
import com.taskmanager.repository.RefreshTokenRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.RefreshTokenGenerator;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerRefreshTest {

    private static final String MOT_DE_PASSE = "MotDePasse123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RefreshTokenGenerator refreshTokenGenerator;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final List<String> usernamesCrees = new ArrayList<>();

    @AfterEach
    void nettoyage() {
        for (String username : usernamesCrees) {
            userRepository.findByUsername(username).ifPresent(user -> {
                refreshTokenRepository.findByUserId(user.getId()).forEach(refreshTokenRepository::delete);
                userRepository.delete(user);
            });
        }
        usernamesCrees.clear();
    }

    @Test
    void login_posesUnCookieAvecLesBonsAttributs() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpsLogin(username)))
                .andExpect(status().isOk())
                .andReturn();

        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("refreshToken=");
        assertThat(setCookie).containsIgnoringCase("HttpOnly");
        assertThat(setCookie).contains("SameSite=Strict");
        assertThat(setCookie).contains("Path=/api/auth");
    }

    @Test
    void refresh_faitTournerLeCookieEtRevoqueLAncienTokenEnBase() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);

        Cookie cookieInitial = loginEtRecupererCookie(username);

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh").cookie(cookieInitial))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookieNouveau = refreshResult.getResponse().getCookie("refreshToken");

        assertThat(cookieNouveau.getValue()).isNotEqualTo(cookieInitial.getValue());

        RefreshToken ancien = refreshTokenRepository.findByTokenHash(
                refreshTokenGenerator.hash(cookieInitial.getValue())).orElseThrow();
        RefreshToken nouveau = refreshTokenRepository.findByTokenHash(
                refreshTokenGenerator.hash(cookieNouveau.getValue())).orElseThrow();

        assertThat(ancien.getRevokedAt()).isNotNull();
        assertThat(nouveau.getRevokedAt()).isNull();
    }

    @Test
    void refresh_reutilisationDUnTokenDejaRevoqueRevoqueTouteLaFamille() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);

        Cookie cookieA = loginEtRecupererCookie(username);

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh").cookie(cookieA))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookieB = refreshResult.getResponse().getCookie("refreshToken");

        mockMvc.perform(post("/api/auth/refresh").cookie(cookieA))
                .andExpect(status().isUnauthorized());

        RefreshToken tokenA = refreshTokenRepository.findByTokenHash(
                refreshTokenGenerator.hash(cookieA.getValue())).orElseThrow();
        RefreshToken tokenB = refreshTokenRepository.findByTokenHash(
                refreshTokenGenerator.hash(cookieB.getValue())).orElseThrow();

        assertThat(tokenA.getRevokedAt()).isNotNull();
        assertThat(tokenB.getRevokedAt()).isNotNull();
    }

    @Test
    void refresh_rotationConcurrenteRevoqueTouteLaFamilleYComprisLeGagnant() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);

        Cookie cookieInitial = loginEtRecupererCookie(username);

        CyclicBarrier depart = new CyclicBarrier(2);
        AtomicInteger nb200 = new AtomicInteger();
        AtomicInteger nb401 = new AtomicInteger();

        Runnable tentativeRefresh = () -> {
            try {
                depart.await();
                int statusCode = mockMvc.perform(post("/api/auth/refresh").cookie(cookieInitial))
                        .andReturn().getResponse().getStatus();
                if (statusCode == 200) {
                    nb200.incrementAndGet();
                } else if (statusCode == 401) {
                    nb401.incrementAndGet();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };

        Thread t1 = new Thread(tentativeRefresh);
        Thread t2 = new Thread(tentativeRefresh);
        t1.start();
        t2.start();
        t1.join();
        t2.join();

        assertThat(nb200.get()).isEqualTo(1);
        assertThat(nb401.get()).isEqualTo(1);

        User user = userRepository.findByUsername(username).orElseThrow();
        List<RefreshToken> tokens = refreshTokenRepository.findByUserId(user.getId());

        assertThat(tokens).isNotEmpty();
        assertThat(tokens).allSatisfy(token -> assertThat(token.getRevokedAt()).isNotNull());
    }

    @Test
    void refresh_401SiTokenExpire() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);
        User user = userRepository.findByUsername(username).orElseThrow();

        String rawToken = creerRefreshTokenDirect(user, LocalDateTime.now().minusDays(1));

        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refreshToken", rawToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_401SiCompteDesactive() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);
        User user = userRepository.findByUsername(username).orElseThrow();
        user.setEnabled(false);
        userRepository.save(user);

        String rawToken = creerRefreshTokenDirect(user, LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refreshToken", rawToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_401SiCookieAbsent() throws Exception {
        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }

    private String creerRefreshTokenDirect(User user, LocalDateTime expiresAt) {
        String raw = refreshTokenGenerator.generate();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(refreshTokenGenerator.hash(raw));
        token.setFamilyId(UUID.randomUUID());
        token.setExpiresAt(expiresAt);

        refreshTokenRepository.save(token);
        return raw;
    }

    private Cookie loginEtRecupererCookie(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpsLogin(username)))
                .andExpect(status().isOk())
                .andReturn();
        return result.getResponse().getCookie("refreshToken");
    }

    private String corpsLogin(String username) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE);
    }

    private String creerUtilisateur() {
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setFirstName("Prenom");
        user.setLastName("Nom");
        user.setPassword(passwordEncoder.encode(MOT_DE_PASSE));
        userRepository.save(user);
        return username;
    }
}
