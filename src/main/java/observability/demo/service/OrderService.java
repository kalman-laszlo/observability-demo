package observability.demo.service;

import observability.demo.client.InventoryClient;
import observability.demo.metrics.OrderMetrics;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderService {

    private final InventoryClient inventoryClient;
    private final OrderMetrics orderMetrics;
    private final Random random = new Random();

    private final AtomicLong totalOrders = new AtomicLong(0);
    private final AtomicLong totalErrors = new AtomicLong(0);
    private volatile double avgResponseTimeMs = 0;

    public OrderService(InventoryClient inventoryClient, OrderMetrics orderMetrics) {
        this.inventoryClient = inventoryClient;
        this.orderMetrics = orderMetrics;
    }

    public List<Map<String, Object>> listOrders() throws InterruptedException {
        Timer.Sample sample = Timer.start();
        try {
            Thread.sleep(20);
            return List.of(
                    Map.of("id", 1, "item", "Widget A", "status", "CONFIRMED"),
                    Map.of("id", 2, "item", "Widget B", "status", "PENDING"),
                    Map.of("id", 3, "item", "Gadget X", "status", "SHIPPED"),
                    Map.of("id", 4, "item", "Gadget Y", "status", "CONFIRMED"),
                    Map.of("id", 5, "item", "Doohickey", "status", "PENDING")
            );
        } finally {
            sample.stop(orderMetrics.getProcessingTimer());
        }
    }

    public Map<String, Object> getOrder(Long id) throws InterruptedException {
        if (id > 900) {
            totalErrors.incrementAndGet();
            throw new RuntimeException("Order not found: " + id);
        }

        Timer.Sample sample = Timer.start();
        long start = System.currentTimeMillis();
        try {
            if (id % 3 == 0) {
                Thread.sleep(800);
            } else {
                Thread.sleep(50);
            }

            inventoryClient.checkAvailability(id);

            long elapsed = System.currentTimeMillis() - start;
            long count = totalOrders.incrementAndGet();
            avgResponseTimeMs = avgResponseTimeMs + (elapsed - avgResponseTimeMs) / count;

            orderMetrics.recordSuccess();
            return Map.of("id", id, "item", "Order #" + id, "status", "CONFIRMED", "durationMs", elapsed);
        } finally {
            sample.stop(orderMetrics.getProcessingTimer());
        }
    }

    public Map<String, Object> createOrder(Map<String, Object> body) throws InterruptedException {
        Timer.Sample sample = Timer.start();
        try {
            Thread.sleep(100 + random.nextInt(100));
            long id = totalOrders.incrementAndGet();
            orderMetrics.recordSuccess();
            return Map.of("id", id, "item", body.getOrDefault("item", "Unknown"), "status", "CREATED");
        } finally {
            sample.stop(orderMetrics.getProcessingTimer());
        }
    }

    public Map<String, Object> getStats() {
        return Map.of(
                "totalOrders", totalOrders.get(),
                "avgResponseTimeMs", Math.round(avgResponseTimeMs),
                "errorCount", totalErrors.get()
        );
    }
}
