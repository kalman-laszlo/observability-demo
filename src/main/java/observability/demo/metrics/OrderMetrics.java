package observability.demo.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class OrderMetrics {

    private final Counter successCounter;
    private final Counter errorCounter;
    private final Timer processingTimer;
    private final AtomicInteger activeOrders = new AtomicInteger(10);
    private final Random random = new Random();

    public OrderMetrics(MeterRegistry registry) {
        this.successCounter = Counter.builder("orders.processed.total")
                .tag("outcome", "success")
                .description("Total successfully processed orders")
                .register(registry);

        this.errorCounter = Counter.builder("orders.processed.total")
                .tag("outcome", "error")
                .description("Total failed orders")
                .register(registry);

        this.processingTimer = Timer.builder("orders.processing.time")
                .description("Order processing duration")
                .register(registry);

        registry.gauge("orders.active", activeOrders, AtomicInteger::get);
    }

    @Scheduled(fixedRate = 1000)
    public void refreshActiveOrders() {
        activeOrders.set(10 + random.nextInt(41));
    }

    public void recordSuccess() {
        successCounter.increment();
    }

    public void recordError() {
        errorCounter.increment();
    }

    public Timer getProcessingTimer() {
        return processingTimer;
    }
}
