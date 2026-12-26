package com.taskmanager.service;

import com.taskmanager.dto.auth.AuthResponseDto;
import lombok.Getter;

@Getter
public class AuthResult {

    private final AuthResponseDto body;
    private final String refreshToken;

    public AuthResult(AuthResponseDto body, String refreshToken) {
        this.body = body;
        this.refreshToken = refreshToken;
    }
}
