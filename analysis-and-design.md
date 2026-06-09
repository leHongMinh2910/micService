# Analysis and Design — Business Process Automation Solution

> **Goal**: Analyze a specific business process and design a service-oriented automation solution (SOA/Microservices).
> Scope: 4–6 week assignment — focus on **one business process**, not an entire system.

**References:**

1. _Service-Oriented Architecture: Analysis and Design for Services and Microservices_ — Thomas Erl (2nd Edition)
2. _Microservices Patterns: With Examples in Java_ — Chris Richardson
3. _Bài tập — Phát triển phần mềm hướng dịch vụ_ — Hung Dang (available in Vietnamese)

---

## Part 1 — Analysis Preparation

### 1.1 Business Process Definition

1.1 Business Process Definition
Domain: Online Football Ticket Booking
Business Process: Ticket Ordering and Order Completion
Actors: Customer, Payment Gateway, Ticket Booking System
Scope:
This business process covers the end-to-end flow from ticket selection and reservation to pending order creation, payment confirmation, order completion, sold-out notification, and timeout-based order failure handling. User registration and login are treated as preconditions and are not part of the core process analysis.

```mermaid
flowchart TD
    A[Customer selects ticket and quantity] --> B[Submit ticket order request]
    B --> C[Validate request]
    C --> D[Reserve ticket inventory]

    D --> E{Tickets available?}

    E -->|No| F[Send sold-out notification]
    E -->|Yes| G[Create pending order]
    G --> H[Generate payment reference and QR]
    H --> I[Send pending order notification]

    I --> J[Customer makes payment]
    J --> K[Receive payment confirmation]
    K --> L[Mark order as completed]
    L --> M[Send completed order notification]

    G --> N{Payment timeout?}
    N -->|Yes| O[Mark order as failed]
    O --> P[Restore ticket inventory]
    P --> Q[Send failed order notification]

```

### 1.2 Existing Automation Systems

List existing systems, databases, or legacy logic related to this process.

| System Name | Type | Current Role | Interaction Method |
| ----------- | ---- | ------------ | ------------------ |
|             |      |              |                    |

> If none exist, state: _"None — the process is currently performed manually."_

### 1.3 Non-Functional Requirements

Non-functional requirements serve as input for identifying Utility Service and Microservice Candidates in step 2.7.
| Requirement | Description |
| ----------- | ---- |
|Performance | The system should process ticket reservation and order updates with low latency so that users can receive timely booking and payment status feedback.|
|Security | Only authenticated users should be allowed to place ticket orders, and payment confirmation should only be accepted from trusted webhook sources.|
|Scalability | The system should support increasing ticket booking requests and asynchronous event traffic without tight accepted from trusted webhook sources.|
|Availability | Core ticket ordering and order tracking functions should remain available even if notification delivery or coupling between services.|

---

## Part 2 — REST/Microservices Modeling

### 2.1 Decompose Business Process & 2.2 Filter Unsuitable Actions

| Action | Actor | Description | Suitable? |
|---|---|---|:---:|
| Customer selects ticket and quantity | Customer | The customer browses and selects tickets and the desired quantity via the UI. | ❌ |
| Submit ticket order request | Ticket Booking System | The system receives and starts processing the ticket booking request. | ✅ |
| Validate request | Ticket Booking System | The system validates the incoming request payload and data integrity. | ✅ |
| Reserve ticket inventory | Ticket Booking System | The system temporarily locks the requested quantity of tickets. | ✅ |
| Send sold-out notification | Ticket Booking System | The system notifies the customer if tickets are out of stock. | ✅ |
| Create pending order | Ticket Booking System | The system creates a new order record with PENDING status. | ✅ |
| Generate payment reference and QR | Ticket Booking System | The system generates payment details and a QR code snippet for the transaction. | ✅ |
| Send pending order notification | Ticket Booking System | The system pushes the pending order and payment QR details to the customer. | ✅ |
| Customer makes payment | Customer | The customer manually transfers funds via their banking application. | ❌ |
| Receive payment confirmation | Ticket Booking System | The system receives the webhook event confirming a successful payment from the Gateway. | ✅ |
| Mark order as completed | Ticket Booking System | The system updates the order status from PENDING to COMPLETED. | ✅ |
| Send completed order notification | Ticket Booking System | The system notifies the customer of the successful payment and confirmed order. | ✅ |
| Detect payment timeout | Ticket Booking System | The system identifies if a pending order has exceeded the allowed payment time. | ✅ |
| Mark order as failed | Ticket Booking System | The system updates the timed-out order status to FAILED. | ✅ |
| Restore ticket inventory | Ticket Booking System | The system returns the reserved tickets for the failed order back to the inventory pool. | ✅ |
| Send failed order notification | Ticket Booking System | The system notifies the customer that their order was cancelled due to timeout. | ✅ |

### 2.3 Entity Service Candidates

Identify business entities and group reusable (agnostic) actions into Entity Service Candidates.

| Entity | Service Candidate     | Agnostic Actions                                                                                                       |
| ------ | --------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| Ticket | Ticket Entity Service | Retrieve ticket data; check ticket availability; reserve ticket inventory; restore ticket inventory after failed order |
| Order  | Order Entity Service  | Create order; retrieve user orders; update order status to PENDING, COMPLETED, or FAILED                               |

### 2.4 Task Service Candidate

Group process-specific (non-agnostic) actions into a Task Service Candidate.

| Non-agnostic Action                                        | Task Service Candidate       |
| ---------------------------------------------------------- | ---------------------------- |
| Submit ticket order request                                | Ticket Ordering Task Service |
| Coordinate ticket reservation                              | Ticket Ordering Task Service |
| Handle booking result for the ticket ordering process      | Ticket Ordering Task Service |
| Coordinate pending order creation                          | Ticket Ordering Task Service |
| Coordinate payment completion for the order                | Ticket Ordering Task Service |
| Coordinate timeout-based failure handling                  | Ticket Ordering Task Service |
| Coordinate ticket inventory restoration after failed order | Ticket Ordering Task Service |
| Trigger business notifications during the ordering process | Ticket Ordering Task Service |

### 2.5 Identify Resources

Map entities/processes to REST URI Resources.

| Entity / Process        | Resource URI              |
| ----------------------- | ------------------------- |
| Ticket                  | /ticket/get               |
| Ticket ordering process | /order                    |
| Order                   | /api/orders/user/{userId} |
| Payment confirmation    | /sepay/webhook            |

### 2.6 Associate Capabilities with Resources and Methods

| Service Candidate            | Capability                   | Resource                  | HTTP Method |
| ---------------------------- | ---------------------------- | ------------------------- | ----------- |
| Ticket Entity Service        | Retrieve ticket data         | /ticket/get               | GET         |
| Ticket Ordering Task Service | Submit ticket order request  | /order                    | POST        |
| Order Entity Service         | Retrieve user orders         | /api/orders/user/{userId} | GET         |
| Payment Processing Service   | Receive payment confirmation | /sepay/webhook            | POST        |

### 2.7 Utility Service & Microservice Candidates

Based on Non-Functional Requirements (1.3) and Processing Requirements, identify cross-cutting utility logic or logic requiring high autonomy/performance.

| Candidate                  | Type (Utility / Microservice) | Justification                                                                                                                                     |
| -------------------------- | ----------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| Notification Service       | Utility Service               | Provides cross-cutting notification logic for order-created, sold-out, completed, and failed states, and delivers realtime updates to the client. |
| Payment Processing Service | Microservice                  | Handles external payment webhook integration and publishes payment confirmation events independently from core ticket and order management logic. |

### 2.8 Service Composition Candidates

Interaction diagram showing how Service Candidates collaborate to fulfill the business process.

```mermaid
sequenceDiagram
    autonumber
    participant Client as Client
    participant TaskService as Ticket Ordering Task Service
    participant TicketService as Ticket Entity Service
    participant OrderService as Order Entity Service
    participant PaymentService as Payment Processing Microservice
    participant NotificationService as Notification Utility Service

    Client->>TaskService: Submit ticket order request
    TaskService->>TicketService: Request ticket reservation via Kafka
    TicketService-->>TaskService: Return booking result: RESERVED or SOLD_OUT

    alt Tickets reserved
        TaskService->>OrderService: Create pending order and generate payment data
        OrderService-->>TaskService: Return order details and QR information
        TaskService->>NotificationService: Trigger order-created notification
        NotificationService-->>Client: Push pending order and QR via WebSocket

        PaymentService->>OrderService: Confirm successful payment via webhook event
        OrderService-->>TaskService: Return completed order status
        TaskService->>NotificationService: Trigger order-completed notification
        NotificationService-->>Client: Push completed order notification via WebSocket
    else Tickets sold out
        TaskService->>NotificationService: Trigger sold-out notification
        NotificationService-->>Client: Push sold-out notification via WebSocket
    end

    opt Payment timeout
        OrderService-->>TaskService: Notify expired pending order
        TaskService->>TicketService: Restore ticket inventory via Kafka
        TicketService-->>TaskService: Confirm inventory restored
        TaskService->>NotificationService: Trigger order-failed notification
        NotificationService-->>Client: Push failed order notification via WebSocket
    end

```

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contract Design

Service Contract specification for each service. Full OpenAPI specs:

- [`docs/api-specs/service-a.yaml`](api-specs/service-a.yaml)
- [`docs/api-specs/service-b.yaml`](api-specs/service-b.yaml)

**Service A: Ticket Service**

| Endpoint    | Method | Media Type       | Response Codes                                  |
| ----------- | ------ | ---------------- | ----------------------------------------------- |
| /ticket/get | GET    | application/json | 200 OK, 401 Unauthorized                        |
| /order      | POST   | application/json | 202 Accepted, 400 Bad Request, 401 Unauthorized |

**Service B:Order Service**

| Endpoint                  | Method | Media Type       | Response Codes                          |
| ------------------------- | ------ | ---------------- | --------------------------------------- |
| /api/orders/user/{userId} | GET    | application/json | 200 OK, 401 Unauthorized, 404 Not Found |

**Service C:Payment Service:**

| Endpoint       | Method | Media Type       | Response Codes          |
| -------------- | ------ | ---------------- | ----------------------- |
| /sepay/webhook | POST   | application/json | 200 OK, 400 Bad Request |

### 3.2 Service Logic Design

Internal processing flow for each service.

**TICKET SERVICE:**

```mermaid
flowchart TD
    A[Receive Request or Event] --> B{Input Source}

    B -->|HTTP GET /ticket/get| C[Local transaction: read ticket data from Ticket DB]
    C --> D[Return ticket list]

    B -->|HTTP POST /order| E{Validate request}
    E -->|Invalid| F[Return 4xx Error]
    E -->|Valid| G[Publish RequestOrderDTO to topic: ticket-booking-topic]
    G --> H[Return 202 Accepted]

    B -->|Subscribe topic: ticket-booking-topic and consume RequestOrderDTO| I[Local transaction: process ticket reservation]
    I --> J{Tickets available?}

    J -->|Yes| K[Local transaction: decrease quantity in Ticket DB and persist Outbox event with status RESERVED]
    J -->|No| L[Local transaction: persist Outbox event with status SOLD_OUT]

    K --> M[(Ticket DB)]
    K --> N[(Outbox Table)]
    L --> N

    N --> O[Scheduler polls Outbox periodically]
    O --> P{Outbox event type}

    P -->|RESERVED| Q[Publish BookingResult to topic: ticket-booking-reply-topic]
    P -->|SOLD_OUT| R[Publish SoldOutNotificationMessage to topic: notification-topic]

    Q --> S[Order Service]
    R --> T[Notification Service]

    B -->|Subscribe topic: order-fail and consume OrderFailedMessage| U[Local transaction: restore inventory]
    U --> V[Increase quantity in Ticket DB]

```

**ORDER SERVICE:**

```mermaid
flowchart TD
    A[Receive Kafka event or HTTP request] --> B{Valid input?}
    B -->|Invalid| C[Ignore event or return 4xx]
    B -->|Valid| D{Request type?}

    D -->|subscribe ticket-booking-reply-topic| E[Create PENDING order]
    E --> F[(Write Order DB)]
    F --> G[Create OrderCreatedMessage]
    G --> H[Publish OrderCreatedMessage lên topic order-notification-topic]

    D -->|Subscribe order-paid-topic| I[Find and update order to COMPLETED]
    I --> J[(Update Order DB)]
    J --> K[Create OrderCreatedMessage]
    K --> L[Publish OrderCreatedMessage to topic order-notification-topic]

    D -->|Order timeout| M[Update order to FAILED]
    M --> N[(Update Order DB)]
    N --> O[Create OrdeFailedMessage]
    O --> P[Publish OrderFailedMessage to ORDER_FAIL_TOPIC]
    P --> Q[Create OrderCreatedMessage]
    Q --> R[Publish OrderCreatedMessage to topic order-notification-topic]

    D -->|GET user orders| S[(Read Order DB)]
    S--> T[Return order list]

```

**PAYMENT SERVICE:**

```mermaid
flowchart TD
    A[Receive Request] --> B{Input Source}

    B -->|HTTP POST /sepay/webhook| C{Validate payment payload}
    C -->|Invalid| D[Return 4xx Error]
    C -->|Valid| E{transferType = in?}

    E -->|No| F[Ignore non-incoming transaction]
    F --> G[Return 200 OK]

    E -->|Yes| H[Local transaction: extract orderId from payment content]
    H --> I{Valid orderId found?}

    I -->|No| J[Log unmatched payment transaction]
    J --> G

    I -->|Yes| K[Local transaction: create OrderPaidEvent object]
    K --> L[Publish OrderPaidEvent to topic: order-paid-topic]
    L --> G

```

**NOTIFICATION SERVICE:**

```mermaid
flowchart TD
    A[Receive Kafka notification event] --> B{Valid event data?}
    B -->|Invalid| C[Ignore or log error]
    B -->|Valid| D{Notification type?}


    D -->|ORDER_NOTIFICATION| G[Build order notification]
    D -->|SOLD_OUT| H[Build sold-out notification]

    G --> J[Push notification via WebSocket]
    H --> J


```
