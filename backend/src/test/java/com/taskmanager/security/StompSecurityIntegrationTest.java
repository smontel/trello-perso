package com.taskmanager.security;

import com.taskmanager.entity.Board;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.User;
import com.taskmanager.entity.Workspace;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.repository.BoardRepository;
import com.taskmanager.repository.RefreshTokenRepository;
import com.taskmanager.repository.TaskColumnRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import com.taskmanager.repository.WorkspaceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class StompSecurityIntegrationTest {

    private static final String MOT_DE_PASSE = "MotDePasse123";

    @LocalServerPort
    private int port;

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
    private PasswordEncoder passwordEncoder;

    private final List<String> usernamesCrees = new ArrayList<>();
    private final List<Long> workspaceIdsCreees = new ArrayList<>();
    private final List<StompSession> sessionsOuvertes = new ArrayList<>();

    @AfterEach
    void nettoyage() {
        for (StompSession session : sessionsOuvertes) {
            if (session.isConnected()) {
                session.disconnect();
            }
        }
        sessionsOuvertes.clear();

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
    void connect_sansToken_refuse() {
        assertThatThrownBy(() -> connect(null)).isInstanceOf(ExecutionException.class);
    }

    @Test
    void subscribe_nonMembre_refuse() throws Exception {
        String owner = creerUtilisateur();
        String etranger = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);

        StompSession session = connect(login(etranger));
        BlockingQueue<Map<String, Object>> messages = subscribe(session, boardId);

        Map<String, Object> message = messages.poll(2, TimeUnit.SECONDS);
        assertThat(message).isNull();
    }

    @Test
    void subscribe_membre_accepteEtRecoitLEvenementApresCreationDeCarte() throws Exception {
        String owner = creerUtilisateur();
        Long workspaceId = creerWorkspaceAvecOwner(owner);
        Long boardId = creerBoardAvecColonnes(workspaceId);
        TaskColumn colonne = taskColumnRepository.findByBoardIdOrderByPosition(boardId).get(0);
        String accessToken = login(owner);

        StompSession session = connect(accessToken);
        BlockingQueue<Map<String, Object>> messages = subscribe(session, boardId);

        mockMvc.perform(post("/api/columns/" + colonne.getId() + "/cards")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Carte temps réel\"}"));

        Map<String, Object> message = messages.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();
        assertThat(message.get("type")).isEqualTo("CARD_CREATED");
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) message.get("payload");
        assertThat(payload.get("name")).isEqualTo("Carte temps réel");
    }

    private StompSession connect(String accessToken) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());

        StompHeaders connectHeaders = new StompHeaders();
        if (accessToken != null) {
            connectHeaders.add("Authorization", "Bearer " + accessToken);
        }

        StompSession session = client
                .connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), connectHeaders,
                        new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
        sessionsOuvertes.add(session);
        return session;
    }

    private BlockingQueue<Map<String, Object>> subscribe(StompSession session, Long boardId) {
        BlockingQueue<Map<String, Object>> queue = new LinkedBlockingQueue<>();
        session.subscribe("/topic/boards/" + boardId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                @SuppressWarnings("unchecked")
                Map<String, Object> message = (Map<String, Object>) payload;
                queue.add(message);
            }
        });
        return queue;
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
