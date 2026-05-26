# Enterprise Spring Boot API

A reference-architecture Spring Boot project for backend developer interviews.
Covers **REST**, **GraphQL**, **RabbitMQ**, **CronJobs**, and **PostgreSQL** — all containerised with **Podman**.

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                         api/                                    │
│   ┌──────────────────────┐   ┌──────────────────────────────┐  │
│   │  rest/               │   │  graphql/                    │  │
│   │  ProductController   │   │  ProductGraphQLController    │  │
│   │  OrderController     │   │  OrderGraphQLController      │  │
│   │  GlobalExHandler     │   └──────────────────────────────┘  │
│   └──────────────────────┘                                      │
├─────────────────────────────────────────────────────────────────┤
│                       application/                              │
│   ┌───────────────┐   ┌──────────────┐   ┌───────────────────┐ │
│   │ ProductService│   │ OrderService │   │  DTOs / Mappers   │ │
│   └───────────────┘   └──────────────┘   └───────────────────┘ │
├─────────────────────────────────────────────────────────────────┤
│                         domain/                                 │
│   ┌────────────┐   ┌───────────────────┐   ┌────────────────┐  │
│   │  Entities  │   │   Repositories    │   │  Domain Events │  │
│   │  Product   │   │ (Spring Data JPA) │   │OrderCreatedEvt │  │
│   │  Order     │   └───────────────────┘   └────────────────┘  │
│   │  OrderItem │                                                │
│   └────────────┘                                                │
├─────────────────────────────────────────────────────────────────┤
│                      infrastructure/                            │
│  ┌─────────────────┐  ┌────────────────┐  ┌─────────────────┐  │
│  │  messaging/     │  │  scheduler/    │  │  persistence/   │  │
│  │  RabbitMQConfig │  │  Inventory     │  │  (JPA impls)    │  │
│  │  OrderProducer  │  │  OrderCleanup  │  └─────────────────┘  │
│  │  OrderConsumer  │  └────────────────┘                       │
│  └─────────────────┘                                           │
└─────────────────────────────────────────────────────────────────┘
```

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.2 / Java 21 |
| REST API | Spring MVC + SpringDoc OpenAPI |
| GraphQL | Spring for GraphQL + GraphiQL |
| Messaging | Spring AMQP + RabbitMQ |
| Cron Jobs | Spring Scheduling (`@Scheduled`) |
| Database | PostgreSQL 16 + Spring Data JPA |
| Migrations | Flyway |
| Mapping | MapStruct |
| Boilerplate | Lombok |
| Container | Podman + podman-compose |

---

## Running with Podman (zero local installs required)

```bash
# 1. Install podman and podman-compose
sudo apt install podman podman-compose   # Debian/Ubuntu
# or
brew install podman podman-compose       # macOS

# 2. Start PostgreSQL + RabbitMQ + App
podman-compose up -d

# 3. Watch logs
podman-compose logs -f app

# 4. Stop everything
podman-compose down
```

### Running infrastructure only (for local development)

```bash
# Start only DB and MQ, run app via IDE / mvn
podman-compose up -d postgres rabbitmq

# Then run the app locally
./mvnw spring-boot:run
```

---

## Available Endpoints

### REST (base path `/api/v1`)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/products` | List products (paginated) |
| GET | `/products/{id}` | Get product by ID |
| GET | `/products/category/{cat}` | Filter by category |
| GET | `/products/search?name=` | Search by name |
| POST | `/products` | Create product |
| PATCH | `/products/{id}` | Update product |
| DELETE | `/products/{id}` | Delete product |
| GET | `/orders` | List orders |
| GET | `/orders/{id}` | Get order |
| GET | `/orders/customer/{id}` | Orders by customer |
| POST | `/orders` | Create order |
| PATCH | `/orders/{id}/status?status=` | Update order status |

### Swagger UI
```
http://localhost:8080/api/v1/swagger-ui.html
```

### GraphQL (GraphiQL)
```
http://localhost:8080/api/v1/graphiql
```

Example query:
```graphql
query {
  products(page: 0, size: 5) {
    content { id name price stock category }
    totalElements totalPages
  }
}
```

Example mutation:
```graphql
mutation {
  createProduct(input: {
    name: "Keyboard Pro"
    price: 129.99
    stock: 50
    category: "ELECTRONICS"
  }) {
    id name price
  }
}
```

### RabbitMQ Management UI
```
http://localhost:15672   user: guest / pass: guest
```

### Actuator (health, metrics)
```
http://localhost:8080/api/v1/actuator/health
```

---

## Key Design Decisions (Interview Talking Points)

### 1. Layered / Clean Architecture
- **api** — HTTP/GraphQL adapters only; no business logic
- **application** — Use-cases (services), DTOs, mappers
- **domain** — Entities, repository interfaces, domain events (framework-agnostic)
- **infrastructure** — JPA, messaging, scheduling (all the "dirty" framework code)

### 2. PostgreSQL + JPA + Flyway
- `spring.jpa.ddl-auto=validate` — JPA never modifies schema; Flyway owns it
- HikariCP connection pool configured for production throughput
- `@Transactional(readOnly = true)` on service class, overridden per write method (query-plan hint + connection pool optimisation)

### 3. RabbitMQ — Topic Exchange + DLQ Pattern
- `OrderCreatedEvent` is published **after** successful DB commit
- Dead-Letter Queue (DLQ) catches messages that exhaust retry attempts
- Messages serialised as JSON via `Jackson2JsonMessageConverter`
- Retry configured in `application.yml` (3 attempts, exponential back-off)

### 4. CronJobs (`@Scheduled`)
- `InventoryScheduler` — daily 08:00, reports low-stock products
- `OrderCleanupScheduler` — hourly, auto-cancels stale PENDING orders
- `@EnableScheduling` on main class; each job is a Spring `@Component`

### 5. GraphQL
- Schema-first (`schema.graphqls`) — single source of truth
- Same service layer reused by both REST and GraphQL controllers
- GraphiQL enabled in dev for interactive exploration

### 6. Podman (rootless containers)
- Uses `Containerfile` (OCI-compatible, identical syntax to Dockerfile)
- Multi-stage build: Maven build stage → slim JRE runtime stage
- Non-root user in container (security best practice)
- `healthcheck` on both Postgres and RabbitMQ — app only starts after they're ready

---

## Project Structure

```
spring-boot/
├── Containerfile                          # Podman multi-stage build
├── podman-compose.yml                     # PostgreSQL + RabbitMQ + App
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/enterprise/
    │   │   ├── EnterpriseApiApplication.java
    │   │   ├── api/
    │   │   │   ├── rest/controller/       # REST controllers
    │   │   │   │   ├── ProductController
    │   │   │   │   └── OrderController
    │   │   │   ├── rest/advice/           # Global exception handler
    │   │   │   └── graphql/              # GraphQL resolvers
    │   │   │       ├── ProductGraphQLController
    │   │   │       └── OrderGraphQLController
    │   │   ├── application/
    │   │   │   ├── service/               # Business use-cases
    │   │   │   ├── dto/request|response/  # Input/output DTOs
    │   │   │   └── mapper/               # MapStruct mappers
    │   │   ├── domain/
    │   │   │   ├── entity/               # JPA entities + enums
    │   │   │   ├── repository/           # Spring Data interfaces
    │   │   │   ├── event/                # Domain events (POJOs)
    │   │   │   └── exception/            # Domain exceptions
    │   │   ├── infrastructure/
    │   │   │   ├── messaging/
    │   │   │   │   ├── config/           # RabbitMQ topology
    │   │   │   │   ├── producer/         # Event publishers
    │   │   │   │   └── consumer/         # Event listeners
    │   │   │   └── scheduler/            # Cron jobs
    │   │   └── config/                   # OpenAPI, etc.
    │   └── resources/
    │       ├── application.yml
    │       ├── graphql/schema.graphqls
    │       └── db/migration/             # Flyway SQL scripts
    └── test/
        └── java/com/enterprise/
            ├── api/                      # @WebMvcTest controller tests
            └── application/              # @ExtendWith Mockito unit tests
```
