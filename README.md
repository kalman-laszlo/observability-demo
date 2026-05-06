# Spring Boot Observability Demo

A local observability stack demonstrating the three pillars — **metrics**, **logs**, and **traces** — using Spring Boot 3.3, Micrometer, OpenTelemetry, Prometheus, Grafana Tempo, and Grafana.

---

## Prerequisites

- Java 21
- Maven 3.8+ (or use the included `./mvnw` wrapper)
- Docker Desktop

---

## Quick Start

**1. Start the infrastructure** (Prometheus, Tempo, Grafana):

```bash
docker compose up -d
```

**2. Build and run the Spring Boot app:**

```bash
./mvnw spring-boot:run
```

The app starts on port `8080`. You will see log lines like:

```
10:42:01 [http-nio-8080-exec-1] [traceId=3f2a1b4c...] INFO  OrderController - ...
```

That `traceId` value is the key to Use Case 3 below.

---

## Useful URLs

| Service | URL | What you find there |
|---------|-----|---------------------|
| App metrics | http://localhost:8080/actuator/prometheus | Raw Prometheus text, all metrics |
| App health | http://localhost:8080/actuator/health | `{"status":"UP"}` |
| Prometheus | http://localhost:9090 | Query and graph any metric |
| Grafana | http://localhost:3000 | Dashboards and trace explorer |

---

## Guided Walkthrough (Start Here)

If you are new to observability, follow these steps in order. They take about 10 minutes and show you all three pillars — metrics, traces, and dashboards — live.

### Step 1 — Open the tools in your browser

Open these three tabs now:

- **Prometheus**: http://localhost:9090
- **Grafana**: http://localhost:3000
- **App metrics (raw)**: http://localhost:8080/actuator/prometheus

### Step 2 — Send a request and find its traceId

In a terminal, run:

```bash
curl http://localhost:8080/api/orders/3
```

Now switch to the terminal where `./mvnw spring-boot:run` is running. Look for a line like:

```
20:47:12 [http-nio-8080-exec-1] [traceId=3f2a1b4c8d9e0000] INFO  ...
```

**Copy the long hex string after `traceId=`**. This is the unique ID for that exact request.

> The request to `/api/orders/3` is deliberately slow (800ms) because id=3 is divisible by 3. You got 933ms in the response — that 800ms is visible as a spike in the trace.

### Step 3 — Find the trace in Grafana

1. Go to http://localhost:3000
2. Click the **compass icon** (Explore) in the left sidebar
3. At the top, click the datasource dropdown and select **Tempo**
4. Click **Search** tab (next to "TraceQL")
5. In the **Service Name** dropdown select `observability-demo`
6. Click **Run query** — you will see a list of recent traces
7. Click any row to expand it — you will see two spans:
   - `GET /api/orders/{id}` — the full request (~800ms)
   - `inventory-check` — the simulated downstream call (~50–150ms, nested inside)

Alternatively, paste your traceId directly: select the **TraceQL** tab and type:
```
{ .service.name = "observability-demo" }
```
Then click the trace that matches your timestamp.

### Step 4 — Query a metric in Prometheus

1. Go to http://localhost:9090
2. Click in the query box and type:
   ```
   orders_processed_total
   ```
3. Click **Execute** then click the **Graph** tab
4. You will see a counter that increases with every request

Try this query to see the per-second rate:
```
rate(orders_processed_total[1m])
```

### Step 5 — Open the JVM dashboard in Grafana

1. Go to http://localhost:3000
2. Click the **four-squares icon** (Dashboards) in the left sidebar
3. Click **JVM Micrometer** — a pre-built dashboard appears
4. You will see live graphs for: heap memory, garbage collection, thread count, HTTP request rates and latencies

Generate some traffic to make the graphs more interesting:
```bash
for i in {1..60}; do curl -s http://localhost:8080/api/orders/$i > /dev/null; done
```

Then refresh the Grafana dashboard (it auto-refreshes every 30s by default).

---

## Use Cases

### Use Case 1 — Latency Percentiles (Slow Endpoints)

Every order ID divisible by 3 takes 800 ms. All others take 50 ms. Generate mixed traffic:

```bash
for i in {1..60}; do curl -s http://localhost:8080/api/orders/$i > /dev/null; done
```

**Where to look:**

- **Prometheus** at http://localhost:9090 — query:
  ```
  histogram_quantile(0.99, rate(orders_processing_time_seconds_bucket[1m]))
  ```
  This shows the 99th percentile latency. You will see it spike to ~0.8s.

- **Grafana** at http://localhost:3000 → Dashboards → JVM Micrometer → scroll to the HTTP request panels. The slow requests are clearly visible in the p99 line.

---

### Use Case 2 — Error Rate Spike

Order IDs above 900 return a 500 error. Trigger a burst of errors:

```bash
for i in {901..930}; do curl -s http://localhost:8080/api/orders/$i > /dev/null; done
```

**Where to look:**

- **Prometheus** — query:
  ```
  orders_processed_total{outcome="error"}
  ```
  Watch the counter climb after each run.

- To see the rate (errors per second):
  ```
  rate(orders_processed_total{outcome="error"}[1m])
  ```

---

### Use Case 3 — Distributed Trace (Log → Trace Correlation)

Send a single slow request and find its full trace in Grafana:

```bash
curl -v http://localhost:8080/api/orders/3
```

**In the app terminal output**, find the line for this request. It contains:

```
[traceId=abc123def456...]
```

**In Grafana:**

1. Go to http://localhost:3000 → Explore (compass icon in left sidebar)
2. Select **Tempo** from the datasource dropdown
3. Set Query type to **TraceQL**, paste the traceId:
   ```
   { .service.name = "observability-demo" }
   ```
   Or use the **Search** tab and paste your traceId directly.
4. You will see two spans:
   - `GET /api/orders/{id}` (the controller span, ~800ms)
   - `inventory-check` (the simulated downstream call, ~50–150ms inside it)

This is distributed tracing: a single user request broken into all its sub-operations.

---

### Use Case 4 — Business Metrics (Custom Counters)

Run a load test against the POST endpoint:

```bash
for i in {1..200}; do
  curl -s -X POST http://localhost:8080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"item":"widget","qty":1}' > /dev/null
done
```

**Where to look:**

- **Prometheus** — query the per-second rate:
  ```
  rate(orders_processed_total{outcome="success"}[1m])
  ```

- Query the running total split by outcome:
  ```
  orders_processed_total
  ```

- The `orders_active` gauge fluctuates automatically (updated every second):
  ```
  orders_active
  ```

---

### Use Case 5 — JVM Health

No traffic generation needed — the JVM emits these continuously.

```bash
# View raw JVM metrics from the actuator
curl http://localhost:8080/actuator/metrics/jvm.memory.used
curl http://localhost:8080/actuator/metrics/jvm.gc.pause
```

**In Grafana** at http://localhost:3000 → Dashboards → JVM Micrometer:

- **Heap used / Heap max** — memory usage over time
- **GC pause duration** — garbage collection activity
- **Live threads** — thread count
- **CPU usage** — process and system CPU

---

## Verify the Stack is Healthy

Run these after starting everything to confirm all three layers are connected:

```bash
# Spring Boot is up
curl http://localhost:8080/actuator/health

# Prometheus metrics endpoint is reachable and custom metrics exist
curl http://localhost:8080/actuator/prometheus | grep orders_processed

# Prometheus has discovered the Spring Boot app as a scrape target (look for "health":"up")
curl http://localhost:9090/api/v1/targets | python3 -m json.tool | grep health

# API endpoints work
curl http://localhost:8080/api/orders
curl http://localhost:8080/api/orders/1
curl http://localhost:8080/api/orders/stats
```

---

## Architecture

```
Spring Boot app (port 8080)
  │
  ├── /actuator/prometheus ──────────────► Prometheus (port 9090)
  │                                              │
  │                                              ▼
  │                                        Grafana (port 3000)
  │                                              ▲
  └── OTLP traces ──────────────────────► Tempo (port 3200)
```

- **Prometheus** pulls (scrapes) metrics from the app every 5 seconds
- The app **pushes** traces to Tempo via OTLP HTTP on port 4318
- **Grafana** queries both Prometheus (for metrics) and Tempo (for traces)

---

## Stopping Everything

```bash
# Stop the app: Ctrl+C in its terminal

# Stop Docker containers
docker compose down
```
