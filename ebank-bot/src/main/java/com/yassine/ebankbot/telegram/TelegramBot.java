
package com.yassine.ebankbot.telegram;

import com.yassine.ebankbot.agents.EbankAIAgent;
import jakarta.annotation.PostConstruct;

import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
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

    public TelegramBot(EbankAIAgent aiAgent) {
        this.aiAgent = aiAgent;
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
            String caption = update.getMessage().getCaption();

            List<Media> mediaList = new ArrayList<>();

            // Récupération de la photo si elle existe
            if (update.getMessage().hasPhoto()) {

                List<PhotoSize> photos = update.getMessage().getPhoto();

                // On récupère la photo de meilleure résolution
                PhotoSize photo = photos.get(photos.size() - 1);

                GetFile getFile = new GetFile();
                getFile.setFileId(photo.getFileId());

                File telegramFile = execute(getFile);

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

            // Le texte peut être dans text ou dans caption
            String query = messageText != null
                    ? messageText
                    : caption;

            if ((query == null || query.isBlank()) && mediaList.isEmpty()) {
                sendTextMessage(chatId, "Veuillez envoyer un message ou une image.");
                return;
            }

            // Question par défaut si l'utilisateur envoie seulement une image
            if (query == null || query.isBlank()) {
                query = "Décris cette image et explique ce que tu observes.";
            }

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();

            Prompt prompt = new Prompt(userMessage);

            // Afficher l'indicateur de saisie Telegram
            sendTypingQuestion(chatId);

            // Identifiant de conversation propre à chaque chat Telegram
            String conversationId = "telegram-" + chatId;

            String answer = aiAgent.chat(prompt, conversationId);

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

    // Envoi d'un message texte
    private void sendTextMessage(Long chatId, String text)
            throws TelegramApiException {

        SendMessage message = new SendMessage();

        message.setChatId(chatId.toString());
        message.setText(text);

        execute(message);
    }

    // Afficher les trois points : le bot est en train de répondre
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
