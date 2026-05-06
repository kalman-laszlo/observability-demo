package observability.demo.client;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class InventoryClient {

    private final Tracer tracer;
    private final Random random = new Random();

    public InventoryClient(Tracer tracer) {
        this.tracer = tracer;
    }

    public boolean checkAvailability(Long orderId) {
        Span span = tracer.nextSpan().name("inventory-check").start();
        try (Tracer.SpanInScope ws = tracer.withSpan(span)) {
            span.tag("order.id", String.valueOf(orderId));
            Thread.sleep(50 + random.nextInt(100));
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            span.error(e);
            return false;
        } finally {
            span.end();
        }
    }
}
