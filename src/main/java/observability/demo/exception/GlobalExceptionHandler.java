package observability.demo.exception;

import observability.demo.metrics.OrderMetrics;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final OrderMetrics orderMetrics;

    public GlobalExceptionHandler(OrderMetrics orderMetrics) {
        this.orderMetrics = orderMetrics;
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        orderMetrics.recordError();
        return ResponseEntity.internalServerError()
                .body(Map.of("message", ex.getMessage()));
    }
}
