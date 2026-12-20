package com.yassine.ebankbot.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author pc
 **/
@Service
public class TelegramAuthSessionService {

    private final Map<Long, String> sessions = new ConcurrentHashMap<>();

    public void saveToken(Long chatId, String token) {
        if (chatId == null || token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "Chat ID et token sont obligatoires."
            );
        }

        sessions.put(chatId, token);
    }

    public String getToken(Long chatId) {
        return sessions.get(chatId);
    }

    public void logout(Long chatId) {
        sessions.remove(chatId);
    }

    public boolean isAuthenticated(Long chatId) {
        return sessions.containsKey(chatId);
    }
}