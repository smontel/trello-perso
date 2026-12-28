package com.taskmanager.security;

import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.service.WorkspaceAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Le navigateur ne peut pas envoyer `Authorization` au handshake WebSocket : le JWT est donc
 * vérifié ici, au CONNECT STOMP. L'appartenance au workspace est vérifiée au SUBSCRIBE, seul
 * `/topic/boards/{id}` est autorisé, et tout SEND client est rejeté : le serveur est la seule
 * source des événements, les clients passent par l'API HTTP.
 */
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern BOARD_TOPIC = Pattern.compile("^/topic/boards/(\\d+)$");

    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;
    private final WorkspaceAccessGuard accessGuard;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            handleConnect(accessor);
        } else if (command == StompCommand.SUBSCRIBE) {
            handleSubscribe(accessor);
        } else if (command == StompCommand.SEND) {
            throw new MessagingException("Les clients ne peuvent pas publier de message");
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        String token = extractToken(accessor);
        if (token == null) {
            throw new MessagingException("Token manquant");
        }

        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(token);
        } catch (JwtException e) {
            throw new MessagingException("Token invalide", e);
        }

        accessor.setUser(new StompPrincipal(jwt.getSubject()));
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        Matcher matcher = destination == null ? null : BOARD_TOPIC.matcher(destination);
        if (matcher == null || !matcher.matches()) {
            throw new MessagingException("Abonnement non autorisé : " + destination);
        }

        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new MessagingException("Non authentifié");
        }

        Long boardId = Long.valueOf(matcher.group(1));
        Long userId = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"))
                .getId();

        try {
            accessGuard.requireRoleForBoard(boardId, userId, WorkspaceRole.MEMBER);
        } catch (AccessDeniedException | ResourceNotFoundException e) {
            throw new MessagingException("Accès refusé à ce board", e);
        }
    }

    private String extractToken(StompHeaderAccessor accessor) {
        List<String> authHeaders = accessor.getNativeHeader("Authorization");
        if (authHeaders == null || authHeaders.isEmpty()) {
            return null;
        }
        String header = authHeaders.get(0);
        return header.startsWith("Bearer ") ? header.substring(7) : header;
    }
}
