# Flash Sale Backend

# Overview
Flash Sale Backend is a personal project inspired by observing the extreme traffic generated during high-demand events such as BLACKPINK concert ticket sales. The project explores how modern e-commerce platforms handle tens of thousands of concurrent purchase requests while preventing overselling, maintaining consistency, and remaining highly available under heavy load.

Rather than focusing solely on implementing an order management system, the project investigates the engineering challenges behind high-concurrency systems, including race conditions, database contention, event-driven processing, failure recovery, and distributed system reliability.

The backend is implemented using Spring Boot and follows production-grade architectural patterns including optimistic locking, Redis-based admission control, asynchronous event processing with Kafka, and the Outbox Pattern for reliable event publishing.

---

# Problem Statement
Flash sale systems experience massive bursts of concurrent traffic within a very short period of time. During a popular product launch or concert ticket release, thousands of users may attempt to purchase the same item simultaneously.

Without proper concurrency control, systems commonly suffer from:

* Overselling inventory
* Lost updates
* Database contention
* High CPU utilization
* Long response times
* Cascading failures under heavy load

This project not only demonstrates the implementation of a high-concurrency flash sale backend, but also documents the engineering thought process behind its design. Throughout the project, I explore different architectural approaches, evaluate their trade-offs, identify potential failure scenarios, and explain the rationale behind each technology and design decision. Rather than focusing solely on the final solution, this repository aims to showcase the reasoning and iterative decision-making process involved in building a resilient, production-inspired distributed system.

---

# Technology Stack
Backend

* Java 21
* Spring Boot
* Spring Security
* Spring Data JPA
* Supabase

Infrastructure

* Redis
* Apache Kafka
* Docker

Security

* JWT Authentication
* Spring Security Filter Chain
* Role-based authentication

---

# High-Level Architecture
```
                    Client
                       │
                       ▼
                Spring Boot API
                       │
        ┌──────────────┴──────────────┐
        │                             │
        ▼                             ▼
 JWT Authentication              Redis Stock Check
                                      │
                                      ▼
                         Database Transaction
                                      │
                                      ▼
                              Outbox Event
                                      │
                                      ▼
                           Outbox Processor
                                      │
                                      ▼
                                   Kafka
                                      │
                                      ▼
                               Order Consumer
                                      │
                                      ▼
                         Update Order & Inventory
```

---

# Key Features
* JWT Authentication
* Redis-based stock validation
* Optimistic locking
* Kafka asynchronous processing
* Outbox Pattern
* Event-driven architecture
* Failure recovery
* Production-inspired system design

---

# Authentication & Security
Authentication is implemented using JWT and Spring Security.

Unauthenticated endpoints such as login and registration bypass the security filter chain, while all protected endpoints pass through a custom **_JwtAuthenticationFilter_**.

Once a JWT is successfully validated, Spring Security creates an authenticated _**Authentication**_ object and stores it within the _**SecurityContext**_, allowing downstream services to retrieve the authenticated user throughout the lifetime of the request.


---

# Consideration 1
In a high-concurrency system, multiple users can try to update the same product at the same time

This creates a race condition problem
  - User A reads stock = 10
  - User B reads stock = 10
  - Both try to purchase simultaneously
  - Both subtract stock independently

Result without protection:
  - Stock becomes incorrect
  - Overselling happens
  - Data inconsistency occurs

Solution -> Use Optimistic Locking
```java
@Version
    @Column(name = "version", nullable = false)
    private Long version;
```

Assume two users attempt to purchase the same product concurrently.

**Initial State**

- Product version = **0**
- Available stock = **10**

Both users read the product at approximately the same time.

- **User A** reads version **0**
- **User B** reads version **0**

### User A

User A successfully updates the product.

- Stock is deducted.
- Product version is incremented from **0 → 1**.
- The transaction commits successfully.

### User B

User B attempts to update the product using the stale version (**0**).

However, the database record has already been updated by User A and now has version **1**.

Since the versions no longer match:

- The `UPDATE` statement affects **0 rows**.
- Hibernate detects the version mismatch.
- An `OptimisticLockException` is thrown.
- The application can either retry the request or return a conflict response to the client.

### Why Optimistic Locking?

I chose optimistic locking because I expect most users to be reading products rather than updating them at the exact same time. Instead of locking the product whenever someone reads it, the application only checks for conflicts when an update is made.

If another transaction has already modified the product, the update is rejected with an `OptimisticLockException`. The application can then retry the operation or return a conflict response to the user.

This approach allows high concurrency while still preventing lost updates and overselling.

### Handling Optimistic Lock Failures

Optimistic locking prevents conflicting updates, but it also means that concurrent requests may occasionally fail with an `OptimisticLockException`.

To improve the user experience, I adopted a hybrid retry strategy instead of immediately returning an error to the client.

### Automatic Retry

When an `OptimisticLockException` occurs, the application automatically retries the operation using Spring Retry.

```java
@Retryable(
    retryFor = OptimisticLockException.class,
    maxAttempts = 2,
    backoff = @Backoff(delay = 100, multiplier = 2)
)
```
If conflict still persists then we fail gracefully by returning failure message for users and let them try again
```java
 @Recover
    public ProductResponse handleOptimisticLockFailure(UUID id, UpdateProductRequest request, OptimisticLockException e) {
        log.error("Failed to update product id:[{}] after retries due to concurrent updates. Request: {}. Error: {}", id, request, e.getMessage());
        throw new ProductUpdateConflictException("Failed to update product due to concurrent modifications. Please try again.");
    }
```

# Consideration 2

## Reducing Database Load with Redis

While optimistic locking prevents overselling, it does not reduce the number of requests reaching the database.

Consider a flash sale where **300 tickets remain** but **10,000 users** attempt to purchase them simultaneously.

Assuming each user purchases one ticket:

- The first **300 requests** succeed.
- The remaining **9,700 requests** ultimately fail due to insufficient stock.

Although these requests are unsuccessful, the database must still process all **10,000** requests. This results in unnecessary load and can lead to:

- Increased CPU utilization
- Higher response latency
- Lock contention
- Potential database instability under extreme traffic

The goal is to reject requests **before they reach the database** once inventory has been exhausted, allowing the database to process only requests that have a realistic chance of succeeding.

### Solution: Redis as an Admission Control Layer

To achieve this, Redis is introduced as a lightweight admission-control layer in front of the database.

Instead of querying the database first, every purchase request performs an atomic stock check in Redis.

- If sufficient stock exists, the request proceeds to the database for further processing.
- If the requested quantity would result in negative inventory, the request is rejected immediately without touching the database.

By filtering invalid requests at the Redis layer, the system significantly reduces unnecessary database traffic, lowers contention, and improves overall throughput during periods of extremely high demand.

## Edge Case
### Combining Redis with Optimistic Locking

Although Redis effectively filters excessive traffic and performs atomic stock reservations, it **does not eliminate database concurrency issues**.

Redis only ensures that stock reservations are performed safely in memory. Once multiple requests proceed to the database, they can still attempt to update the same product concurrently.

Consider the following scenario:

### Step 1: Redis Stock Reservation

Both purchase requests successfully reserve stock in Redis.

- **Thread 1:** `DECR` → ✅ Success
- **Thread 2:** `DECR` → ✅ Success

Since sufficient stock was available, both requests are allowed to continue to the database.

### Step 2: Database Update

Both transactions load the same version of the product.

- **Thread 1:** Reads version **5**
- **Thread 2:** Reads version **5**

Both transactions attempt to update the product.

- **Thread 1:** `UPDATE product SET version = 6` → ✅ Success
- **Thread 2:** `UPDATE product SET version = 6` → ❌ `OptimisticLockException`

Although Redis successfully reserved stock for both requests, only one database transaction is allowed to commit. The second transaction is rejected because the product version has already been updated.

Without additional handling, Redis would have deducted the stock twice while only one order was successfully persisted, resulting in inconsistent inventory between Redis and the database.

### Maintaining Consistency

To prevent this inconsistency, the application performs a compensating action whenever the database transaction fails.

If any exception occurs during the database operation:

- The reserved stock is immediately restored in Redis.
- The exception is rethrown to allow Spring's transaction management to roll back the database transaction.
- If the exception is an `OptimisticLockException`, Spring Retry automatically retries the entire operation based on the configured retry policy.

By combining Redis for admission control with optimistic locking for database consistency, the system benefits from both high throughput and reliable concurrent updates while ensuring that Redis and the database remain synchronized.

---

# Smoothing Traffic Spikes with Kafka
## Initial Design: Publishing After Transaction Commit

While Redis efficiently rejects requests when inventory is exhausted, it does not eliminate database load entirely.

Consider a scenario where _**1,000 users attempt to purchase a product while sufficient stock is still available**._ Since all of these are valid requests, they would still proceed to the database simultaneously, potentially causing:

- High CPU utilization
- Increased database contention
- Higher response latency
- Reduced system stability during traffic spikes

To address this, I introduced _**Apache Kafka**_ as an asynchronous message queue between the API layer and the order processing workflow.

Instead of processing every valid request immediately, the application follows the following flow:

1. The request is first validated using Redis to ensure sufficient stock is available.
2. A valid order request is accepted and published as an event to Kafka.
3. Kafka buffers incoming events and smooths sudden traffic spikes.
4. Consumers process the events asynchronously at a controlled rate.

This decouples request acceptance from order processing, allowing the system to absorb large bursts of traffic without overwhelming the database.

In the initial design, Kafka also provided built-in retry capabilities and integration with a Dead Letter Queue (DLQ) to handle consumer failures. 

## Revised Order Processing Flow

To better handle high traffic while maintaining consistency, the order processing workflow was redesigned as follows.

### 1. Validate Inventory with Redis

Redis acts as the first layer of admission control.

- Incoming requests first perform an atomic stock check in Redis.
- Requests are rejected immediately if insufficient inventory is available.
- This prevents unnecessary database operations and reduces load during flash-sale events.


### 2. Persist the Order as `PENDING`

If the Redis validation succeeds, a new order is created with a status of `PENDING`.

- The order is persisted within a database transaction.
- A `PENDING` status indicates that the request has been accepted but has not yet completed asynchronous processing.


### 3. Create an `OrderEvent`

Within the same transaction, an `OrderEvent` is created.

The event contains the information required to process the order asynchronously, including:

- `orderId`
- `productId`
- `quantity`

Rather than processing the order immediately, the event represents the intent to continue processing asynchronously through Kafka.

<img width="1938" height="1572" alt="image" src="https://github.com/user-attachments/assets/4c9c5193-6b6e-4c8f-ad50-4b8d535dc677"/>

### 4. Publish the Event Only After a Successful Database Commit

To prevent inconsistencies between the database and Kafka, the application does **not** publish the event immediately.

Instead, the event publication is registered using Spring's `TransactionSynchronization`, allowing it to execute only after the surrounding database transaction has successfully committed.

This guarantees that:

- If the database transaction is rolled back, **no event is published to Kafka**.
- Kafka only receives events for orders that have been successfully persisted.

This prevents scenarios such as:

```text
Kafka event published      ✅
Database transaction rolls back ❌
---------------------------------
Order does not exist, but the consumer still processes the event.
```

After the transaction commits successfully, Spring invokes the `afterCommit()` callback, which safely publishes the `OrderEvent` to Kafka for asynchronous processing.

<img width="1938" height="1572" alt="image" src="https://github.com/user-attachments/assets/e80cfd11-5e91-439c-a27b-63ac119da7f2" />

### 5. Asynchronous Order Processing

Once the event is published, the `OrderConsumer` asynchronously consumes the `OrderEvent` from Kafka.

The consumer is responsible for executing the business logic required to complete the order, including:

- Deducting the product inventory in the database.
- Updating the order status from `PENDING` to `COMPLETED`.

By processing orders asynchronously, the API can respond quickly while the remaining work is performed in the background.


### Failure Handling

To improve reliability, the Kafka consumer is configured with Spring Kafka's `DefaultErrorHandler`.

If an exception is thrown while processing an event:

1. The `DefaultErrorHandler` catches the exception raised by the `@KafkaListener`.
2. Kafka automatically retries processing the same message according to the configured retry policy.
3. If all retry attempts are exhausted, the message is forwarded to a Dead Letter Queue (DLQ).

A dedicated DLQ consumer then handles failed events by performing compensating actions, such as updating the corresponding order status to `CANCELLED`, ensuring that failed orders are handled gracefully rather than remaining indefinitely in the `PENDING` state.

<img width="1938" height="790" alt="image" src="https://github.com/user-attachments/assets/d935a3b4-7763-455d-8f44-fb1c741a4a5a" />

<img width="1938" height="1144" alt="image" src="https://github.com/user-attachments/assets/c65eedd1-686d-4b9c-9e6d-ac704504e236" />

---

# Limitation of the Initial Design

Although publishing the Kafka event after the database transaction commits prevents many consistency issues, I discovered that this approach is still vulnerable to a critical failure scenario.

## Failure Scenario

The order is first persisted to the database with a status of `PENDING`.

After the transaction commits successfully, the application publishes the corresponding `OrderEvent` to Kafka using the `afterCommit()` callback.

However, consider the following sequence of events:

1. The database transaction commits successfully.
2. The `afterCommit()` callback is invoked.
3. Before the Kafka message is successfully published, the application unexpectedly crashes (e.g., JVM crash, process termination, or infrastructure failure).

In this scenario:

- The order has already been committed to the database.
- The Kafka event is never published.
- No consumer receives the event.
- The order remains permanently in the `PENDING` state.

As a result, the database and the messaging system become inconsistent, requiring manual intervention or additional recovery logic.

## Why This Happens

Although `afterCommit()` executes after the database transaction has completed, the Kafka publish operation is still an external asynchronous operation.

The application relies on an in-memory callback to initiate the publish request, but the event itself is not durably persisted before being sent to Kafka.

If the application crashes during this small window, the event is permanently lost.

## The Distributed Systems Problem

This is a classic distributed systems challenge: the database transaction and the Kafka publish operation are two independent systems that cannot be committed atomically.

While the database guarantees that the order is persisted, it provides no guarantee that the corresponding Kafka event will also be published.

Even though this failure window is relatively small, it can still result in:

- Lost events
- Orders remaining indefinitely in the `PENDING` state
- Inconsistent state between the database and Kafka
- Manual recovery or compensating actions

Recognizing this limitation led me to redesign the event publishing mechanism using the **Outbox Pattern**, which guarantees that both the business data and the event are persisted atomically within the same database transaction.


# Final Design: Outbox Pattern

To eliminate the failure window identified in the initial design, I adopted the **Outbox Pattern**, a widely used enterprise pattern for building reliable event-driven systems.

Instead of publishing events directly to Kafka after the database transaction commits, the application first persists the business data and the corresponding event within the **same database transaction**. A separate background process is then responsible for publishing the persisted events to Kafka asynchronously.

This guarantees that an event can never be lost once the business transaction has been successfully committed.


## Why the Outbox Pattern?

The Outbox Pattern addresses the limitations of the previous approach by providing several important guarantees.

### Atomicity

The business data (`Order`) and its corresponding event (`OrderOutbox`) are persisted within the same database transaction.

As a result:

- If the transaction commits successfully, both records are persisted.
- If the transaction rolls back, neither record is written.

This eliminates the possibility of partially completed operations.


### Durability

Instead of existing only in application memory, events are stored persistently in an `order_outbox` table.

If the application crashes after the transaction commits, the event remains safely stored in the database and can be published once the application recovers.


### Decoupling

Publishing events to Kafka is moved outside of the request lifecycle.

A dedicated `OrderOutboxProcessor` periodically retrieves unpublished events, publishes them to Kafka, and updates their processing status.

This keeps the order creation request fast while allowing event delivery to occur asynchronously.


### Reliability

Because events remain persisted until successfully delivered, temporary failures such as:

- Application crashes
- Kafka downtime
- Network interruptions

do not result in lost events.

The processor can safely retry failed publications according to the configured retry policy.


### Scalability

Removing external Kafka communication from the main request transaction keeps order creation lightweight and responsive.

Message delivery is handled independently by the background processor, allowing the system to scale more effectively under heavy load.


## How the Outbox Pattern Works

### 1. Order Creation

When a purchase request is accepted:

- Redis reserves the requested inventory.
- A new `Order` is persisted with a status of `PENDING`.
- An `OrderOutbox` record containing the serialized `OrderEvent` is persisted within the **same database transaction**.
- The request immediately returns a successful response.

At this point, no communication with Kafka has occurred.


### 2. Background Event Publishing

A dedicated `OrderOutboxProcessor` periodically scans the `order_outbox` table for unpublished events.

For each pending event, the processor:

1. Publishes the event to Kafka.
2. Marks the outbox record as `SENT` if successful.
3. Marks the event as `FAILED` after exhausting the configured retry attempts.


### 3. Crash Recovery

If the application crashes immediately after the database transaction commits:

- Both the `Order` and `OrderOutbox` records remain safely persisted.
- Once the application restarts, the `OrderOutboxProcessor` resumes processing unpublished events.
- The event is eventually delivered to Kafka without manual intervention.

This completely eliminates the event-loss window present in the previous implementation.


### 4. Order Processing

Once the event reaches Kafka, the existing `OrderConsumer` continues processing as before.

The consumer:

- Deducts inventory in the database.
- Updates the order status from `PENDING` to `COMPLETED`.
- Completes the order asynchronously.


### Benefits

By introducing the Outbox Pattern, the final architecture achieves:

- **Atomicity** — Business data and event persistence occur within the same transaction.
- **Durability** — Events survive application crashes and restarts.
- **Reliability** — Failed event publications can be retried safely.
- **Scalability** — Request handling is decoupled from message publishing.
- **Eventual Consistency** — Orders and downstream consumers remain synchronized through reliable asynchronous messaging.

Most importantly, this design eliminates the possibility of an order being permanently stuck in the `PENDING` state due to a crash between the database commit and Kafka publication, making the event publishing process significantly more resilient.


# Lessons Learned

Building this project taught me that solving one bottleneck often exposes another.

I initially introduced Redis to reduce database contention, but later discovered that reliable event publishing remained vulnerable to failures occurring between the database commit and Kafka publication.

This led me to redesign the architecture using the Outbox Pattern, highlighting an important lesson in distributed systems: improving scalability alone is not sufficient—systems must also be designed to remain correct in the presence of failures.

Throughout the project, each architectural decision was driven not only by performance considerations, but also by identifying limitations, evaluating trade-offs, and iteratively improving the overall design.

