# Tomato Live - System Architecture

## 1. Overview

Tomato Live is a real-time food ordering and delivery backend built using Java 21 and Spring Boot.

The system supports order management, JWT-based authentication, payment validation, asynchronous rider dispatch, rider location tracking, delivery ETA estimation, and AI-powered customer support.

The architecture uses PostgreSQL for persistent storage and Redis GEO for rider location management.

### Live Deployment

- **API Base URL:** https://tomato-live-api-cjap.onrender.com
- **Swagger Documentation:** https://tomato-live-api-cjap.onrender.com/docs
- **Health Check:** https://tomato-live-api-cjap.onrender.com/actuator/health
## 2. Technology Stack

| Component | Technology | Responsibility |
|---|---|---|
| Backend | Java 21, Spring Boot | REST APIs and business logic |
| Database | PostgreSQL | Persistent application data |
| Spatial database image | PostGIS | PostgreSQL spatial extension |
| Cache and location | Redis GEO | Rider location indexing |
| Database migrations | Flyway | Version-controlled schema |
| Async processing | Transactional Outbox | Reliable dispatch event processing |
| Live communication | Server-Sent Events | Order and rider updates |
| AI support | Groq API | Customer support responses |
| Build | Maven | Dependency management and tests |
| Infrastructure | Docker Compose | Local PostgreSQL and Redis |

## 3. Authentication and Authorization

The application uses Spring Security and JWT-based authentication.

Supported roles include:

- CUSTOMER
- RESTAURANT
- RIDER
- ADMIN

Authenticated requests use JWT bearer tokens. Role-based authorization restricts access to protected operations.

Login endpoint:

```text
POST /api/auth/login
```
## 4. High-Level Architecture

```text
                 CLIENT APPLICATIONS
                         |
                         v
                SPRING BOOT REST API
                         |
          +--------------+--------------+
          |              |              |
          v              v              v
      ORDER API      RIDER API      SUPPORT API
          |              |              |
          v              v              v
      ORDER SERVICE  LOCATION SERVICE  GROQ API
          |
          v
      POSTGRESQL
          |
          +--------------------------+
          |                          |
          v                          v
    DISPATCH OUTBOX             PAYMENT DATA
          |
          v
    BACKGROUND WORKER
          |
          v
    DISPATCH SERVICE
          |
          v
       REDIS GEO
          |
          v
     RIDER SELECTION
          |
          v
      RIDER OFFERS
```

## 5. Order Management

The Order API supports order creation, retrieval, and status updates.

### Order creation

1. The client submits an order with an `Idempotency-Key`.
2. The service validates the request.
3. The order and associated payment record are persisted.
4. Repeated requests with the same idempotency key are protected against duplicate order creation.

### Order lifecycle

```text
PLACED
   |
   v
ACCEPTED
   |
   v
READY
   |
   v
PICKED_UP
   |
   v
DELIVERED
```

Order cancellation is also supported through lifecycle validation.

Payment success is required before an order can progress beyond PLACED.

## 6. Asynchronous Rider Dispatch

Dispatch processing is separated from the HTTP order-status request.

When an order becomes READY:

1. An `ORDER_READY` event is stored in the dispatch outbox.
2. A scheduled background worker claims pending outbox records.
3. The dispatch service checks whether the order is eligible for assignment.
4. Redis GEO is queried for nearby riders.
5. Rider availability, location freshness, and active-order capacity are checked.
6. A rider offer is created with a 30-second expiry.
7. The rider can accept the offer.
8. The order is assigned after acceptance and validation.

The outbox uses database-backed event records and supports retry processing.

Database row locking and `FOR UPDATE SKIP LOCKED` are used in dispatch processing to coordinate workers.

## 7. Rider Location Management

Rider coordinates are maintained in Redis using GEO operations.

The Redis key is:

```text
riders:locations
```

Rider location updates:

1. Receive rider ID, latitude, and longitude.
2. Update the rider's latest location timestamp.
3. Mark the rider available.
4. Update the Redis GEO index.
5. Publish location updates for the rider's assigned active orders.

Riders are considered offline when their location has not been refreshed within 60 seconds.

## 8. Real-Time Order Tracking

The tracking API uses Server-Sent Events (SSE).

Endpoint:

```text
GET /api/orders/{id}/track
```

Two event types are published:

- `order-status`: emitted when the order status changes.
- `rider-location`: emitted when the assigned rider's location changes.

The current SSE implementation maintains emitter subscriptions in application memory using concurrent collections.

This implementation is suitable for the current single-instance application. A multi-instance deployment would need shared event distribution, such as Redis Pub/Sub or another messaging system.

## 9. Delivery ETA

The ETA service calculates an approximate delivery estimate.

Destination selection:

- READY: restaurant coordinates.
- PICKED_UP: customer delivery coordinates.

The service retrieves the assigned rider's current Redis GEO location and calculates straight-line distance using the Haversine formula.

An assumed average speed of 20 km/h is used to estimate travel time.

The estimate is not road-aware and does not account for live traffic or route restrictions.

Endpoint:

```text
GET /api/orders/{id}/eta
```

## 10. Payment Webhook Processing

The payment webhook endpoint accepts payment events.

Endpoint:

```text
POST /api/payments/webhook
```

Processing includes:

1. HMAC-SHA256 signature verification.
2. Timestamp validation.
3. Payment event validation.
4. Duplicate event protection using a unique event record.
5. Payment status update.

Webhook event processing is idempotent, preventing the same event from being applied multiple times.

## 11. AI Customer Support

The support API accepts an order ID and a customer question.

Endpoint:

```text
POST /api/support/chat
```

Processing:

1. Retrieve the requested order from PostgreSQL.
2. Build context using available order information.
3. Send the context and question to the Groq API.
4. Validate the generated response against basic unsupported-claim checks.
5. Return the support response.

The AI assistant is instructed to use only supplied order information and avoid inventing delivery details.

The API key is configured through the `GROQ_API_KEY` environment variable.

## 12. Database Schema

The application uses PostgreSQL with Flyway migrations.

Core tables include:

- `customers`
- `restaurants`
- `riders`
- `orders`
- `rider_offers`
- `payments`
- `payment_webhook_events`
- `dispatch_outbox`

The order table also stores optional delivery coordinates.

## 13. Reliability and Concurrency

Reliability mechanisms implemented include:

- Idempotency keys for order creation.
- Database transactions for order operations.
- Transactional outbox for dispatch events.
- Database row locking during rider offer acceptance.
- `SKIP LOCKED` for outbox worker coordination.
- Capacity checks before rider assignment.
- Offer expiry and retry handling.
- Idempotent payment webhook event processing.
- Rider location freshness checks.

Additional concurrency and load testing is required to validate behavior under high traffic.

## 14. Local Infrastructure

Docker Compose starts:

- PostgreSQL with PostGIS.
- Redis.

Spring Boot connects to both services using configurable environment variables.

## 15. Future Improvements

Potential production improvements include:

- Distributed event streaming using Kafka or RabbitMQ.
- Shared SSE event distribution across application instances.
- Road-aware ETA using a routing provider.
- Automated dispatch concurrency and load testing.
- API rate limiting and monitoring.
- Production deployment with centralized logs and metrics.

## 16. Deployment Architecture

The application is deployed using Render.

Deployment components:

- Docker-based Spring Boot web service.
- Render PostgreSQL database with PostGIS enabled.
- Render Redis-compatible Key Value service.
- Environment-based configuration for database credentials, JWT signing, payment webhook verification, and application settings.

The application exposes an Actuator health endpoint for deployment health checks.

The current deployment is a single application instance. In-memory SSE subscriptions are therefore not shared across multiple instances.

## 17. Testing and Verification

### Automated Tests

The recorded automated test run completed with:

- 11 tests executed.
- 0 failures.
- 0 errors.
- 0 skipped tests.

Run the test suite locally using `.\mvnw.cmd clean test`.

### Functional Verification

The following workflows have been manually verified:

- Complete order lifecycle through DELIVERED.
- Payment webhook signature verification and duplicate-event handling.
- Rider offer creation and acceptance.
- Server-Sent Events for order-status and rider-location updates.
- AI customer support using the Groq API.

### Local Concurrency Verification

| Test | Result |
|---|---|
| 10 concurrent order requests | 10 successful |
| 50 concurrent order requests | 50 successful |
| 100 concurrent order requests | Not yet verified |

These are local test results, not a production capacity benchmark.

### Known Limitations

- ETA uses straight-line distance and an assumed average speed, not road routing or live traffic.
- SSE subscriptions are held in application memory and are not shared across instances.
- AI support depends on the availability and configuration of the external Groq API.
- High-concurrency dispatch and sustained production load require further testing.
- Distributed event streaming, rate limiting, and centralized observability remain future improvements.
