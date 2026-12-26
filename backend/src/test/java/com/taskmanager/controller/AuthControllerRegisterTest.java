package com.taskmanager.controller;

import com.taskmanager.dto.auth.RegisterRequestDto;
import com.taskmanager.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerRegisterTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private final List<String> usernamesCrees = new ArrayList<>();

    @AfterEach
    void nettoyage() {
        usernamesCrees.forEach(username ->
                userRepository.findByUsername(username).ifPresent(userRepository::delete));
        usernamesCrees.clear();
    }

    @Test
    void register_201AvecUserDtoEtSansMotDePasse() throws Exception {
        RegisterRequestDto dto = creerDtoValide();
        usernamesCrees.add(dto.getUsername());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value(dto.getUsername()))
                .andExpect(jsonPath("$.email").value(dto.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void register_400SiEmailInvalide() throws Exception {
        RegisterRequestDto dto = creerDtoValide();
        dto.setEmail("pas-un-email");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_400SiPrenomTropLong() throws Exception {
        RegisterRequestDto dto = creerDtoValide();
        dto.setFirstName("a".repeat(101));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_409SiUsernameDejaPris() throws Exception {
        RegisterRequestDto dto = creerDtoValide();
        usernamesCrees.add(dto.getUsername());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());

        RegisterRequestDto doublon = creerDtoValide();
        doublon.setUsername(dto.getUsername());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doublon)))
                .andExpect(status().isConflict());
    }

    @Test
    void register_409SiEmailDejaPris() throws Exception {
        RegisterRequestDto dto = creerDtoValide();
        usernamesCrees.add(dto.getUsername());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());

        RegisterRequestDto doublon = creerDtoValide();
        usernamesCrees.add(doublon.getUsername());
        doublon.setEmail(dto.getEmail());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doublon)))
                .andExpect(status().isConflict());
    }

    @Test
    void register_409SiDeuxInscriptionsSimultaneesAvecLeMemeUsername() throws Exception {
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        usernamesCrees.add(username);

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger nbCrees = new AtomicInteger();
        AtomicInteger nbConflits = new AtomicInteger();

        Runnable tentativeInscription = () -> {
            try {
                RegisterRequestDto dto = creerDtoValide();
                dto.setUsername(username);
                depart.await();
                int statusCode = mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                        .andReturn().getResponse().getStatus();
                if (statusCode == 201) {
                    nbCrees.incrementAndGet();
                } else if (statusCode == 409) {
                    nbConflits.incrementAndGet();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };

        Thread t1 = new Thread(tentativeInscription);
        Thread t2 = new Thread(tentativeInscription);
        t1.start();
        t2.start();
        depart.countDown();
        t1.join();
        t2.join();

        assertThat(nbCrees.get()).isEqualTo(1);
        assertThat(nbConflits.get()).isEqualTo(1);
        assertThat(userRepository.existsByUsername(username)).isTrue();
    }

    private RegisterRequestDto creerDtoValide() {
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername(username);
        dto.setEmail(username + "@example.com");
        dto.setFirstName("Prenom");
        dto.setLastName("Nom");
        dto.setPassword("MotDePasse123");
        return dto;
    }
}
