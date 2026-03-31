package com.social.network.application.service;

import com.social.network.domain.model.User;
import com.social.network.domain.repository.UserRepository;
import com.social.network.infrastructure.security.JwtService;
import com.social.network.presentation.dto.auth.AuthPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthApplicationService implements AuthUseCase {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthPayload register(String username, String password, String fullName) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .fullName(fullName)
                .isActive(false)
                .avatarUrl("https://ui-avatars.com/api/?name=" + fullName.replace(" ", "+"))
                .build();

        userRepository.save(user);
        String jwtToken = jwtService.generateToken(user);
        return new AuthPayload(jwtToken, user);
    }

    public AuthPayload login(String username, String password) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String jwtToken = jwtService.generateToken(user);
        return new AuthPayload(jwtToken, user);
    }

    public User updateProfile(String fullName, String avatarUrl) {
        User currentUser = getAuthenticatedUser();

        String safeFullName = fullName == null ? "" : fullName.trim();
        String safeAvatarUrl = avatarUrl == null ? "" : avatarUrl.trim();

        if (safeFullName.isEmpty()) {
            throw new RuntimeException("Full name is required");
        }

        if (safeAvatarUrl.isEmpty()) {
            throw new RuntimeException("Avatar URL is required");
        }

        currentUser.setFullName(safeFullName);
        currentUser.setAvatarUrl(safeAvatarUrl);
        return userRepository.save(currentUser);
    }

    public boolean changePassword(String currentPassword, String newPassword) {
        User currentUser = getAuthenticatedUser();

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new RuntimeException("Current password is required");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new RuntimeException("New password is required");
        }

        if (!passwordEncoder.matches(currentPassword, currentUser.getPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }

        if (newPassword.trim().length() < 6) {
            throw new RuntimeException("New password must be at least 6 characters");
        }

        currentUser.setPassword(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(currentUser);
        return true;
    }

    public User getAuthenticatedUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}