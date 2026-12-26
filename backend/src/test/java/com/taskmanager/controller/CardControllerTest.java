package com.taskmanager.controller;

import com.taskmanager.entity.Board;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.User;
import com.taskmanager.entity.Workspace;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.repository.BoardRepository;
import com.taskmanager.repository.CardRepository;
import com.taskmanager.repository.RefreshTokenRepository;
import com.taskmanager.repository.TaskColumnRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import com.taskmanager.repository.WorkspaceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CardControllerTest {

    private static final String MOT_DE_PASSE = "MotDePasse123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Autowired
    private WorkspaceMembershipRepository workspaceMembershipRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private TaskColumnRepository taskColumnRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final List<String> usernamesCrees = new ArrayList<>();
    private final List<Long> workspaceIdsCreees = new ArrayList<>();

    @AfterEach
    void nettoyage() {
        for (Long workspaceId : workspaceIdsCreees) {
            workspaceRepository.findById(workspaceId).ifPresent(workspaceRepository::delete);
        }
        workspaceIdsCreees.clear();

        for (String username : usernamesCrees) {
            userRepository.findByUsername(username).ifPresent(user -> {
                refreshTokenRepository.findByUserId(user.getId()).forEach(refreshTokenRepository::delete);
                userRepository.delete(user);
            });
        }
        usernamesCrees.clear();
    }

    @Test
    void creerCarte_201EnFinDeColonne() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        creerCarte(colonne, "Carte existante", 1000);

        mockMvc.perform(post("/api/columns/" + colonne.getId() + "/cards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Nouvelle carte\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Nouvelle carte"))
                .andExpect(jsonPath("$.position").value(2000));
    }

    @Test
    void creerCarte_403SiNonMembre() throws Exception {
        String owner = creerUtilisateur();
        String etranger = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(post("/api/columns/" + colonne.getId() + "/cards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(etranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Interdite\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void obtenirCarte_200() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteId = creerCarte(colonne, "Ma carte", 1000);

        mockMvc.perform(get("/api/cards/" + carteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ma carte"));
    }

    @Test
    void obtenirCarte_404SiInexistante() throws Exception {
        String owner = creerUtilisateur();

        mockMvc.perform(get("/api/cards/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void modifierCarte_200SiVersionCorrecte() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carte = cardRepository.findById(creerCarte(colonne, "Avant", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Après\",\"version\":%d}".formatted(carte.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Après"));
    }

    @Test
    void modifierCarte_409SiVersionPerimee() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteId = creerCarte(colonne, "Avant", 1000);
        Card carte = cardRepository.findById(carteId).orElseThrow();
        long versionPerimee = carte.getVersion();
        String accessToken = login(owner);

        mockMvc.perform(patch("/api/cards/" + carteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Premier\",\"version\":%d}".formatted(versionPerimee)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/cards/" + carteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Second\",\"version\":%d}".formatted(versionPerimee)))
                .andExpect(status().isConflict());
    }

    @Test
    void supprimerCarte_204() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteId = creerCarte(colonne, "À supprimer", 1000);

        mockMvc.perform(delete("/api/cards/" + carteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(cardRepository.findById(carteId)).isEmpty();
    }

    @Test
    void deplacerCarte_200AuDebutDeLaColonneCible() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteExistanteId = creerCarte(colonne, "Existante", 1000);
        Card carteADeplacer = cardRepository.findById(creerCarte(colonne, "À déplacer", 2000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carteADeplacer.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonne.getId(), carteADeplacer.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columnCards[0].id").value(carteADeplacer.getId()))
                .andExpect(jsonPath("$.columnCards[1].id").value(carteExistanteId));
    }

    @Test
    void deplacerCarte_200AuMilieu() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteAId = creerCarte(colonne, "A", 1000);
        Long carteBId = creerCarte(colonne, "B", 2000);
        Card carteC = cardRepository.findById(creerCarte(colonne, "C", 3000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carteC.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":%d,\"version\":%d}"
                                .formatted(colonne.getId(), carteAId, carteC.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columnCards[0].id").value(carteAId))
                .andExpect(jsonPath("$.columnCards[1].id").value(carteC.getId()))
                .andExpect(jsonPath("$.columnCards[2].id").value(carteBId));
    }

    @Test
    void deplacerCarte_200ALaFin() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carteA = cardRepository.findById(creerCarte(colonne, "A", 1000)).orElseThrow();
        Long carteBId = creerCarte(colonne, "B", 2000);

        mockMvc.perform(patch("/api/cards/" + carteA.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":%d,\"version\":%d}"
                                .formatted(colonne.getId(), carteBId, carteA.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columnCards[1].id").value(carteA.getId()));
    }

    @Test
    void deplacerCarte_200VersUneAutreColonneDuMemeBoard() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn colonneSource = colonnes.get(0);
        TaskColumn colonneCible = colonnes.get(1);
        Card carte = cardRepository.findById(creerCarte(colonneSource, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonneCible.getId(), carte.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movedCard.columnId").value(colonneCible.getId()));

        assertThat(cardRepository.findByTaskColumnIdOrderByPosition(colonneSource.getId())).isEmpty();
        assertThat(cardRepository.findByTaskColumnIdOrderByPosition(colonneCible.getId())).hasSize(1);
    }

    @Test
    void deplacerCarte_400SiColonneCibleDUnAutreBoard() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId1 = creerBoardAvecColonnes(workspaceId);
        Long boardId2 = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonneSource = taskColumnRepository.findByBoardIdOrderByPosition(boardId1).get(0);
        TaskColumn colonneAutreBoard = taskColumnRepository.findByBoardIdOrderByPosition(boardId2).get(0);
        Card carte = cardRepository.findById(creerCarte(colonneSource, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonneAutreBoard.getId(), carte.getVersion())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deplacerCarte_400SiPreviousCardIdEstLaCarteElleMeme() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carte = cardRepository.findById(creerCarte(colonne, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":%d,\"version\":%d}"
                                .formatted(colonne.getId(), carte.getId(), carte.getVersion())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deplacerCarte_404SiColonneCibleInexistante() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carte = cardRepository.findById(creerCarte(colonne, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":999999,\"previousCardId\":null,\"version\":%d}"
                                .formatted(carte.getVersion())))
                .andExpect(status().isNotFound());
    }

    @Test
    void deplacerCarte_404SiCarteInexistante() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(patch("/api/cards/999999/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":0}".formatted(colonne.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void deplacerCarte_403SiNonMembre() throws Exception {
        String owner = creerUtilisateur();
        String etranger = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carte = cardRepository.findById(creerCarte(colonne, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(etranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonne.getId(), carte.getVersion())))
                .andExpect(status().isForbidden());
    }

    @Test
    void deplacerCarte_409SiVersionPerimee() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Card carte = cardRepository.findById(creerCarte(colonne, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonne.getId(), carte.getVersion() + 1)))
                .andExpect(status().isConflict());
    }

    @Test
    void deplacerCarte_409SiPreviousCardIdNExistePlusDansLaColonneCible() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn colonneSource = colonnes.get(0);
        TaskColumn colonneCible = colonnes.get(1);
        Card carte = cardRepository.findById(creerCarte(colonneSource, "Carte", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carte.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":999999,\"version\":%d}"
                                .formatted(colonneCible.getId(), carte.getVersion())))
                .andExpect(status().isConflict());
    }

    @Test
    void deplacerCarte_renumeroteSansIncrementerLaVersionDesCartesNonDeplacees() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        Card carteA = cardRepository.findById(creerCarte(colonne, "A", 1000)).orElseThrow();
        Card carteB = cardRepository.findById(creerCarte(colonne, "B", 2000)).orElseThrow();
        carteA.setPosition(1);
        carteB.setPosition(2);
        carteA = cardRepository.saveAndFlush(carteA);
        carteB = cardRepository.saveAndFlush(carteB);
        long versionAAvant = carteA.getVersion();
        long versionBAvant = carteB.getVersion();

        TaskColumn autreColonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(1);
        Card carteC = cardRepository.findById(creerCarte(autreColonne, "C", 1000)).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carteC.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":%d,\"version\":%d}"
                                .formatted(colonne.getId(), carteA.getId(), carteC.getVersion())))
                .andExpect(status().isOk());

        Card carteAApres = cardRepository.findById(carteA.getId()).orElseThrow();
        Card carteBApres = cardRepository.findById(carteB.getId()).orElseThrow();
        Card carteCApres = cardRepository.findById(carteC.getId()).orElseThrow();

        assertThat(carteAApres.getPosition()).isEqualTo(1000);
        assertThat(carteBApres.getPosition()).isEqualTo(2000);
        assertThat(carteCApres.getPosition()).isEqualTo(1500);
        assertThat(carteAApres.getVersion()).isEqualTo(versionAAvant);
        assertThat(carteBApres.getVersion()).isEqualTo(versionBAvant);
    }

    @Test
    void deplacerCarte_laCarteResteBienPresenteApresUnChangementDeColonne() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn colonneSource = colonnes.get(0);
        TaskColumn colonneCible = colonnes.get(1);
        Long carteId = creerCarte(colonneSource, "Carte", 1000);
        Card carte = cardRepository.findById(carteId).orElseThrow();

        mockMvc.perform(patch("/api/cards/" + carteId + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                .formatted(colonneCible.getId(), carte.getVersion())))
                .andExpect(status().isOk());

        assertThat(cardRepository.findById(carteId)).isPresent();
        assertThat(cardRepository.findById(carteId).orElseThrow().getTaskColumn().getId()).isEqualTo(colonneCible.getId());
    }

    @Test
    void deplacerCarte_versUneColonneVideADeux_neDonnePasLaMemePosition() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn colonneA = colonnes.get(0);
        TaskColumn colonneB = colonnes.get(1);
        TaskColumn colonneVide = colonnes.get(2);
        Card carte1 = cardRepository.findById(creerCarte(colonneA, "Carte 1", 1000)).orElseThrow();
        Card carte2 = cardRepository.findById(creerCarte(colonneB, "Carte 2", 1000)).orElseThrow();
        String accessToken = login(owner);

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();

        Runnable deplacer1 = () -> deplacerVersColonne(accessToken, carte1.getId(), colonneVide.getId(),
                carte1.getVersion(), depart, succes);
        Runnable deplacer2 = () -> deplacerVersColonne(accessToken, carte2.getId(), colonneVide.getId(),
                carte2.getVersion(), depart, succes);

        Thread t1 = new Thread(deplacer1);
        Thread t2 = new Thread(deplacer2);
        t1.start();
        t2.start();
        depart.countDown();
        t1.join();
        t2.join();

        assertThat(succes.get()).isEqualTo(2);

        List<Card> cartesDansColonneVide = cardRepository.findByTaskColumnIdOrderByPosition(colonneVide.getId());
        assertThat(cartesDansColonneVide).hasSize(2);
        Set<Integer> positions = cartesDansColonneVide.stream().map(Card::getPosition).collect(Collectors.toSet());
        assertThat(positions).hasSize(2);
    }

    @Test
    void deuxCreationsSimultaneesDeCartes_neDonnentPasLaMemePosition() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        String accessToken = login(owner);

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();

        Runnable creer = () -> creerCarteConcurrente(accessToken, colonne.getId(), depart, succes);

        Thread t1 = new Thread(creer);
        Thread t2 = new Thread(creer);
        t1.start();
        t2.start();
        depart.countDown();
        t1.join();
        t2.join();

        assertThat(succes.get()).isEqualTo(2);

        List<Card> cartesApres = cardRepository.findByTaskColumnIdOrderByPosition(colonne.getId());
        assertThat(cartesApres).hasSize(2);
        Set<Integer> positions = cartesApres.stream().map(Card::getPosition).collect(Collectors.toSet());
        assertThat(positions).hasSize(2);
    }

    @Test
    void supprimerWorkspace_cascadeJusquAuxCartes() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        Long carteId = creerCarte(colonne, "Carte", 1000);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(workspaceRepository.findById(workspaceId)).isEmpty();
        assertThat(boardRepository.findById(boardId)).isEmpty();
        assertThat(taskColumnRepository.findById(colonne.getId())).isEmpty();
        assertThat(cardRepository.findById(carteId)).isEmpty();
        assertThat(workspaceMembershipRepository.findByWorkspaceId(workspaceId)).isEmpty();

        workspaceIdsCreees.remove(workspaceId);
    }

    private void deplacerVersColonne(String accessToken, Long cardId, Long targetColumnId, Long version,
                                      CountDownLatch depart, AtomicInteger succes) {
        try {
            depart.await();
            int statusCode = mockMvc.perform(patch("/api/cards/" + cardId + "/move")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"targetColumnId\":%d,\"previousCardId\":null,\"version\":%d}"
                                    .formatted(targetColumnId, version)))
                    .andReturn().getResponse().getStatus();
            if (statusCode == 200) {
                succes.incrementAndGet();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void creerCarteConcurrente(String accessToken, Long columnId, CountDownLatch depart, AtomicInteger succes) {
        try {
            depart.await();
            int statusCode = mockMvc.perform(post("/api/columns/" + columnId + "/cards")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Concurrente\"}"))
                    .andReturn().getResponse().getStatus();
            if (statusCode == 201) {
                succes.incrementAndGet();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String creerUtilisateur() {
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        usernamesCrees.add(username);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setFirstName("Prenom");
        user.setLastName("Nom");
        user.setPassword(passwordEncoder.encode(MOT_DE_PASSE));
        userRepository.save(user);
        return username;
    }

    private Long creerWorkspaceAvecOwner(String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername).orElseThrow();

        Workspace workspace = new Workspace();
        workspace.setName("Workspace de test");
        workspaceRepository.save(workspace);
        workspaceIdsCreees.add(workspace.getId());

        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setWorkspace(workspace);
        membership.setUser(owner);
        membership.setRole(WorkspaceRole.OWNER);
        workspaceMembershipRepository.save(membership);

        return workspace.getId();
    }

    private void ajouterMembre(Long workspaceId, String username, WorkspaceRole role) {
        Workspace workspace = workspaceRepository.findById(workspaceId).orElseThrow();
        User user = userRepository.findByUsername(username).orElseThrow();

        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setWorkspace(workspace);
        membership.setUser(user);
        membership.setRole(role);
        workspaceMembershipRepository.save(membership);
    }

    private Long creerBoardAvecColonnes(Long workspaceId) {
        Workspace workspace = workspaceRepository.findById(workspaceId).orElseThrow();

        Board board = new Board();
        board.setName("Board de test");
        board.setWorkspace(workspace);
        boardRepository.save(board);

        int position = 1000;
        for (String nomColonne : new String[]{"À faire", "En cours", "Terminé"}) {
            TaskColumn colonne = new TaskColumn();
            colonne.setName(nomColonne);
            colonne.setPosition(position);
            colonne.setBoard(board);
            taskColumnRepository.save(colonne);
            position += 1000;
        }

        return board.getId();
    }

    private Long creerCarte(TaskColumn colonne, String nom, int position) {
        Card carte = new Card();
        carte.setName(nom);
        carte.setPosition(position);
        carte.setTaskColumn(colonne);
        cardRepository.save(carte);
        return carte.getId();
    }

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
