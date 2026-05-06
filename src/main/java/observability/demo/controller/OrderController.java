package observability.demo.controller;

import observability.demo.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<Map<String, Object>> listOrders() throws InterruptedException {
        log.info("GET /api/orders");
        return orderService.listOrders();
    }

    @GetMapping("/{id}")
    public Map<String, Object> getOrder(@PathVariable Long id) throws InterruptedException {
        log.info("GET /api/orders/{}", id);
        return orderService.getOrder(id);
    }

    @PostMapping
    public Map<String, Object> createOrder(@RequestBody(required = false) Map<String, Object> body) throws InterruptedException {
        log.info("POST /api/orders");
        return orderService.createOrder(body != null ? body : Map.of());
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        log.info("GET /api/orders/stats");
        return orderService.getStats();
    }
}
