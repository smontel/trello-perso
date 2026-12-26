package com.taskmanager.repository;

import com.taskmanager.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void existsByUsername_distingueUnUsernameExistantDUnInconnu() {
        userRepository.save(creerUser("alice", "alice@example.com"));

        assertThat(userRepository.existsByUsername("alice")).isTrue();
        assertThat(userRepository.existsByUsername("inconnu")).isFalse();
    }

    @Test
    void existsByEmail_distingueUnEmailExistantDUnInconnu() {
        userRepository.save(creerUser("bob", "bob@example.com"));

        assertThat(userRepository.existsByEmail("bob@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("inconnu@example.com")).isFalse();
    }

    private User creerUser(String username, String email) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFirstName("Prenom");
        user.setLastName("Nom");
        user.setPassword("hash-bcrypt");
        return user;
    }
}
