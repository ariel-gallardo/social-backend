package com.social.network.infrastructure.config;

import com.social.network.presentation.dto.websocket.PresencePayload;
import com.social.network.domain.repository.UserRepository;
import com.social.network.infrastructure.security.JwtService;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class WebSocketPresenceListener {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final JwtService jwtService;
    private final ConcurrentHashMap<String, String> sessionToUsername = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> userConnectionCount = new ConcurrentHashMap<>();

    public WebSocketPresenceListener(UserRepository userRepository, SimpMessagingTemplate messagingTemplate, JwtService jwtService) {
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.jwtService = jwtService;
    }

    @EventListener
    public void onConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        if (sessionId == null) {
            return;
        }

        String username = resolveUsername(accessor);
        if (username == null) {
            return;
        }

        sessionToUsername.put(sessionId, username);
        userConnectionCount.computeIfAbsent(username, ignored -> new AtomicInteger(0)).incrementAndGet();

        updateOnline(username);
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        if (sessionId == null) {
            return;
        }

        String username = sessionToUsername.remove(sessionId);
        if (username == null) {
            username = resolveUsername(accessor);
        }
        if (username == null) {
            return;
        }

        AtomicInteger counter = userConnectionCount.get(username);
        if (counter == null) {
            updateOffline(username);
            return;
        }

        int remaining = counter.decrementAndGet();
        if (remaining <= 0) {
            userConnectionCount.remove(username);
            updateOffline(username);
        }
    }

    private String resolveUsername(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal != null && principal.getName() != null && !principal.getName().isBlank()) {
            return principal.getName();
        }

        Object usernameInSession = accessor.getSessionAttributes() != null ? accessor.getSessionAttributes().get("username") : null;
        if (usernameInSession instanceof String username && !username.isBlank()) {
            return username;
        }

        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                return jwtService.extractUsername(authHeader.substring(7));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private void updateOnline(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            if (!user.isActive()) {
                user.setActive(true);
                userRepository.save(user);
            }
            messagingTemplate.convertAndSend("/topic/presence", new PresencePayload(String.valueOf(user.getId()), true));
        });
    }

    private void updateOffline(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            if (user.isActive()) {
                user.setActive(false);
                userRepository.save(user);
            }
            messagingTemplate.convertAndSend("/topic/presence", new PresencePayload(String.valueOf(user.getId()), false));
        });
    }
}
