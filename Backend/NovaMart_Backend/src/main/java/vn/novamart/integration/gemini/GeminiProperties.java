package vn.novamart.integration.gemini;

import java.time.Duration;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("novamart.gemini")
public record GeminiProperties(String apiKey, String model,
                               @NotNull @DefaultValue("3s") Duration connectTimeout,
                               @NotNull @DefaultValue("15s") Duration readTimeout,
                               @Min(128) @Max(2048) @DefaultValue("768") int maxOutputTokens,
                               @Min(2) @Max(16) @DefaultValue("8") int maxCandidates,
                               @Min(1) @Max(60) @DefaultValue("8") int requestsPerMinute,
                               @Min(1) @Max(30) @DefaultValue("12") int globalRequestsPerMinute,
                               @Min(1) @Max(4) @DefaultValue("2") int maxConcurrentRequests) {
    @Override
    public String toString() {
        return "GeminiProperties[model=" + model + "]";
    }
}
