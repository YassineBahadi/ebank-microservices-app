package com.yassine.ebankbot.controllers;

import com.yassine.ebankbot.services.TelegramAuthSessionService;
import com.yassine.ebankbot.services.TelegramOAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * @author pc
 **/
@RestController
@RequiredArgsConstructor
public class TelegramOAuthController {

    private final TelegramOAuthService oauthService;
    private final TelegramAuthSessionService authSessionService;
    private final RestClient.Builder restClientBuilder;

    @Value("${keycloak.url}")
    private String keycloakUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @GetMapping(value = "/auth/callback", produces = MediaType.TEXT_HTML_VALUE)
    public String callback(
            @RequestParam String code,
            @RequestParam String state) {

        TelegramOAuthService.OAuthSession session =
                oauthService.consumeSession(state);

        if (session == null) {
            return "<h2>Connexion invalide ou expirée.</h2>";
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("code", code);
        form.add("redirect_uri", "http://localhost:8058/auth/callback");
        form.add("code_verifier", session.codeVerifier());

        try {
            Map response = restClientBuilder.build()
                    .post()
                    .uri(keycloakUrl + "/realms/" + realm
                            + "/protocol/openid-connect/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);

            if (response == null || response.get("access_token") == null) {
                return "<h2>Échec de l'authentification.</h2>";
            }

            authSessionService.saveToken(
                    session.chatId(),
                    response.get("access_token").toString()
            );

            return """
                    <html>
                    <body>
                        <h2>Connexion réussie !</h2>
                        <p>Vous pouvez retourner sur Telegram.</p>
                    </body>
                    </html>
                    """;

        } catch (Exception e) {
            return "<h2>Erreur lors de l'authentification Keycloak.</h2>";
        }
    }
}
