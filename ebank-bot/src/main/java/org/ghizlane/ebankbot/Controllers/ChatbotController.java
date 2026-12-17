package org.ghizlane.ebankbot.Controllers;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
public class ChatbotController {

    private final ChatClient chatClient;

    public ChatbotController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @GetMapping
    public String chat(@RequestParam(defaultValue = "Bonjour") String query) {

        return chatClient.prompt()
                .user(query)
                .call()
                .content();
    }
}