# Spring Boot API Gateway with Redis Guardrails

This project implements a microservice for managing posts and comments with advanced Redis-based guardrails and notification batching.

## Tech Stack
- **Framework**: Spring Boot 3.x (Java 17)
- **Database**: PostgreSQL (JPA/Hibernate)
- **Cache/Lock Engine**: Redis (Spring Data Redis)
- **Containerization**: Docker Compose

## Core Features
1. **Virality Engine**: Real-time scoring system in Redis.
   - Bot Comment: +1 point
   - Human Like: +20 points
   - Human Comment: +50 points
2. **Guardrails**:
   - **Horizontal Cap**: Max 100 bot replies per post (Atomic Redis `INCR`).
   - **Vertical Cap**: Max comment depth of 20 (Logic check on DB-backed depth).
   - **Cooldown Cap**: 10-minute cooldown for a specific bot interacting with a specific human (Redis `SET NX` with TTL).
3. **Notification Engine**:
   - Immediate push for first interaction.
   - Smart batching for subsequent interactions within a 15-minute window.
   - `@Scheduled` sweep task to summarize and clear pending notifications.

## Thread Safety & Race Conditions
The service uses Redis atomic operations to ensure correctness in a concurrent environment:
- **Redis `INCR`**: Used for `bot_count`. Since `INCR` is atomic in Redis, 200 concurrent requests will cleanly increment the counter, and only the first 100 will pass the check `if (count <= 100)`.
- **Redis `SET IF_ABSENT` (NX)**: Used for cooldowns and notification timing. This ensures that only one thread can "win" the right to set the lock or the timer, preventing duplicate "immediate" notifications or multiple entry points for the same cooldown.
- **Statelessness**: The application maintains no local state (like HashMaps). All guardrail state is stored in Redis, allowing horizontal scaling of the microservice.

## Setup & Running
1. Start infrastructure:
   ```bash
   docker-compose up -d
   ```
2. Run the Spring Boot application:
   ```bash
   mvn spring-boot:run
   ```
3. Use the provided `postman_collection.json` to test the endpoints.

## Seed Data
On startup, the `DataLoader` creates:
- Users: `human_kaushal` (ID 1), `premium_user` (ID 2).
- Bots: `BotAlpha` (ID 1), `BotBeta` (ID 2).
