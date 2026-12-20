
package com.yassine.ebankbot.telegram;

import com.yassine.ebankbot.agents.EbankAIAgent;
import com.yassine.ebankbot.services.TelegramAuthSessionService;
import com.yassine.ebankbot.services.TelegramCreditTools;
import com.yassine.ebankbot.services.TelegramOAuthService;
import jakarta.annotation.PostConstruct;

import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.client.RestClient;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
@Component
public class TelegramBot extends TelegramLongPollingBot {

    @Value("${telegram.token}")
    private String telegramBotToken;

    @Value("${telegram.username}")
    private String telegramBotUsername;

    private final EbankAIAgent aiAgent;
    private final TelegramOAuthService oauthService;
    private final TelegramAuthSessionService authSessionService;
    private final RestClient.Builder restClientBuilder;

    public TelegramBot(
            EbankAIAgent aiAgent,
            TelegramOAuthService oauthService,
            TelegramAuthSessionService authSessionService,
            RestClient.Builder restClientBuilder) {

        this.aiAgent = aiAgent;
        this.oauthService = oauthService;
        this.authSessionService = authSessionService;
        this.restClientBuilder = restClientBuilder;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api =
                    new TelegramBotsApi(DefaultBotSession.class);

            api.registerBot(this);

        } catch (TelegramApiException e) {
            throw new RuntimeException(
                    "Erreur lors de l'enregistrement du bot Telegram", e
            );
        }
    }

    @Override
    public void onUpdateReceived(Update update) {

        if (update == null || !update.hasMessage()) {
            return;
        }

        Long chatId = update.getMessage().getChatId();

        try {
            String messageText = update.getMessage().getText();

            // Commandes Telegram
            if (messageText != null && messageText.startsWith("/")) {

                String command = messageText.trim()
                        .split("\\s+")[0]
                        .split("@")[0];

                switch (command) {

                    case "/start" -> {
                        sendTextMessage(chatId, """
                                Bienvenue sur E-Bank Assistant !

                                Commandes disponibles :
                                /login - Connecter votre compte E-Bank
                                /me - Vérifier votre connexion
                                /logout - Déconnecter votre compte

                                Vous pouvez également poser vos questions directement.
                                """);
                        return;
                    }

                    case "/login" -> {
                        String loginUrl =
                                oauthService.generateLoginUrl(chatId);

                        sendTextMessage(
                                chatId,
                                "Pour connecter votre compte E-Bank, ouvrez ce lien :\n\n"
                                        + loginUrl
                        );
                        return;
                    }

                    case "/logout" -> {
                        authSessionService.logout(chatId);

                        aiAgent.clearConversation("telegram-" + chatId);

                        sendTextMessage(
                                chatId,
                                "Votre session E-Bank a été déconnectée. Votre historique de conversation a également été effacé."
                        );
                        return;
                    }

                    case "/me" -> {
                        if (authSessionService.isAuthenticated(chatId)) {
                            sendTextMessage(
                                    chatId,
                                    "Votre compte E-Bank est connecté."
                            );
                        } else {
                            sendTextMessage(
                                    chatId,
                                    "Vous n'êtes pas connecté à E-Bank. Utilisez /login."
                            );
                        }
                        return;
                    }

                    default -> {
                        sendTextMessage(
                                chatId,
                                "Commande inconnue. Utilisez /start pour voir les commandes disponibles."
                        );
                        return;
                    }
                }
            }

            String caption = update.getMessage().getCaption();

            List<Media> mediaList = new ArrayList<>();

            // Récupération de la photo
            if (update.getMessage().hasPhoto()) {

                List<PhotoSize> photos = update.getMessage().getPhoto();
                PhotoSize photo = photos.get(photos.size() - 1);

                GetFile getFile = new GetFile();
                getFile.setFileId(photo.getFileId());

                org.telegram.telegrambots.meta.api.objects.File telegramFile =
                        execute(getFile);

                String fileUrl =
                        "https://api.telegram.org/file/bot"
                                + telegramBotToken
                                + "/"
                                + telegramFile.getFilePath();

                URL url = new URL(fileUrl);
                UrlResource resource = new UrlResource(url);

                Media media = new Media(
                        MimeTypeUtils.IMAGE_JPEG,
                        resource
                );

                mediaList.add(media);
            }

            // Texte ou légende de la photo
            String query = messageText != null ? messageText : caption;

            if ((query == null || query.isBlank()) && mediaList.isEmpty()) {
                sendTextMessage(
                        chatId,
                        "Veuillez envoyer un message ou une image."
                );
                return;
            }

            if (query == null || query.isBlank()) {
                query = "Décris cette image et explique ce que tu observes.";
            }

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();

            Prompt prompt = new Prompt(userMessage);

            sendTypingQuestion(chatId);

            String conversationId = "telegram-" + chatId;

            // Outils de crédit associés uniquement au JWT de ce chat
            String token = authSessionService.getToken(chatId);

            String answer;

            if (token != null && !token.isBlank()) {
                TelegramCreditTools creditTools =
                        new TelegramCreditTools(restClientBuilder, token);

                answer = aiAgent.chat(
                        prompt,
                        conversationId,
                        creditTools
                );
            } else {
                answer = aiAgent.chat(prompt, conversationId);
            }

            sendTextMessage(chatId, answer);

        } catch (Exception e) {
            e.printStackTrace();

            try {
                sendTextMessage(
                        chatId,
                        "Une erreur est survenue lors du traitement de votre demande."
                );
            } catch (Exception sendingError) {
                sendingError.printStackTrace();
            }
        }
    }

    private void sendTextMessage(Long chatId, String text)
            throws TelegramApiException {

        SendMessage message = new SendMessage();

        message.setChatId(chatId.toString());
        message.setText(text);

        execute(message);
    }

    private void sendTypingQuestion(Long chatId)
            throws TelegramApiException {

        SendChatAction action = new SendChatAction();

        action.setChatId(chatId.toString());
        action.setAction(ActionType.TYPING);

        execute(action);
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }
}