package vn.novamart.controller;

import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.novamart.config.CorsConfig;
import vn.novamart.dto.AiChatDtos.ChatResponse;
import vn.novamart.exception.AiException;
import vn.novamart.security.AccountJwtAuthentication;
import vn.novamart.security.SecurityConfig;
import vn.novamart.service.AiChatService;
import vn.novamart.service.AiRequestLimiter;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AiController.class)
@Import({CorsConfig.class, SecurityConfig.class})
@TestPropertySource(properties = "novamart.frontend-origin=http://localhost:5173")
class AiControllerTest {
    private static final String CHAT = "/api/v1/ai/chat";
    @Autowired private MockMvc mvc;
    @MockitoBean private AiChatService chat;
    @MockitoBean private AiRequestLimiter limiter;
    @MockitoBean private JwtDecoder decoder;
    @MockitoBean private AccountJwtAuthentication authentication;

    @BeforeEach
    void runThroughLimiter() {
        when(limiter.execute(anyString(), any())).thenAnswer(call -> call.<Supplier<?>>getArgument(1).get());
    }

    @Test
    void permitsOnlyAiPostForGuestAndPreservesShopSecurity() throws Exception {
        when(chat.chat(any())).thenReturn(new ChatResponse("Nova cần thêm thông tin.", "gemini",
                "needs_clarification", List.of(), null, List.of()));
        mvc.perform(post(CHAT).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Tư vấn laptop\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.provider").value("gemini"));
        mvc.perform(get(CHAT)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/cart/items")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void validatesMessageLengthAndHistory() throws Exception {
        for (String json : List.of("{\"message\":\"   \"}", "{\"message\":\"" + "x".repeat(2001) + "\"}",
                "{\"message\":\"Laptop\",\"context\":{\"recentUserMessages\":[\"a\",\"b\",\"c\",\"d\"]}}",
                "{\"message\":\"Laptop\",\"context\":{\"productIds\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"]}}",
                "{\"message\":\"Laptop\",\"context\":{\"productIds\":[\"bad\"]}}")) {
            mvc.perform(post(CHAT).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("AI_INVALID_REQUEST"));
        }
        verifyNoInteractions(chat);
    }

    @Test
    void returnsProblemDetailsAndRetryAfterForRateLimit() throws Exception {
        doThrow(new AiException(AiException.Reason.RATE_LIMITED, 5L)).when(limiter).execute(anyString(), any());
        mvc.perform(post(CHAT).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Laptop\"}"))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "5"))
                .andExpect(jsonPath("$.code").value("AI_RATE_LIMITED"));
        verifyNoInteractions(chat);
    }
}
