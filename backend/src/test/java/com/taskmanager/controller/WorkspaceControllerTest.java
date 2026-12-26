package com.taskmanager.controller;

import com.taskmanager.entity.User;
import com.taskmanager.entity.Workspace;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.repository.RefreshTokenRepository;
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
class WorkspaceControllerTest {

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
    void creerWorkspace_201EtDevientOwner() throws Exception {
        String username = creerUtilisateur();
        String accessToken = login(username);

        String body = mockMvc.perform(post("/api/workspaces")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mon workspace\",\"description\":\"Une description\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mon workspace"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andReturn().getResponse().getContentAsString();
        workspaceIdsCreees.add(objectMapper.readTree(body).get("id").asLong());

        User user = userRepository.findByUsername(username).orElseThrow();
        assertThat(workspaceMembershipRepository.findByUserId(user.getId())).hasSize(1);
        assertThat(workspaceMembershipRepository.findByUserId(user.getId()).get(0).getRole())
                .isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void creerWorkspace_400SiNomVide() throws Exception {
        String username = creerUtilisateur();
        String accessToken = login(username);

        mockMvc.perform(post("/api/workspaces")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listerWorkspaces_neRenvoieQueLesWorkspacesDontLUtilisateurEstMembre() throws Exception {
        String userA = creerUtilisateur();
        String userB = creerUtilisateur();
        creerWorkspaceAvecOwner("Workspace de A", userA);
        creerWorkspaceAvecOwner("Workspace de B", userB);

        String accessTokenA = login(userA);

        mockMvc.perform(get("/api/workspaces")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Workspace de A"));
    }

    @Test
    void obtenirWorkspace_404SiInexistant() throws Exception {
        String username = creerUtilisateur();
        String accessToken = login(username);

        mockMvc.perform(get("/api/workspaces/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void obtenirWorkspace_403SiNonMembre() throws Exception {
        String owner = creerUtilisateur();
        String etranger = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("Workspace privé", owner);

        String accessTokenEtranger = login(etranger);

        mockMvc.perform(get("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenEtranger))
                .andExpect(status().isForbidden());
    }

    @Test
    void renommerWorkspace_200SiAdmin() throws Exception {
        String owner = creerUtilisateur();
        String admin = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("Avant renommage", owner);
        ajouterMembre(workspaceId, admin, WorkspaceRole.ADMIN);

        String accessTokenAdmin = login(admin);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Après renommage\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Après renommage"));
    }

    @Test
    void renommerWorkspace_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("Nom initial", owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        String accessTokenMembre = login(membre);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenMembre)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tentative\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerWorkspace_204SiOwner() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("À supprimer", owner);

        String accessTokenOwner = login(owner);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenOwner))
                .andExpect(status().isNoContent());

        assertThat(workspaceRepository.findById(workspaceId)).isEmpty();
    }

    @Test
    void supprimerWorkspace_403SiAdminNonOwner() throws Exception {
        String owner = creerUtilisateur();
        String admin = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("Protégé", owner);
        ajouterMembre(workspaceId, admin, WorkspaceRole.ADMIN);

        String accessTokenAdmin = login(admin);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenAdmin))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerWorkspace_cascadeSupprimeMemberships() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner("Avec membres", owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        String accessTokenOwner = login(owner);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenOwner))
                .andExpect(status().isNoContent());

        assertThat(workspaceMembershipRepository.findByWorkspaceId(workspaceId)).isEmpty();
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

    private Long creerWorkspaceAvecOwner(String nom, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername).orElseThrow();

        Workspace workspace = new Workspace();
        workspace.setName(nom);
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

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
