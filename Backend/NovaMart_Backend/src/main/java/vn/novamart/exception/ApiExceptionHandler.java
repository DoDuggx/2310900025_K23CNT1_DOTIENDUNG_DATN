package vn.novamart.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(AiException.class)
    ResponseEntity<ProblemDetail> handleAiError(AiException exception) {
        var problem = ProblemDetail.forStatusAndDetail(exception.reason().status(), exception.getMessage());
        problem.setProperty("code", "AI_" + exception.reason().name());
        var response = ResponseEntity.status(exception.reason().status());
        if (exception.retryAfter() != null) {
            response.header(HttpHeaders.RETRY_AFTER, exception.retryAfter().toString());
        }
        return response.body(problem);
    }

    @ExceptionHandler(ApiException.class)
    ProblemDetail handleApiError(ApiException exception) {
        var problem = ProblemDetail.forStatusAndDetail(exception.status(), exception.getMessage());
        if (exception.field() != null) {
            problem.setProperty("fieldErrors", Map.of(exception.field(), exception.getMessage()));
        }
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidParameters(MethodArgumentNotValidException exception, HttpServletRequest request) {
        var errors = new LinkedHashMap<String, String>();
        for (var error : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), "Giá trị không hợp lệ.");
        }
        var problem = invalidRequest(request);
        problem.setProperty("fieldErrors", errors);
        return problem;
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HandlerMethodValidationException.class, org.springframework.http.converter.HttpMessageNotReadableException.class})
    ProblemDetail invalidRequest(HttpServletRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Tham số yêu cầu không hợp lệ.");
        if ("/api/v1/ai/chat".equals(request.getServletPath()) || "/api/v1/ai/chat".equals(request.getRequestURI())) {
            problem.setProperty("code", "AI_INVALID_REQUEST");
        }
        return problem;
    }
}
