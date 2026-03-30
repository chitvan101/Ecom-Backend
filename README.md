# E-Commerce Order Processing System — Microservices

A production-grade distributed backend built with Spring Boot microservices.

## Tech Stack
- **Java 17** + **Spring Boot 3.2**
- **Spring Cloud** (Eureka, Gateway, OpenFeign)
- **Apache Kafka** — async event-driven messaging
- **MySQL 8** — one database per service
- **Docker Compose** — run everything with one command
- **Swagger UI** — interactive API docs per service

## Architecture
```
Client → API Gateway (8080)
           ├── User Service    (8081) → user_db
           ├── Product Service (8082) → product_db
           └── Order Service   (8083) → order_db
                    │
                 [Kafka] ──→ Notification Service (8084)

All services register with Eureka (8761)
```

## Quick Start

### Option A — Docker (recommended)
```bash
docker-compose up --build
```
That's it. Everything starts automatically.

### Option B — Run locally (IntelliJ)
1. Start MySQL on port 3306
2. Start Kafka on port 9092 (or use Docker just for infra: `docker-compose up mysql kafka zookeeper`)
3. Run services **in this order**:
   - `service-registry`
   - `api-gateway`
   - `user-service`, `product-service`, `order-service`, `notification-service`

## Service URLs
| Service | Port | Swagger |
|---|---|---|
| Eureka Dashboard | 8761 | http://localhost:8761 |
| API Gateway | 8080 | — |
| User Service | 8081 | http://localhost:8081/swagger-ui.html |
| Product Service | 8082 | http://localhost:8082/swagger-ui.html |
| Order Service | 8083 | http://localhost:8083/swagger-ui.html |

## Sample API Flow

### 1. Register a user
```
POST http://localhost:8080/api/users/register
{
  "name": "Rahul Sharma",
  "email": "rahul@example.com",
  "password": "secret123",
  "phone": "9876543210"
}
```

### 2. Login
```
POST http://localhost:8080/api/users/login
{
  "email": "rahul@example.com",
  "password": "secret123"
}
→ returns JWT token
```

### 3. Browse products
```
GET http://localhost:8080/api/products
GET http://localhost:8080/api/products/search?name=iPhone
```

### 4. Place an order
```
POST http://localhost:8080/api/orders
{
  "userId": 1,
  "userEmail": "rahul@example.com",
  "shippingAddress": "123 Main St, Mumbai",
  "items": [
    { "productId": 1, "quantity": 2 },
    { "productId": 3, "quantity": 1 }
  ]
}
→ Order saved, Kafka event published, email sent via Notification Service
```

### 5. Check orders
```
GET http://localhost:8080/api/orders/user/1
```

## Configure Email (Notification Service)
Edit `notification-service/src/main/resources/application.yml`:
```yaml
spring.mail.username: your-gmail@gmail.com
spring.mail.password: your-16-char-app-password  # Gmail App Password
```
Or set env vars: `MAIL_USER` and `MAIL_PASS` in docker-compose.yml.

To get a Gmail App Password: Google Account → Security → 2-Step Verification → App Passwords.

## Design Decisions

**Why Kafka instead of direct REST from Order → Notification?**
Decoupling. Order Service doesn't know Notification Service exists.
If Notification Service is down, orders still succeed — events are retained
in Kafka and processed when the service recovers. This is fault tolerance.

**Why database-per-service?**
Each service owns its data. No shared schema = no coupling.
Services can be scaled, deployed, and updated independently.

**Why OpenFeign for Order → Product calls?**
Synchronous REST with load balancing via Eureka. Feign turns an HTTP call
into a simple Java interface — clean, readable, and testable.
