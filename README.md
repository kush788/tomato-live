# Tomato Live

A real-time food ordering and delivery backend built using Java 21 and Spring Boot.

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
- Docker Compose

## Prerequisites

- Java 21
- Docker Desktop
- Git

## Environment Configuration

Configure the following environment variables before running the application:

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL JDBC URL |
| DB_USERNAME | PostgreSQL username |
| DB_PASSWORD | PostgreSQL password |
| REDIS_HOST | Redis hostname |
| REDIS_PORT | Redis port |
| PAYMENT_WEBHOOK_SECRET | Payment webhook signing secret |
| GROQ_API_KEY | Groq API key |
| GROQ_MODEL | Optional Groq model override |

Never commit API keys, passwords, or secrets to Git.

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
| POST | `/api/orders` | Create an order |
| GET | `/api/orders/{id}` | Retrieve order details |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}/track` | Subscribe to live tracking events |
| GET | `/api/orders/{id}/eta` | Calculate delivery ETA |
| POST | `/api/riders/{id}/location` | Update rider location |
| GET | `/api/riders/{id}/offers` | Retrieve rider offers |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept a rider offer |
| POST | `/api/payments/webhook` | Process payment webhook |
| POST | `/api/support/chat` | Ask the AI support assistant |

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

## Running Tests

Windows:

```powershell
.\mvnw.cmd clean test
```

Linux / macOS:

```bash
./mvnw clean test
```

## Project Documentation

See `architecture.md` for the system architecture, components, and request flows.

## Project Status

Developed as a backend engineering challenge, with a focus on asynchronous dispatch, real-time tracking, payment reliability, and AI-powered customer support.