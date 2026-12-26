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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ColumnControllerTest {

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
    void creerColonne_201EnFinDeListeAPositionPlus1000() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);

        mockMvc.perform(post("/api/boards/" + boardId + "/columns")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Quatrième colonne\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Quatrième colonne"))
                .andExpect(jsonPath("$.position").value(4000));
    }

    @Test
    void creerColonne_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);
        Long boardId = creerBoardAvecColonnes(workspaceId);

        mockMvc.perform(post("/api/boards/" + boardId + "/columns")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Interdite\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void renommerColonne_200SiVersionCorrecte() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(patch("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renommée\",\"version\":%d}".formatted(colonne.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renommée"));
    }

    @Test
    void renommerColonne_409SiVersionPerimee() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        long versionPerimee = colonne.getVersion();
        String accessToken = login(owner);

        mockMvc.perform(patch("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Premier renommage\",\"version\":%d}".formatted(versionPerimee)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Second renommage\",\"version\":%d}".formatted(versionPerimee)))
                .andExpect(status().isConflict());
    }

    @Test
    void deplacerColonne_200AuDebut() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn derniere = colonnes.get(2);

        mockMvc.perform(patch("/api/columns/" + derniere.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":null,\"version\":%d}".formatted(derniere.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardColumns[0].id").value(derniere.getId()));
    }

    @Test
    void deplacerColonne_200AuMilieu() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn premiere = colonnes.get(0);
        TaskColumn deuxieme = colonnes.get(1);
        TaskColumn derniere = colonnes.get(2);

        mockMvc.perform(patch("/api/columns/" + derniere.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":%d,\"version\":%d}".formatted(premiere.getId(), derniere.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardColumns[1].id").value(derniere.getId()))
                .andExpect(jsonPath("$.boardColumns[2].id").value(deuxieme.getId()));
    }

    @Test
    void deplacerColonne_200ALaFin() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn premiere = colonnes.get(0);
        TaskColumn derniere = colonnes.get(2);

        mockMvc.perform(patch("/api/columns/" + premiere.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":%d,\"version\":%d}".formatted(derniere.getId(), premiere.getVersion())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardColumns[2].id").value(premiere.getId()));
    }

    @Test
    void deplacerColonne_400SiPreviousColumnIdEstLaColonneElleMeme() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(patch("/api/columns/" + colonne.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":%d,\"version\":%d}".formatted(colonne.getId(), colonne.getVersion())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deplacerColonne_409SiVersionPerimee() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(2);

        mockMvc.perform(patch("/api/columns/" + colonne.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":null,\"version\":%d}".formatted(colonne.getVersion() + 1)))
                .andExpect(status().isConflict());
    }

    @Test
    void deplacerColonne_renumeroteToutesLesColonnesQuandPlusDePlaceSansIncrementerLeurVersion() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        TaskColumn colA = colonnes.get(0);
        TaskColumn colB = colonnes.get(1);
        TaskColumn colC = colonnes.get(2);

        colA.setPosition(1);
        colB.setPosition(2);
        colA = taskColumnRepository.saveAndFlush(colA);
        colB = taskColumnRepository.saveAndFlush(colB);
        long versionAAvant = colA.getVersion();
        long versionBAvant = colB.getVersion();

        mockMvc.perform(patch("/api/columns/" + colC.getId() + "/move")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previousColumnId\":%d,\"version\":%d}".formatted(colA.getId(), colC.getVersion())))
                .andExpect(status().isOk());

        TaskColumn colAApres = taskColumnRepository.findById(colA.getId()).orElseThrow();
        TaskColumn colBApres = taskColumnRepository.findById(colB.getId()).orElseThrow();
        TaskColumn colCApres = taskColumnRepository.findById(colC.getId()).orElseThrow();

        assertThat(colAApres.getPosition()).isEqualTo(1000);
        assertThat(colBApres.getPosition()).isEqualTo(2000);
        assertThat(colCApres.getPosition()).isEqualTo(1500);
        assertThat(colAApres.getVersion()).isEqualTo(versionAAvant);
        assertThat(colBApres.getVersion()).isEqualTo(versionBAvant);
    }

    @Test
    void deplacerColonne_simultanementVersLeMemeEmplacement_neDonnePasLaMemePosition() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        Long colBId = colonnes.get(1).getId();
        Long colCId = colonnes.get(2).getId();
        String accessToken = login(owner);

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();

        Runnable deplacerB = () -> deplacerAuDebutVersLeDebut(accessToken, colBId, depart, succes);
        Runnable deplacerC = () -> deplacerAuDebutVersLeDebut(accessToken, colCId, depart, succes);

        Thread t1 = new Thread(deplacerB);
        Thread t2 = new Thread(deplacerC);
        t1.start();
        t2.start();
        depart.countDown();
        t1.join();
        t2.join();

        assertThat(succes.get()).isEqualTo(2);

        TaskColumn colBApres = taskColumnRepository.findById(colBId).orElseThrow();
        TaskColumn colCApres = taskColumnRepository.findById(colCId).orElseThrow();
        assertThat(colBApres.getPosition()).isNotEqualTo(colCApres.getPosition());
    }

    @Test
    void deuxCreationsSimultaneesDeColonnes_neDonnentPasLaMemePosition() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        String accessToken = login(owner);

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();

        Runnable creer = () -> creerColonneConcurrente(accessToken, boardId, depart, succes);

        Thread t1 = new Thread(creer);
        Thread t2 = new Thread(creer);
        t1.start();
        t2.start();
        depart.countDown();
        t1.join();
        t2.join();

        assertThat(succes.get()).isEqualTo(2);

        List<TaskColumn> colonnesApres = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        assertThat(colonnesApres).hasSize(5);
        Set<Integer> positions = colonnesApres.stream().map(TaskColumn::getPosition).collect(Collectors.toSet());
        assertThat(positions).hasSize(5);
    }

    @Test
    void supprimerColonne_204SiAdminPlus() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(delete("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(taskColumnRepository.findById(colonne.getId())).isEmpty();
    }

    @Test
    void supprimerColonne_cascadeSupprimeSesCartes() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        Card carte = new Card();
        carte.setName("Carte");
        carte.setPosition(1000);
        carte.setTaskColumn(colonne);
        cardRepository.save(carte);

        mockMvc.perform(delete("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(cardRepository.findById(carte.getId())).isEmpty();
    }

    @Test
    void supprimerColonne_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        mockMvc.perform(delete("/api/columns/" + colonne.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre)))
                .andExpect(status().isForbidden());
    }

    private void deplacerAuDebutVersLeDebut(String accessToken, Long columnId, CountDownLatch depart, AtomicInteger succes) {
        try {
            long version = taskColumnRepository.findById(columnId).orElseThrow().getVersion();
            depart.await();
            int statusCode = mockMvc.perform(patch("/api/columns/" + columnId + "/move")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"previousColumnId\":null,\"version\":%d}".formatted(version)))
                    .andReturn().getResponse().getStatus();
            if (statusCode == 200) {
                succes.incrementAndGet();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void creerColonneConcurrente(String accessToken, Long boardId, CountDownLatch depart, AtomicInteger succes) {
        try {
            depart.await();
            int statusCode = mockMvc.perform(post("/api/boards/" + boardId + "/columns")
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

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
