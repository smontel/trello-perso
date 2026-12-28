package com.taskmanager.realtime;

import lombok.Getter;

@Getter
public class BoardRealtimeMessage {

    private final String type;
    private final Object payload;

    public BoardRealtimeMessage(String type, Object payload) {
        this.type = type;
        this.payload = payload;
    }
}
