package com.example.auth_user_service.service;

import com.example.auth_user_service.dto.AuthResponse;
import com.example.auth_user_service.dto.LoginRequest;
import com.example.auth_user_service.dto.RegisterRequest;
import com.example.auth_user_service.dto.UserResponse;
import com.example.auth_user_service.entity.RefreshToken;
import com.example.auth_user_service.entity.Role;
import com.example.auth_user_service.entity.User;
import com.example.auth_user_service.repository.RefreshTokenRepository;
import com.example.auth_user_service.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already in use");
        }

        Role role = request.getRole() != null ? request.getRole() : Role.CHILD;

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRole(role);
        user.setParentId(request.getParentId());
        user.setActive(true);

        User savedUser = userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(savedUser);
        String refreshToken = jwtService.generateRefreshToken(savedUser);
        saveRefreshToken(savedUser, refreshToken);

        UserResponse userResponse = new UserResponse(
                savedUser.getId(), savedUser.getKeycloakUserId(), savedUser.getEmail(),
                savedUser.getFirstName(), savedUser.getLastName(), savedUser.getRole(),
                savedUser.getParentId(), savedUser.isActive()
        );

        return new AuthResponse(accessToken, refreshToken, "Bearer", 900000L, userResponse);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            throw new RuntimeException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        saveRefreshToken(user, refreshToken);

        UserResponse userResponse = new UserResponse(
                user.getId(), user.getKeycloakUserId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), user.getRole(),
                user.getParentId(), user.isActive()
        );

        return new AuthResponse(accessToken, refreshToken, "Bearer", 900000L, userResponse);
    }

    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        if (jwtService.isTokenExpired(refreshToken)) {
            throw new RuntimeException("Refresh token is expired");
        }

        String email = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Refresh token not found in database"));

        if (storedToken.isExpired()) {
            refreshTokenRepository.delete(storedToken);
            throw new RuntimeException("Refresh token is expired");
        }

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);

        refreshTokenRepository.delete(storedToken);
        saveRefreshToken(user, newRefreshToken);

        UserResponse userResponse = new UserResponse(
                user.getId(), user.getKeycloakUserId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), user.getRole(),
                user.getParentId(), user.isActive()
        );

        return new AuthResponse(newAccessToken, newRefreshToken, "Bearer", 900000L, userResponse);
    }

    @Transactional
    public void logout(String refreshToken) {
        String email = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        refreshTokenRepository.deleteByUser(user);
    }

    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return mapToUserResponse(user);
    }

    private void saveRefreshToken(User user, String token) {
        RefreshToken refreshToken = new RefreshToken(
                null, user, token, java.time.Instant.now().plusSeconds(604800)
        );
        refreshTokenRepository.save(refreshToken);
    }

    private UserResponse mapToUserResponse(User user) {
        return new UserResponse(
                user.getId(), user.getKeycloakUserId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), user.getRole(),
                user.getParentId(), user.isActive()
        );
    }
}