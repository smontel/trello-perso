package com.taskmanager.realtime;

import lombok.Getter;

@Getter
public class BoardRealtimeEvent {

    private final Long boardId;
    private final String type;
    private final Object payload;

    public BoardRealtimeEvent(Long boardId, String type, Object payload) {
        this.boardId = boardId;
        this.type = type;
        this.payload = payload;
    }
}
