package com.taskmanager.service;

import com.taskmanager.dto.auth.AuthResponseDto;
import com.taskmanager.dto.auth.LoginRequestDto;
import com.taskmanager.dto.auth.RegisterRequestDto;
import com.taskmanager.dto.user.UserDto;
import com.taskmanager.entity.RefreshToken;
import com.taskmanager.entity.User;
import com.taskmanager.exception.DuplicateResourceException;
import com.taskmanager.exception.RefreshTokenInvalidException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.repository.RefreshTokenRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.AccessTokenService;
import com.taskmanager.security.RefreshTokenGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final long refreshTokenTtlDays;

    public AuthService(UserRepository userRepository,
                        RefreshTokenRepository refreshTokenRepository,
                        UserMapper userMapper,
                        PasswordEncoder passwordEncoder,
                        AuthenticationManager authenticationManager,
                        AccessTokenService accessTokenService,
                        RefreshTokenGenerator refreshTokenGenerator,
                        @Value("${app.refresh-token.ttl-days}") long refreshTokenTtlDays) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.accessTokenService = accessTokenService;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.refreshTokenTtlDays = refreshTokenTtlDays;
    }

    @Transactional
    public UserDto register(RegisterRequestDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new DuplicateResourceException("Ce nom d'utilisateur est déjà pris");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateResourceException("Cet email est déjà utilisé");
        }

        User user = userMapper.toEntity(dto);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        userRepository.save(user);

        return userMapper.toDto(user);
    }

    @Transactional
    public AuthResult login(LoginRequestDto dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));

        User user = (User) authentication.getPrincipal();
        String accessToken = accessTokenService.generate(user.getUsername());
        String rawRefreshToken = creerNouveauRefreshToken(user, UUID.randomUUID());

        AuthResponseDto body = new AuthResponseDto(accessToken, "Bearer", accessTokenService.getTtlSeconds());
        return new AuthResult(body, rawRefreshToken);
    }

    @Transactional(noRollbackFor = RefreshTokenInvalidException.class)
    public AuthResult refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new RefreshTokenInvalidException("Refresh token refusé");
        }

        RefreshToken token = refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(rawToken))
                .orElseThrow(() -> new RefreshTokenInvalidException("Refresh token refusé"));

        LocalDateTime now = LocalDateTime.now();

        if (token.getRevokedAt() != null) {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
            throw new RefreshTokenInvalidException("Refresh token refusé");
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw new RefreshTokenInvalidException("Refresh token refusé");
        }
        if (!token.getUser().isEnabled()) {
            throw new RefreshTokenInvalidException("Refresh token refusé");
        }

        int revoked = refreshTokenRepository.revokeTokenIfActive(token.getId(), now);
        if (revoked == 0) {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
            throw new RefreshTokenInvalidException("Refresh token refusé");
        }

        User user = token.getUser();
        String accessToken = accessTokenService.generate(user.getUsername());
        String rawNewToken = creerNouveauRefreshToken(user, token.getFamilyId());

        AuthResponseDto body = new AuthResponseDto(accessToken, "Bearer", accessTokenService.getTtlSeconds());
        return new AuthResult(body, rawNewToken);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(rawToken))
                .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), LocalDateTime.now()));
    }

    private String creerNouveauRefreshToken(User user, UUID familyId) {
        String raw = refreshTokenGenerator.generate();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(refreshTokenGenerator.hash(raw));
        token.setFamilyId(familyId);
        token.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenTtlDays));

        refreshTokenRepository.save(token);
        return raw;
    }
}
