package com.taskmanager.controller;

import com.taskmanager.entity.Board;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.CustomPriority;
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
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BoardControllerTest {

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

    @Autowired
    private EntityManagerFactory entityManagerFactory;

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
    void creerBoard_201AvecTroisColonnesParDefautAuxPositions1000_2000_3000() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/boards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mon board\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mon board"))
                .andExpect(jsonPath("$.columns.length()").value(3))
                .andExpect(jsonPath("$.columns[0].name").value("À faire"))
                .andExpect(jsonPath("$.columns[0].position").value(1000))
                .andExpect(jsonPath("$.columns[1].name").value("En cours"))
                .andExpect(jsonPath("$.columns[1].position").value(2000))
                .andExpect(jsonPath("$.columns[2].name").value("Terminé"))
                .andExpect(jsonPath("$.columns[2].position").value(3000));
    }

    @Test
    void creerBoard_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/boards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Interdit\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listerBoards_200() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        creerBoardAvecColonnes(workspaceId, "Board 1");
        creerBoardAvecColonnes(workspaceId, "Board 2");

        mockMvc.perform(get("/api/workspaces/" + workspaceId + "/boards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void obtenirBoard_200AvecColonnesEtCartesTrieesParPosition() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId, "Board");
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);

        creerCarte(colonne, "Carte B", 2000);
        creerCarte(colonne, "Carte A", 1000);

        mockMvc.perform(get("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].cards.length()").value(2))
                .andExpect(jsonPath("$.columns[0].cards[0].name").value("Carte A"))
                .andExpect(jsonPath("$.columns[0].cards[1].name").value("Carte B"));
    }

    @Test
    void obtenirBoard_peuDeRequetesSqlQuelQueSoitLeNombreDeColonnesEtDeCartes() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId, "Board");
        for (TaskColumn colonne : taskColumnRepository.findByBoardIdOrderByPosition(boardId)) {
            creerCarte(colonne, "Carte 1", 1000);
            creerCarte(colonne, "Carte 2", 2000);
            creerCarte(colonne, "Carte 3", 3000);
        }

        String accessToken = login(owner);

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        mockMvc.perform(get("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].cards.length()").value(3));

        long requetes = statistics.getPrepareStatementCount();
        assertThat(requetes).isLessThanOrEqualTo(6);
    }

    @Test
    void obtenirBoard_404SiInexistant() throws Exception {
        String owner = creerUtilisateur();

        mockMvc.perform(get("/api/boards/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void obtenirBoard_403SiNonMembre() throws Exception {
        String owner = creerUtilisateur();
        String etranger = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId, "Board privé");

        mockMvc.perform(get("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(etranger)))
                .andExpect(status().isForbidden());
    }

    @Test
    void renommerBoard_200SiAdminPlus() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId, "Avant");

        mockMvc.perform(patch("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Après\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Après"));
    }

    @Test
    void renommerBoard_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);
        Long boardId = creerBoardAvecColonnes(workspaceId, "Nom");

        mockMvc.perform(patch("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tentative\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerBoard_204EtCascadeColonnesEtCartes() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId, "À supprimer");
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        creerCarte(colonne, "Carte", 1000);

        mockMvc.perform(delete("/api/boards/" + boardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(boardRepository.findById(boardId)).isEmpty();
        assertThat(taskColumnRepository.findByBoardIdOrderByPosition(boardId)).isEmpty();
        assertThat(cardRepository.findByTaskColumnIdOrderByPosition(colonne.getId())).isEmpty();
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

    private Long creerBoardAvecColonnes(Long workspaceId, String nom) {
        Workspace workspace = workspaceRepository.findById(workspaceId).orElseThrow();

        Board board = new Board();
        board.setName(nom);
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

    private void creerCarte(TaskColumn colonne, String nom, int position) {
        Card carte = new Card();
        carte.setName(nom);
        carte.setPosition(position);
        carte.setPriority(CustomPriority.MEDIUM);
        carte.setTaskColumn(colonne);
        cardRepository.save(carte);
    }

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
