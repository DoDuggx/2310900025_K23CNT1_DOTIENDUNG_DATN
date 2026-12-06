package vn.novamart.exception;

import java.util.Locale;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String field;

    private ApiException(HttpStatus status, String field, String message) {
        super(message);
        this.status = status;
        this.field = field;
    }

    public static ApiException invalid(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, field, message);
    }

    public static ApiException conflict(String field, String message) {
        return new ApiException(HttpStatus.CONFLICT, field, message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, null, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, null, message);
    }

    public static ApiException productNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, null, "Không tìm thấy sản phẩm.");
    }

    public static boolean hasConstraint(Throwable error, String constraintName) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
                String name = violation.getConstraintName().replace("`", "").toLowerCase(Locale.ROOT);
                return name.equals(constraintName) || name.endsWith("." + constraintName);
            }
        }
        return false;
    }

    public HttpStatus status() { return status; }
    public String field() { return field; }
}
