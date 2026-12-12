package vn.novamart.exception;

import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AiException extends RuntimeException {
    private static final Logger LOG = LoggerFactory.getLogger(AiException.class);

    public static AiException invalidResponse(String stage) {
        LOG.warn("Nova Assistant rejected a response at stage={}", stage);
        return new AiException(Reason.INVALID_RESPONSE);
    }

    public enum Reason {
        INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Dữ liệu gửi cho Nova chưa hợp lệ."),
        RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Nova đang nhận nhiều yêu cầu. Bạn hãy thử lại sau."),
        NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ Gemini chưa được cấu hình."),
        UPSTREAM_AUTH(HttpStatus.SERVICE_UNAVAILABLE, "Cấu hình truy cập Gemini chưa hợp lệ."),
        MODEL_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Model Gemini hiện không khả dụng."),
        UPSTREAM_LIMIT(HttpStatus.SERVICE_UNAVAILABLE, "Gemini đang giới hạn lượt tư vấn. Bạn hãy thử lại sau."),
        UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Hiện chưa kết nối được với Gemini. Bạn có thể thử lại."),
        TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "Gemini phản hồi quá thời gian. Bạn có thể gửi lại câu hỏi."),
        INVALID_RESPONSE(HttpStatus.BAD_GATEWAY, "Gemini trả về kết quả không thể xác minh. Bạn có thể thử lại.");

        private final HttpStatus status;
        private final String detail;

        Reason(HttpStatus status, String detail) {
            this.status = status;
            this.detail = detail;
        }

        public HttpStatus status() { return status; }
    }

    private final Reason reason;
    private final Long retryAfter;

    public AiException(Reason reason) {
        this(reason, null);
    }

    public AiException(Reason reason, Long retryAfter) {
        super(reason.detail);
        this.reason = reason;
        this.retryAfter = retryAfter;
    }

    public Reason reason() { return reason; }
    public Long retryAfter() { return retryAfter; }
}
