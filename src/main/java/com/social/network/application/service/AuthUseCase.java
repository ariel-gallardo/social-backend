package com.social.network.application.service;

import com.social.network.domain.model.User;
import com.social.network.presentation.dto.auth.AuthPayload;

public interface AuthUseCase {
    AuthPayload register(String username, String password, String fullName);

    AuthPayload login(String username, String password);

    User updateProfile(String fullName, String avatarUrl);

    boolean changePassword(String currentPassword, String newPassword);

    User getAuthenticatedUser();
}
