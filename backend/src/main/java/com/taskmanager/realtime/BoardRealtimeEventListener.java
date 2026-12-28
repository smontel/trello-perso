package com.taskmanager.realtime;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Diffuse les événements de board après le commit de la transaction qui les a produits
 * (jamais avant : un commit qui échoue ne doit notifier personne).
 */
@Component
@RequiredArgsConstructor
public class BoardRealtimeEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBoardEvent(BoardRealtimeEvent event) {
        BoardRealtimeMessage message = new BoardRealtimeMessage(event.getType(), event.getPayload());
        messagingTemplate.convertAndSend("/topic/boards/" + event.getBoardId(), message);
    }
}
