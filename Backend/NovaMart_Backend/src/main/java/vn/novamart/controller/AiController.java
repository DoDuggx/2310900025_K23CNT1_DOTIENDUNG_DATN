package vn.novamart.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.novamart.dto.AiChatDtos.ChatRequest;
import vn.novamart.dto.AiChatDtos.ChatResponse;
import vn.novamart.service.AiChatService;
import vn.novamart.service.AiRequestLimiter;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final AiChatService chat;
    private final AiRequestLimiter limiter;

    public AiController(AiChatService chat, AiRequestLimiter limiter) {
        this.chat = chat;
        this.limiter = limiter;
    }

    @PostMapping(path = "/chat", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ChatResponse chat(@Valid @RequestBody ChatRequest request, HttpServletRequest http) {
        return limiter.execute(http.getRemoteAddr(), () -> chat.chat(request));
    }
}
