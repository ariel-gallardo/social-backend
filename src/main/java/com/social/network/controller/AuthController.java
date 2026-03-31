package com.social.network.presentation.controller;

import com.social.network.application.service.AuthUseCase;
import com.social.network.presentation.dto.auth.AuthPayload;
import com.social.network.domain.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthUseCase authApplicationService;

    @MutationMapping
    public AuthPayload register(@Argument String username, @Argument String password, @Argument String fullName) {
        return authApplicationService.register(username, password, fullName);
    }

    @MutationMapping
    public AuthPayload login(@Argument String username, @Argument String password) {
        return authApplicationService.login(username, password);
    }

    @MutationMapping
    public User updateProfile(@Argument String fullName, @Argument String avatarUrl) {
        return authApplicationService.updateProfile(fullName, avatarUrl);
    }

    @MutationMapping
    public boolean changePassword(@Argument String currentPassword, @Argument String newPassword) {
        return authApplicationService.changePassword(currentPassword, newPassword);
    }
}
