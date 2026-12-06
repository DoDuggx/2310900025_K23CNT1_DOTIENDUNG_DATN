package vn.novamart.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import vn.novamart.exception.AiException;
import vn.novamart.exception.AiException.Reason;
import vn.novamart.integration.gemini.GeminiProperties;

@Component
public class AiRequestLimiter {
    private final Semaphore inFlight;
    private final int perClient;
    private final int perMinute;
    private final Map<String, Integer> clients = new HashMap<>();
    private long window = -1;
    private int total;

    public AiRequestLimiter(GeminiProperties properties) {
        inFlight = new Semaphore(properties.maxConcurrentRequests());
        perClient = properties.requestsPerMinute();
        perMinute = properties.globalRequestsPerMinute();
    }

    public <T> T execute(String address, Supplier<T> request) {
        if (!inFlight.tryAcquire()) throw new AiException(Reason.RATE_LIMITED, 1L);
        try {
            checkRate(address);
            return request.get();
        } finally {
            inFlight.release();
        }
    }

    private synchronized void checkRate(String address) {
        long seconds = Instant.now().getEpochSecond();
        long minute = seconds / 60;
        if (minute != window) {
            clients.clear();
            total = 0;
            window = minute;
        }
        int uses = clients.getOrDefault(address, 0);
        if (total >= perMinute || uses >= perClient) throw new AiException(Reason.RATE_LIMITED, 60 - seconds % 60);
        clients.put(address, uses + 1);
        total++;
    }
}
