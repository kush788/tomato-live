# Tomato Live

A real-time food ordering and delivery backend built using Java 21 and Spring Boot, designed around reliable asynchronous rider dispatch, payment validation, and live order tracking.

## Live Deployment

- **Base URL:** https://tomato-live-api-cjap.onrender.com
- **API Documentation (Swagger):** https://tomato-live-api-cjap.onrender.com/docs
- **Health Check:** https://tomato-live-api-cjap.onrender.com/actuator/health

The application is deployed on Render. The free web service may spin down after inactivity, causing a delay on the first request.

## Features

- Idempotent order creation.
- Order lifecycle and payment validation.
- PostgreSQL database with Flyway migrations.
- Redis GEO-based rider location tracking.
- Asynchronous rider dispatch using the transactional outbox pattern.
- Rider offer acceptance with capacity checks and expiry.
- Signed and idempotent payment webhooks.
- Real-time order tracking using Server-Sent Events (SSE).
- Rider location updates through SSE.
- Delivery ETA estimation.
- AI-powered customer support using Groq.
- JWT-based authentication and role-based access.

## Technology Stack

- Java 21
- Spring Boot
- Spring Data JPA
- Spring Security
- PostgreSQL / PostGIS
- Redis
- Flyway
- Maven
- Groq API
- Docker / Docker Compose

## Prerequisites

- Java 21
- Docker Desktop
- Git

## Environment Configuration

Use .env.example as a reference for the environment variables required by the application.

Replace the placeholder values with valid local credentials.

The application does not automatically load .env files. Set environment variables through your operating system, IDE run configuration, or deployment platform.

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL JDBC URL |
| DB_USERNAME | PostgreSQL username |
| DB_PASSWORD | PostgreSQL password |
| REDIS_HOST | Redis hostname |
| REDIS_PORT | Redis port |
| JWT_SECRET | JWT signing secret (at least 32 bytes) |
| JWT_EXPIRATION_MS | JWT expiration time in milliseconds |
| PAYMENT_WEBHOOK_SECRET | Payment webhook signing secret |
| GROQ_API_KEY | Groq API key for AI support |
| GROQ_MODEL | Optional Groq model override |
| EVAL_ENABLED | Enables evaluation endpoints |
| PORT | Application port; defaults to 8080 |

Never commit .env, API keys, passwords, or production secrets to Git. The committed .env.example must contain placeholders only.
## Running Locally

### 1. Clone the repository

```bash
git clone https://github.com/kush788/tomato-live.git
cd tomato-live
```

### 2. Start PostgreSQL and Redis

```bash
docker compose up -d
```

### 3. Configure environment variables

Set the required environment variables in your operating system or IDE run configuration.

### 4. Start the application

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux / macOS:

```bash
./mvnw spring-boot:run
```

The application runs at:

`http://localhost:8080`

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/login` | Authenticate a user |
| POST | `/api/orders` | Create an order |
| GET | `/api/orders/{id}` | Retrieve order details |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}/track` | Subscribe to live tracking events |
| GET | `/api/orders/{id}/eta` | Calculate delivery ETA |
| POST | `/api/riders/{id}/location` | Update rider location |
| GET | `/api/riders/{id}/offers` | Retrieve rider offers |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept a rider offer |
| POST | `/api/payments/webhook` | Process payment webhook |
| POST | `/api/eval/actors` | Evaluation actor endpoint |
| POST | `/api/support/ask` | Ask the AI support assistant |
| POST | `/api/support/chat` | Chat with the AI support assistant |

Order creation requires an `Idempotency-Key` request header.

## Order Lifecycle

```text
PLACED -> ACCEPTED -> READY -> PICKED_UP -> DELIVERED
```

Order cancellation is also supported, subject to lifecycle validation.

## Real-Time Tracking

The order tracking endpoint uses Server-Sent Events:

```text
GET /api/orders/{id}/track
```

It publishes:
- `order-status` events when the order status changes.
- `rider-location` events when the assigned rider's location changes.

## Delivery ETA

ETA estimation uses the Haversine formula to calculate straight-line distance and an assumed average speed of 20 km/h.

It is an approximate estimate, not road-aware navigation.

## AI Customer Support

The support endpoint accepts an order ID and customer question.

Example request:

```json
{
  "orderId": "YOUR_ORDER_UUID",
  "question": "What is the current status of my order?"
}
```

The assistant uses order information retrieved from the database and Groq to generate responses.

A valid Groq API key must be configured for AI-powered responses.

## Running Tests

Windows:

```powershell
.\mvnw.cmd clean test
```

Linux / macOS:

```bash
./mvnw clean test
```

### Recorded Verification Results

The latest automated test run completed successfully:

- 11 tests executed.
- 0 failures.
- 0 errors.
- 0 skipped tests.
- Build successful.

Local concurrent order creation tests:

| Concurrent Requests | Successful Requests |
|---:|---:|
| 10 | 10 |
| 50 | 50 |
| 100 | Not yet verified |

These results represent local verification, not a production load benchmark. High-concurrency dispatch and sustained production performance require further testing.

See [architecture.md](architecture.md) for additional testing details and known limitations.
## Deployment

The project includes a Dockerfile for containerized deployment.

The application is deployed on Render with:
- A Docker-based web service.
- PostgreSQL with PostGIS.
- Redis-compatible Key Value storage.

Configure the environment variables in the hosting provider rather than committing secrets to the repository.

## Project Documentation

See `architecture.md` for the system architecture, components, and request flows.

## Project Status

Developed as a backend engineering challenge, with a focus on asynchronous dispatch, real-time tracking, payment reliability, concurrency safety, and AI-powered customer support.
