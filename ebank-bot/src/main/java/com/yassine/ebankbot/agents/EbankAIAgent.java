
package com.yassine.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EbankAIAgent {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public EbankAIAgent(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            ToolCallbackProvider tools) {

        this.chatMemory = chatMemory;

        this.chatClient = chatClientBuilder
                .defaultSystem("""
                Vous êtes un assistant intelligent spécialisé
                dans la gestion des clients, des comptes bancaires
                et des demandes de crédit E-Bank.

                Répondez en français de manière claire et précise.

                Utilisez les outils disponibles pour :
                - Consulter les informations des clients.
                - Consulter les comptes bancaires.
                - Soumettre des demandes de crédit.
                - Consulter les demandes de crédit.

                Pour une demande de crédit, récupérez le montant
                et la durée souhaités avant toute soumission.

                Présentez un récapitulatif au client et attendez
                sa confirmation explicite avant d'appeler
                l'outil de soumission.

                Ne soumettez jamais une demande sans confirmation.

                Après soumission, communiquez la référence générée
                et le statut de la demande.

                IMPORTANT — AUTHENTIFICATION :

                Si l'utilisateur demande une opération liée à son crédit
                et que les outils de crédit ne sont pas disponibles,
                expliquez clairement qu'il doit connecter son compte
                E-Bank avec la commande /login.

                Ne répondez pas JE NE SAIS PAS dans ce cas.
                Ne prétendez jamais avoir effectué une opération
                si aucun outil ne l'a réellement exécutée.

                Si vous ne disposez pas des autres informations nécessaires,
                répondez : JE NE SAIS PAS.
                """)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultTools(tools)
                .build();
    }

    // Appel classique avec les outils MCP par défaut
    public String chat(Prompt prompt, String conversationId) {
        return chat(prompt, conversationId, new Object[0]);
    }

    // Appel avec des outils supplémentaires propres à la requête
    public String chat(
            Prompt prompt,
            String conversationId,
            Object... additionalTools) {

        return chatClient.prompt(prompt)
                .advisors(advisorSpec ->
                        advisorSpec.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        )
                )
                .tools(additionalTools)
                .call()
                .content();
    }

    // Réponse en streaming
    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(advisorSpec ->
                        advisorSpec.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        )
                )
                .stream()
                .content();
    }

    // Effacer l'historique d'une conversation
    public void clearConversation(String conversationId) {
        chatMemory.clear(conversationId);
    }
}
