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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerLogoutTest {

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
    void logout_effaceLeCookieEtRendLAncienRefreshInutilisable() throws Exception {
        String username = creerUtilisateur();
        usernamesCrees.add(username);

        Cookie cookieInitial = loginEtRecupererCookie(username);

        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout").cookie(cookieInitial))
                .andExpect(status().isNoContent())
                .andReturn();

        Cookie cookieEfface = logoutResult.getResponse().getCookie("refreshToken");
        assertThat(cookieEfface).isNotNull();
        assertThat(cookieEfface.getMaxAge()).isEqualTo(0);

        mockMvc.perform(post("/api/auth/refresh").cookie(cookieInitial))
                .andExpect(status().isUnauthorized());

        RefreshToken token = refreshTokenRepository.findByTokenHash(
                refreshTokenGenerator.hash(cookieInitial.getValue())).orElseThrow();
        assertThat(token.getRevokedAt()).isNotNull();
    }

    private Cookie loginEtRecupererCookie(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andExpect(status().isOk())
                .andReturn();
        return result.getResponse().getCookie("refreshToken");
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
