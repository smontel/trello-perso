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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WorkspaceMemberControllerTest {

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
    void ajouterMembre_201SiAdminPlus() throws Exception {
        String owner = creerUtilisateur();
        String futurMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(futurMembre)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(futurMembre))
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void ajouterMembre_409SiDejaMembre() throws Exception {
        String owner = creerUtilisateur();
        String dejaMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, dejaMembre, WorkspaceRole.MEMBER);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(dejaMembre)))
                .andExpect(status().isConflict());
    }

    @Test
    void ajouterMembre_404SiUtilisateurInconnu() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nexistepas\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ajouterMembre_403SiMember() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        String futurMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(futurMembre)))
                .andExpect(status().isForbidden());
    }

    @Test
    void changerRoleMembre_200SiAdminPlus() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long membershipId = ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId + "/members/" + membershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void changerRoleMembre_400SiRoleOwnerDemande() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long membershipId = ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId + "/members/" + membershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"OWNER\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changerRoleMembre_404SiMembershipDUnAutreWorkspace() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long autreWorkspaceId = creerWorkspaceAvecOwner(owner);
        Long membershipDansAutreWorkspace = ajouterMembre(autreWorkspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId + "/members/" + membershipDansAutreWorkspace)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void changerRoleMembre_403SiRoleInsuffisant() throws Exception {
        String owner = creerUtilisateur();
        String membreAppelant = creerUtilisateur();
        String autreMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membreAppelant, WorkspaceRole.MEMBER);
        Long cibleId = ajouterMembre(workspaceId, autreMembre, WorkspaceRole.MEMBER);

        mockMvc.perform(patch("/api/workspaces/" + workspaceId + "/members/" + cibleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membreAppelant))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void changerRoleMembre_409SiCibleEstOwner() throws Exception {
        String owner = creerUtilisateur();
        String admin = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, admin, WorkspaceRole.ADMIN);
        Long ownerMembershipId = workspaceMembershipRepository
                .findByUserIdAndWorkspaceId(userRepository.findByUsername(owner).orElseThrow().getId(), workspaceId)
                .orElseThrow().getId();

        mockMvc.perform(patch("/api/workspaces/" + workspaceId + "/members/" + ownerMembershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"MEMBER\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void retirerMembre_204SiAdminPlus() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long membershipId = ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + membershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNoContent());

        assertThat(workspaceMembershipRepository.findById(membershipId)).isEmpty();
    }

    @Test
    void retirerMembre_409SiCibleEstOwner() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long ownerMembershipId = workspaceMembershipRepository
                .findByUserIdAndWorkspaceId(userRepository.findByUsername(owner).orElseThrow().getId(), workspaceId)
                .orElseThrow().getId();

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + ownerMembershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isConflict());
    }

    @Test
    void retirerMembre_204SiAutoRetraitParAdminOuMember() throws Exception {
        String owner = creerUtilisateur();
        String admin = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long adminMembershipId = ajouterMembre(workspaceId, admin, WorkspaceRole.ADMIN);
        Long membreMembershipId = ajouterMembre(workspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + adminMembershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(admin)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + membreMembershipId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membre)))
                .andExpect(status().isNoContent());
    }

    @Test
    void retirerMembre_403SiRetraitDUnTiersParMember() throws Exception {
        String owner = creerUtilisateur();
        String membreAppelant = creerUtilisateur();
        String autreMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, membreAppelant, WorkspaceRole.MEMBER);
        Long cibleId = ajouterMembre(workspaceId, autreMembre, WorkspaceRole.MEMBER);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + cibleId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(membreAppelant)))
                .andExpect(status().isForbidden());
    }

    @Test
    void retirerMembre_404SiMembershipDUnAutreWorkspace() throws Exception {
        String owner = creerUtilisateur();
        String membre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long autreWorkspaceId = creerWorkspaceAvecOwner(owner);
        Long membershipDansAutreWorkspace = ajouterMembre(autreWorkspaceId, membre, WorkspaceRole.MEMBER);

        mockMvc.perform(delete("/api/workspaces/" + workspaceId + "/members/" + membershipDansAutreWorkspace)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void heritageDroits_OwnerPeutLesActionsAdminEtMember() throws Exception {
        String owner = creerUtilisateur();
        String futurMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(futurMembre)))
                .andExpect(status().isCreated());
    }

    @Test
    void heritageDroits_AdminPeutLesActionsMember() throws Exception {
        String owner = creerUtilisateur();
        String admin = creerUtilisateur();
        String futurMembre = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        ajouterMembre(workspaceId, admin, WorkspaceRole.ADMIN);

        mockMvc.perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(futurMembre)))
                .andExpect(status().isCreated());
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

    private Long ajouterMembre(Long workspaceId, String username, WorkspaceRole role) {
        Workspace workspace = workspaceRepository.findById(workspaceId).orElseThrow();
        User user = userRepository.findByUsername(username).orElseThrow();

        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setWorkspace(workspace);
        membership.setUser(user);
        membership.setRole(role);
        workspaceMembershipRepository.save(membership);

        return membership.getId();
    }

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, MOT_DE_PASSE)))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
