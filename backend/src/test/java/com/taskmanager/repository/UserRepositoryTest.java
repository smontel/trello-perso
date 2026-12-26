package com.taskmanager.repository;

import com.taskmanager.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void existsByUsername_distingueUnUsernameExistantDUnInconnu() {
        User user = creerUser();

        assertThat(userRepository.existsByUsername(user.getUsername())).isTrue();
        assertThat(userRepository.existsByUsername("inconnu-" + UUID.randomUUID())).isFalse();
    }

    @Test
    void existsByEmail_distingueUnEmailExistantDUnInconnu() {
        User user = creerUser();

        assertThat(userRepository.existsByEmail(user.getEmail())).isTrue();
        assertThat(userRepository.existsByEmail("inconnu-" + UUID.randomUUID() + "@example.com")).isFalse();
    }

    private User creerUser() {
        User user = new User();
        String username = "user-" + UUID.randomUUID();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setFirstName("Prenom");
        user.setLastName("Nom");
        user.setPassword("hash-bcrypt");
        return userRepository.save(user);
    }
}
