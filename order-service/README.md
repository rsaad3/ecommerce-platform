
# Order Service

## Overview

The Order Service manages customer orders and coordinates the inventory reservation workflow.

**Port:** 8083  
**Database:** order_db  
**Java:** 17  
**Framework:** Spring Boot 3.5.7

## Responsibilities

- Create customer orders.
- Store order items.
- Track order status.
- Publish OrderCreated Kafka events.
- Consume inventory reservation results.
- Update order status asynchronously.

## Database

### orders

Contains order information, including:

- id
- customer_id
- status
- total_amount
- created_at
- updated_at

### order_items

Contains:

- id
- order_id
- product_id
- quantity
- unit_price

Actual column names depend on the project entity mappings.

## Order Status

| Status | Description |
|---|---|
| PENDING | Waiting for inventory processing |
| CONFIRMED | Inventory successfully reserved |
| FAILED | Inventory reservation failed |
| CANCELLED | Order cancelled |
| COMPENSATION_REQUIRED | Compensation needs attention |

## REST APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/orders | Create order |
| GET | /api/orders/{id} | Get order |
| GET | /api/orders | List orders |
| GET | /api/orders/customer/{customerId} | Customer orders |
| POST | /api/orders/{id}/cancel | Cancel order |

## Kafka Integration

### Published Topic

ecommerce.order.events

Producer event:

ORDER_CREATED

### Consumed Topic

ecommerce.inventory.events

Consumer Group:

order-business-group

Events:

- STOCK_RESERVED
- STOCK_RESERVATION_FAILED

## Event-Driven Order Workflow

1. Receive create-order request.
2. Save the order with PENDING status.
3. Publish ORDER_CREATED.
4. Inventory Service processes stock reservation.
5. Inventory publishes the reservation result.
6. Order Service consumes the result.
7. Update order to CONFIRMED or FAILED.

## Idempotency

The consumer ignores inventory results when the order is no longer PENDING.

For stronger guarantees, implement a processed_events table with a unique event_id constraint.

## Important Design Notes

- Order and Inventory use separate databases.
- There is no distributed database transaction.
- Order creation and Kafka publishing are separate operations.
- A failure between database commit and Kafka publishing can leave an order in PENDING.
- Transactional Outbox is planned for a later lesson.
- Event versioning and schema compatibility should be considered in production.
- The asynchronous workflow replaces the direct Inventory REST call for this order creation path.

## Configuration

Local Kafka:

spring.kafka.bootstrap-servers=localhost:9092

Docker Kafka:

spring.kafka.bootstrap-servers=kafka:29092

## Run

```bash
mvn clean install
mvn spring-boot:run
```

## Health Check

```http
GET http://localhost:8083/actuator/health
```

