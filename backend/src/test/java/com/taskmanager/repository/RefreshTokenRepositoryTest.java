package com.taskmanager.repository;

import com.taskmanager.entity.RefreshToken;
import com.taskmanager.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RefreshTokenRepositoryTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findByTokenHash_retrouveLeTokenParSonHashEtRienSiInconnu() {
        User user = creerUser();
        refreshTokenRepository.save(creerToken(user, "hash-abc", UUID.randomUUID()));

        Optional<RefreshToken> trouve = refreshTokenRepository.findByTokenHash("hash-abc");

        assertThat(trouve).isPresent();
        assertThat(refreshTokenRepository.findByTokenHash("hash-inconnu")).isEmpty();
    }

    @Test
    void revokeFamily_neRevoqueQueLesTokensNonDejaRevoquesDeLaFamilleCiblee() {
        User user = creerUser();
        UUID famille = UUID.randomUUID();
        UUID autreFamille = UUID.randomUUID();

        RefreshToken actif = creerToken(user, "hash-actif", famille);
        RefreshToken dejaRevoque = creerToken(user, "hash-revoque", famille);
        LocalDateTime ancienneRevocation = LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.MICROS);
        dejaRevoque.setRevokedAt(ancienneRevocation);
        RefreshToken autreFamilleToken = creerToken(user, "hash-autre-famille", autreFamille);

        refreshTokenRepository.save(actif);
        refreshTokenRepository.save(dejaRevoque);
        refreshTokenRepository.save(autreFamilleToken);
        entityManager.flush();

        LocalDateTime maintenant = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        int nbRevoques = refreshTokenRepository.revokeFamily(famille, maintenant);
        entityManager.clear();

        assertThat(nbRevoques).isEqualTo(1);

        assertThat(refreshTokenRepository.findByTokenHash("hash-actif").orElseThrow().getRevokedAt())
                .isEqualTo(maintenant);
        assertThat(refreshTokenRepository.findByTokenHash("hash-revoque").orElseThrow().getRevokedAt())
                .isEqualTo(ancienneRevocation);
        assertThat(refreshTokenRepository.findByTokenHash("hash-autre-famille").orElseThrow().getRevokedAt())
                .isNull();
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

    private RefreshToken creerToken(User user, String tokenHash, UUID familyId) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setFamilyId(familyId);
        token.setExpiresAt(LocalDateTime.now().plusDays(7));
        return token;
    }
}
