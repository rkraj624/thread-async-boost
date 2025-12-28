# ThreadAsyncBoost

*A Spring Boot laboratory that contrasts blocking and async execution while tuning executors, persisting metrics, and profiling runtime behavior.*

## Table of Contents

1. [Snapshot](#snapshot)
2. [Architecture Overview](#architecture-overview)
3. [Blocking vs Non-Blocking](#blocking-vs-non-blocking)
4. [Executor Tuning](#executor-tuning)
5. [Persistence & Metrics](#persistence--metrics)
6. [Running with MySQL](#running-with-mysql)
7. [Endpoints to Explore](#endpoints-to-explore)
8. [Next Experiments](#next-experiments)

## Snapshot

ThreadAsyncBoost exposes:

- A `WorkController` that orchestrates blocking vs non-blocking flows plus executor metrics.
- `WorkSimulatorService` which simulates I/O-bound work, persisting the outcome in MySQL every time.
- A configurable `ThreadPoolTaskExecutor` via `AsyncExecutorProperties`/`AsyncExecutorConfig` driving the `non-blocking` path.
- A `User` entity and `UserRepository` that log each processing strategy’s duration, thread, and completion timestamp.

This setup makes it easy to compare throughput, queueing, and database pressure between synchronous and async workloads.

## Architecture Overview

### Controller Layer

`WorkController` exposes `/api/compare/blocking`, `/api/compare/non-blocking`, and `/api/threads/pool-stats`. The first two endpoints exercise the same simulated workload through different execution strategies; the third reports live executor statistics.

### Service Layer

`WorkSimulatorService` encapsulates the work simulation. `runBlocking` executes on the caller thread, while `runAsync` is annotated with `@Async("asyncExecutor")` so it runs on the configured executor. Both paths persist a `User` record once the synthetic I/O completes.

### Executor Infrastructure

`AsyncExecutorProperties` holds tuning knobs (core/max pool size, queue capacity, keep-alive, thread prefix). `AsyncExecutorConfig` wires those into a `ThreadPoolTaskExecutor` bean named `asyncExecutor`, which the async service path consumes.

## Blocking vs Non-Blocking

| Metric | Blocking | Non-Blocking |
|--------|----------|--------------|
| Thread usage | caller thread (one per request) | pooled threads with queue buffering |
| Latency | blocks until work completes | returns `CompletableFuture`, completing later |
| Controller behavior | waits for service | releases quickly, work finishes async |
| Database writes | same timing metrics | identical persistence but decoupled |

This project persists every strategy execution so you can query MySQL for historic durations and thread names.

## Executor Tuning

Thread pools follow the heuristic:

```
optimalPoolSize = numberOfCores * (1 + waitTime / serviceTime)
```

`async.executor.*` properties adjust the pool without recompiling:

- `core-pool-size`, `max-pool-size` → limits.
- `queue-capacity` → how many requests wait before rejection.
- `keep-alive-seconds` → how long extras stay alive.
- `thread-name-prefix` → aids tracing.

## Persistence & Metrics

The `User` entity tracks `username`, `strategy`, `durationMs`, `threadName`, and `processedAt`. Every run of either strategy is saved through `UserRepository`, letting you inspect how blocking versus async work hits MySQL over time.

## Running with MySQL

1. Create the database and user (adjust host/credentials if needed):

   ```bash
   mysql -e "CREATE DATABASE IF NOT EXISTS thread_async_boost"
   mysql -e "CREATE USER IF NOT EXISTS 'thread_app'@'%' IDENTIFIED BY 'strongpassword'"
   mysql -e "GRANT ALL PRIVILEGES ON thread_async_boost.* TO 'thread_app'@'%'"
   ```

2. Export JDBC configuration (or edit `application.properties`):

   ```bash
   export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/thread_async_boost?useSSL=false&allowPublicKeyRetrieval=true
   export SPRING_DATASOURCE_USERNAME=thread_app
   export SPRING_DATASOURCE_PASSWORD=strongpassword
   ```

3. Run the app:

   ```bash
   ./mvnw clean spring-boot:run
   ```

## Endpoints to Explore

- `GET /api/compare/blocking` – runs the synchronous path, waits for completion, persists a `User`, and returns timing metadata.
- `GET /api/compare/non-blocking` – enqueues work on the configured executor and immediately returns a `CompletableFuture<WorkOutcome>`.
- `GET /api/threads/pool-stats` – reports `poolSize`, `activeCount`, `corePoolSize`, `maxPoolSize`, `queueSize`, and `completedTaskCount` for the executor.

You can also query the `app_user` table directly to compare durations, thread names, and strategies.

## Next Experiments

- Add Kafka listeners or messaging producers to contrast blocking/async consumption.
- Introduce load tests (Gatling/JMeter) that push `/api/compare` endpoints while tracking pool health.
- Build dashboards that plot `User.durationMs` per strategy alongside pool utilization metrics.

Contributions, new experiments, or performance findings are welcome; ThreadAsyncBoost is a collaborative lab for understanding concurrency in Spring Boot.
