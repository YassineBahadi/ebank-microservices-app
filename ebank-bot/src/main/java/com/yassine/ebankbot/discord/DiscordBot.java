
package com.yassine.ebankbot.discord;

import com.yassine.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

@Component
@DiscordController
public class DiscordBot {

    private final EbankAIAgent ebankAIAgent;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event) {

        if (event.getAuthor().isBot()) {
            return;
        }

        String query = event.getMessage().getContentRaw();

        if (query == null || query.isBlank()) {
            return;
        }

        // Une conversation distincte par utilisateur et salon
        String conversationId =
                event.getChannel().getId() + "-" + event.getAuthor().getId();

        Prompt prompt = new Prompt(new UserMessage(query));

        String response = ebankAIAgent.chat(prompt, conversationId);

        event.getChannel().sendMessage(response).queue();
    }
}
