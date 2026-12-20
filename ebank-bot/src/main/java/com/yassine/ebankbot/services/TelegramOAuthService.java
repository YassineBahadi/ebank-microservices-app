package com.yassine.ebankbot.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;



/**
 * @author pc
 **/
@Service
public class TelegramOAuthService {

    @Value("${keycloak.url}")
    private String keycloakUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    private static final String REDIRECT_URI =
            "http://localhost:8058/auth/callback";

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, OAuthSession> pendingSessions =
            new ConcurrentHashMap<>();

    public String generateLoginUrl(Long chatId) throws Exception {

        byte[] verifierBytes = new byte[32];
        secureRandom.nextBytes(verifierBytes);

        String codeVerifier = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(verifierBytes);

        byte[] challengeBytes = MessageDigest.getInstance("SHA-256")
                .digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));

        String codeChallenge = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(challengeBytes);

        byte[] stateBytes = new byte[32];
        secureRandom.nextBytes(stateBytes);

        String state = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(stateBytes);

        pendingSessions.put(state,
                new OAuthSession(chatId, codeVerifier));

        String authorizationEndpoint = keycloakUrl
                + "/realms/" + realm
                + "/protocol/openid-connect/auth";

        return authorizationEndpoint
                + "?client_id=" + encode(clientId)
                + "&response_type=code"
                + "&scope=openid"
                + "&redirect_uri=" + encode(REDIRECT_URI)
                + "&state=" + encode(state)
                + "&code_challenge=" + encode(codeChallenge)
                + "&code_challenge_method=S256";
    }

    public OAuthSession consumeSession(String state) {
        return pendingSessions.remove(state);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record OAuthSession(Long chatId, String codeVerifier) {
    }
}