package com.taskmanager.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponseDto {

    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
}
