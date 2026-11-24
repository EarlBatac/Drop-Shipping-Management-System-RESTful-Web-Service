# Drop Shipping Management System: RESTful Web Service

A Java / Spring Boot REST service for managing orders in a drop shipping store. The shop does not hold stock. When a customer orders a product, the service checks stock and wholesale price with an external **wholesaler REST API** and records the order with a status that reflects the result.

Two roles use the system:

| Role | Access | What they can do |
|------|--------|------------------|
| **Customer** | Public (no authentication) | Browse products, place orders, view their own orders, cancel an order |
| **Operator** | HTTP Basic, `OPERATOR` role | View all orders, update order status, update product retail prices, view total order value per customer |

A single-page HTML/JavaScript client (`Dropship.html`) is included, and every feature is also available directly through the REST API.

> This project was built for a university Web Services module (see [Author and Academic Context](#author-and-academic-context)). It uses in-memory storage and demo-level security, and it is **not** intended for production use. See [Limitations](#limitations-and-future-improvements).

---

## Table of Contents

1. [Key Features](#key-features)
2. [Technology Stack](#technology-stack)
3. [System Architecture](#system-architecture)
4. [Project Structure](#project-structure)
5. [API Documentation](#api-documentation)
6. [Authentication and Security](#authentication-and-security)
7. [External Wholesaler API Integration](#external-wholesaler-api-integration)
8. [Data Management and Exception Handling](#data-management-and-exception-handling)
9. [Installation and Setup](#installation-and-setup)
10. [Usage Guide](#usage-guide)
11. [Testing and Validation](#testing-and-validation)
12. [Limitations and Future Improvements](#limitations-and-future-improvements)
13. [Author and Academic Context](#author-and-academic-context)

---

## Key Features

### Customer functionality
- List all products with their retail price (`GET /api/products`).
- Place an order by supplying a customer ID, product ID and quantity.
- View all orders belonging to a given customer.
- Cancel an order; the order must belong to the customer making the request.

### Operator functionality
- List every order in the system.
- Update the status of any order (`NEW`, `SHIPPED`, `CANCELLED`, `OUT_OF_STOCK`).
- Update the retail price of a product.
- View the total order value per customer (cancelled orders excluded).

### Order management
- Orders get sequential numeric IDs (`"1"`, `"2"`, ...).
- Each order stores a product description snapshot, the retail price at the time of ordering (`retailPriceAtOrder`) and a `createdAt` timestamp.
- Setting an order to `SHIPPED` records a `shippedAt` timestamp.
- Cancelling an order sets its status to `CANCELLED`. The order is not deleted.

### Product and inventory management
- Three seeded products (IDs `1`, `2`, `3`), each linked to a wholesaler product code (`wholesalerId`).
- Wholesale price and stock level are refreshed from the wholesaler each time an order is placed for that product and stored on the product.

### External wholesaler API integration
- `WholesaleClient` calls the wholesaler over HTTPS with Spring's `RestTemplate`.
- The returned stock and price decide whether a new order is accepted (`NEW`) or marked `OUT_OF_STOCK`. See [External Wholesaler API Integration](#external-wholesaler-api-integration).

### Security and authentication
- Spring Security with an in-memory `OPERATOR` user and HTTP Basic authentication.
- `/api/operator/**` requires the `OPERATOR` role. All other routes are public.

### Error handling and data management
- Custom `BadRequestException` (HTTP 400) and `NotFoundException` (HTTP 404).
- Thread-safe in-memory repositories built on `ConcurrentHashMap` and `AtomicInteger`. There is no database, so data is reset on every restart.

---

## Technology Stack

| Area | Technology | Notes |
|------|------------|-------|
| Language | Java 25 | `java.version` in `pom.xml` |
| Framework | Spring Boot 3.5.7 | `spring-boot-starter-parent` |
| Web / REST | `spring-boot-starter-web` | Spring MVC, embedded server, Jackson JSON |
| Security | `spring-boot-starter-security` | In-memory user, HTTP Basic, role-based access, method security enabled |
| Integration | Spring `RestTemplate`, `UriComponentsBuilder` | Used by `WholesaleClient` |
| Data | `ConcurrentHashMap`, `AtomicInteger` | In-memory repositories and ID counters |
| Serialization | Jackson annotations | `@JsonProperty`, `@JsonPropertyOrder` on `Product` |
| Build | Maven, `spring-boot-maven-plugin` | |
| Frontend | HTML5, CSS3, vanilla JavaScript | Single file, `fetch()` API, no framework |
| Declared, but not exercised in the supplied source | `spring-boot-starter-validation`, `spring-boot-starter-test` | No bean validation annotations or test classes appear in the project report's source listing |

---

## System Architecture

The application follows a layered design: controllers handle HTTP, services hold business logic, repositories hold data, and one client class talks to the external wholesaler.

```mermaid
flowchart LR
    subgraph Browser["Browser"]
        UI["Dropship.html<br/>HTML / CSS / JavaScript<br/>fetch API"]
    end

    subgraph App["Spring Boot application (port 8080)"]
        SEC["Spring Security filter chain<br/>SecurityConfig"]

        subgraph Ctl["Controller layer"]
            CC["CustomerController<br/>/api/products, /api/orders"]
            OC["OperatorController<br/>/api/operator/**"]
        end

        subgraph Svc["Service layer"]
            OS["OrderService"]
            OPS["OperatorService"]
        end

        subgraph Repo["Repository layer (in-memory)"]
            PR["ProductRepository"]
            OR["OrderRepository"]
            CR["CustomerRepository"]
        end

        WC["WholesaleClient<br/>RestTemplate"]
    end

    EXT["External wholesaler REST API<br/>GET /wss/product/{id}"]

    UI -->|"HTTP + JSON"| SEC
    SEC -->|"public"| CC
    SEC -->|"HTTP Basic, ROLE_OPERATOR"| OC
    CC --> OS
    OC --> OS
    OC --> OPS
    OS --> PR
    OS --> OR
    OS --> CR
    OPS --> PR
    OPS --> OR
    OS --> WC
    WC -->|"HTTPS GET"| EXT
```

| Layer | Responsibility |
|-------|----------------|
| **Security** (`SecurityConfig`) | Defines the in-memory operator user and the URL authorization rules. |
| **Controllers** | Map HTTP routes to service calls. `CustomerController` serves public routes under `/api`. `OperatorController` serves `/api/operator`. |
| **Services** | `OrderService` handles product listing, order placement (including the wholesaler check), cancellation and status updates. `OperatorService` handles retail price updates and per-customer totals. |
| **Repositories** | In-memory stores for products, orders and customers. |
| **Wholesale client** | Wraps the external wholesaler HTTP call. |
| **Exceptions** | `BadRequestException` and `NotFoundException` map to HTTP 400 and 404 through `@ResponseStatus`. |
| **Frontend** | `Dropship.html` calls the REST API with `fetch()`. |

---

## Project Structure

Package names follow the source listing in the project report. Items marked `*` are not shown in the report and should be checked against the repository.

```text
drop-shipping/
├── pom.xml
└── src/
    └── main/
        ├── java/com/example/drop/shipping/
        │   ├── DropShippingApplication.java      # Spring Boot entry point
        │   ├── Config/
        │   │   └── SecurityConfig.java           # In-memory operator user, URL rules, HTTP Basic
        │   ├── Controller/
        │   │   ├── CustomerController.java       # Public endpoints
        │   │   └── OperatorController.java       # /api/operator/** endpoints
        │   ├── Exceptions/
        │   │   ├── BadRequestException.java      # -> HTTP 400
        │   │   └── NotFoundException.java        # -> HTTP 404
        │   ├── Model/
        │   │   ├── Customer.java
        │   │   ├── Order.java
        │   │   ├── OrderStatus.java              # NEW, SHIPPED, CANCELLED, OUT_OF_STOCK
        │   │   └── Product.java
        │   ├── Repository/
        │   │   ├── CustomerRepository.java
        │   │   ├── OrderRepository.java
        │   │   └── ProductRepository.java
        │   ├── Service/
        │   │   ├── OperatorService.java
        │   │   └── OrderService.java
        │   └── Wholesale/
        │       └── WholesaleClient.java          # RestTemplate client for the wholesaler
        └── resources/
            ├── application.properties
            └── static/
                └── Dropship.html                 # * Single-page UI (location assumed)
```

<!-- TODO: confirm the actual location of Dropship.html in the repository and update the tree and the URL in "Installation and Setup" if it differs. -->

---

## API Documentation

**Base URL:** `http://localhost:8080`
**Format:** JSON request and response bodies (`Content-Type: application/json` for requests with a body).

### Customer endpoints

No authentication is required.

| Method | Endpoint | Description | Request | Success | Errors |
|--------|----------|-------------|---------|---------|--------|
| `GET` | `/api/products` | List all products | None | `200` array of `Product` | None defined |
| `POST` | `/api/orders` | Place an order | JSON body (below) | `200` `Order` | `400` missing `customerId`/`productId` or `quantity <= 0`; `404` unknown customer or product |
| `GET` | `/api/orders/customer/{customerId}` | List a customer's orders | Path: `customerId` | `200` array of `Order` | `404` unknown customer |
| `DELETE` | `/api/orders/{orderId}/customer/{customerId}` | Cancel an order | Path: `orderId`, `customerId` | `200` `{"status":"cancelled"}` | `404` unknown order; `400` order belongs to another customer |

**`POST /api/orders` request body**

```json
{
  "customerId": "CUST01",
  "productId": "2",
  "quantity": 2
}
```

**`Order` response** (illustrative values)

```json
{
  "id": "1",
  "productId": "2",
  "productDescription": "claw hammer 16oz",
  "quantity": 2,
  "customerId": "CUST01",
  "status": "NEW",
  "retailPriceAtOrder": 14.95,
  "createdAt": "2026-01-01T12:00:00Z",
  "shippedAt": null
}
```

> A successful `POST /api/orders` returns **HTTP 200 even when the order was recorded as `OUT_OF_STOCK`**. Always check the `status` field. See [External Wholesaler API Integration](#external-wholesaler-api-integration).

**`Product` response** (before any order has triggered a wholesaler lookup)

```json
{
  "id": "1",
  "description": "two-speed power drill 400W",
  "price": 199.99,
  "wholesalerId": "QR4P6EEX",
  "wholesalePriceGbp": null,
  "inStock": null
}
```

`price` is the retail price in GBP. `wholesalePriceGbp` and `inStock` are filled in after an order has been placed for that product (see the limitations section for a note on this exposure).

### Operator endpoints

All operator endpoints require HTTP Basic authentication with a user that has the `OPERATOR` role. Missing or invalid credentials are rejected by Spring Security (`401 Unauthorized`).

| Method | Endpoint | Description | Request | Success | Errors |
|--------|----------|-------------|---------|---------|--------|
| `GET` | `/api/operator/orders` | List all orders | None | `200` array of `Order` | `401` |
| `PUT` | `/api/operator/orders/{orderId}/status` | Update an order's status | Body: `{"status": "SHIPPED"}` | `200` updated `Order` | `401`; `404` unknown order |
| `PUT` | `/api/operator/products/{productId}/price` | Update a product's retail price | Body: `{"price": 24.99}` | `200` updated `Product` | `401`; `404` unknown product |
| `GET` | `/api/operator/customers/value` | Total order value per customer | None | `200` map of customer ID to total | `401` |

The controller also registers shorter aliases for the two `PUT` routes, which the bundled UI uses:
`PUT /api/operator/orders/{orderId}` and `PUT /api/operator/products/{productId}`.

**Update order status**

```json
{ "status": "SHIPPED" }
```

Valid values are `NEW`, `SHIPPED`, `CANCELLED` and `OUT_OF_STOCK`. Setting `SHIPPED` also sets `shippedAt`.

**Update retail price**

```json
{ "price": 24.99 }
```

**Customer values response** (illustrative)

```json
{
  "CUST01": 29.9,
  "CUST02": 199.99
}
```

Totals are calculated as the product's *current* retail price multiplied by quantity, summed per customer. Orders with status `CANCELLED` are excluded.

### Error responses

`BadRequestException` and `NotFoundException` are annotated with `@ResponseStatus`, so Spring Boot returns its standard error body with the matching status code:

```json
{
  "timestamp": "2026-01-01T12:00:00.000+00:00",
  "status": 404,
  "error": "Not Found",
  "path": "/api/orders/customer/UNKNOWN"
}
```

The exact fields depend on Spring Boot's default error handling. Two cases in `OperatorController` throw `IllegalArgumentException` (a missing `status` or `price` field, or an unrecognised status value). The supplied source has no handler that maps this exception, so these requests would fall through to Spring Boot's default error handling, typically `500`.

---

## Authentication and Security

Security is configured in `SecurityConfig` using Spring Security:

```java
http
    .csrf().disable()
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/operator/**").hasRole("OPERATOR")
        .anyRequest().permitAll()
    )
    .httpBasic(Customizer.withDefaults());
```

| Aspect | Implementation |
|--------|----------------|
| User store | `InMemoryUserDetailsManager` with a single user holding the `OPERATOR` role |
| Credentials | Read from `spring.security.user.name` and `spring.security.user.password` in `application.properties` (both are required, or the application will not start) |
| Authentication | HTTP Basic (`Authorization: Basic ...` header on each request) |
| Authorization (RBAC) | `/api/operator/**` requires `ROLE_OPERATOR`; everything else is `permitAll()` |
| CSRF | Disabled |
| Method security | `@EnableMethodSecurity` is on, but the supplied controllers do not use method-level annotations |

### Backend security vs. the frontend login prompt

Only the **backend rules above provide security**. `Dropship.html` shows a `prompt()` dialog when the Operator tab is opened, but this check runs in the browser against values written into the page's JavaScript. It controls which tab is visible and does not protect the API. The server enforces access by validating the `Authorization` header on every `/api/operator/**` request, so any HTTP client without valid credentials receives `401` regardless of the UI.

Because the page's script also builds the `Authorization` header from credentials stored in the client-side code, anyone who can load the page can read them. The UI is a demonstration convenience, not an access control mechanism.

### Security caveats
- `User.withDefaultPasswordEncoder()` is used. It is deprecated and intended only for demos and tests.
- Customer endpoints are unauthenticated. Callers identify themselves by passing a `customerId`, and nothing verifies that they own that ID.
- HTTP Basic sends credentials with every request, so HTTPS is needed outside local development. The project does not configure TLS.

---

## External Wholesaler API Integration

`WholesaleClient` (a Spring `@Component`) uses `RestTemplate` to query the wholesaler:

```text
GET https://pmaier.eu.pythonanywhere.com/wss/product/{productId}
```

The client returns the JSON response as a `Map`, or `null` if anything goes wrong (network error, non-2xx response, or any other exception). `OrderService.placeOrder` reads two fields from the response:

| Wholesaler field | Used for |
|------------------|----------|
| `in_stock` | Stock availability. Stored in `Product.inStock`. |
| `price` | Wholesale price. Stored in `Product.wholesalePriceGbp`. |

### Order placement logic

```mermaid
flowchart TD
    A["POST /api/orders"] --> B{"customerId and productId present?"}
    B -- no --> X1["400 Bad Request"]
    B -- yes --> C{"quantity > 0?"}
    C -- no --> X1
    C -- yes --> D{"customer and product exist?"}
    D -- no --> X2["404 Not Found"]
    D -- yes --> E["WholesaleClient.getProduct"]
    E --> F{"response received?"}
    F -- no --> O["Save order: OUT_OF_STOCK"]
    F -- yes --> G["Update product stock and wholesale price"]
    G --> H{"in_stock and price numeric?"}
    H -- no --> O
    H -- yes --> I{"in_stock >= quantity?"}
    I -- no --> O
    I -- yes --> J{"wholesale price <= retail price?"}
    J -- no --> O
    J -- yes --> N["Save order: NEW"]
```

In summary, an order is accepted as `NEW` only if the wholesaler responds, reports enough stock, and its price does not exceed the current retail price. Every other wholesaler outcome is saved as `OUT_OF_STOCK`. The HTTP status of the response is still `200`, and the outcome is in the order's `status` field.

### Notes on the integration
- The wholesaler is queried **only during order placement**. `GET /api/products` returns stored data and does not call the wholesaler.
- The client sends the **local product ID** (e.g. `1`) in the URL path. The `wholesalerId` field on `Product` (e.g. `QR4P6EEX`) is stored but is not used by `WholesaleClient` in the supplied source. See [Report vs. implementation notes](#report-vs-implementation-notes).
- The service only **checks** stock and price. It does not submit purchase orders to the wholesaler or decrement stock afterwards.
- The wholesaler base URL is hard-coded in `WholesaleClient` and is not configurable through `application.properties`.

---

## Data Management and Exception Handling

### In-memory repositories

There is **no database**. All data lives in the JVM and is lost when the application stops. Initial data is seeded in repository constructors.

| Repository | Storage | Notes |
|------------|---------|-------|
| `CustomerRepository` | `ConcurrentHashMap<String, Customer>` | Seeded with `CUST01`, `CUST02`, `CUST03`. Read-only (`findAll`, `findById`). |
| `ProductRepository` | `ConcurrentHashMap<String, Product>` + `AtomicInteger` | Seeded with products `1`, `2`, `3`. The counter assigns IDs to products saved without one. No endpoint creates products. |
| `OrderRepository` | `ConcurrentHashMap<String, Order>` + `AtomicInteger` | Counter starts at `1`. `save` is `synchronized` and assigns sequential numeric string IDs. |

Seeded products:

| ID | Description | Retail price (GBP) | `wholesalerId` |
|----|-------------|--------------------|----------------|
| `1` | two-speed power drill 400W | 199.99 | `QR4P6EEX` |
| `2` | claw hammer 16oz | 14.95 | `HAMMER001` |
| `3` | hand saw 20in | 24.50 | `SAW002` |

### Order ID generation
`Order`'s constructor creates a UUID, but `OrderRepository.save` replaces any non-numeric ID with the next value from the `AtomicInteger`. Orders therefore get IDs `"1"`, `"2"`, `"3"`, and so on.

### Order status management

| Status | Set by |
|--------|--------|
| `NEW` | Order placement when stock and price checks pass |
| `OUT_OF_STOCK` | Order placement when the wholesaler check fails, or manually by an operator |
| `SHIPPED` | Operator (also records `shippedAt`) |
| `CANCELLED` | Customer cancellation, or manually by an operator |

Status updates are not constrained by a state machine. An operator can set any status on any order, and a customer can cancel an order in any status (a check that would block cancelling shipped orders is commented out in `OrderService`).

### Custom exceptions

| Exception | HTTP status | Thrown when |
|-----------|-------------|-------------|
| `BadRequestException` | 400 | Missing `customerId`/`productId`; `quantity <= 0`; cancelling an order that belongs to a different customer |
| `NotFoundException` | 404 | Unknown customer, product or order; unknown product in a price update |

### Validation
Validation is hand-written in the controller and service (null checks, positive quantity, ownership check). The `spring-boot-starter-validation` dependency is declared, but the supplied source contains no bean validation annotations. Negative or zero retail prices are not rejected.

### Concurrency
`ConcurrentHashMap` and `AtomicInteger` make individual map and counter operations thread-safe. Multi-step operations in the services (for example read product, update fields, save) are not wrapped in a transaction or lock.

---

## Installation and Setup

### Prerequisites
- **JDK 25** (the version configured in `pom.xml`)
- **Apache Maven 3.9+** (or the Maven integration in your IDE)
- **Git**
- **Internet access**, so the wholesaler API can be reached when placing orders
- Optional: Eclipse (with Spring Tools), IntelliJ IDEA, or another Java IDE

### 1. Clone the repository

```bash
git clone https://github.com/<your-username>/<repository-name>.git
cd <repository-name>
```

### 2. Configure `application.properties`

Set the operator credentials in `src/main/resources/application.properties`. Use your own values; do not commit real passwords.

```properties
spring.application.name=drop-shipping
spring.jackson.serialization.indent_output=true
server.port=8080

# Operator credentials (replace the placeholders)
spring.security.user.name=<operator-username>
spring.security.user.password=<operator-password>
```

Both credential properties are required. `SecurityConfig` reads them with `@Value` and the application will not start without them.

> **Note:** `Dropship.html` builds its `Authorization` header from credentials written in its own JavaScript. For the Operator tab to work, those values must match the ones you set above. Open the `<script>` section of the file and update them to match your properties.

Optionally, you can supply the credentials as environment variables instead of editing the file:
`SPRING_SECURITY_USER_NAME` and `SPRING_SECURITY_USER_PASSWORD`.

### 3. Install dependencies and build

```bash
mvn clean install
```

Maven downloads the declared dependencies automatically. If the repository contains a Maven wrapper, `./mvnw clean install` works too.

### 4. Run the application

**From the command line**

```bash
mvn spring-boot:run
```

**From an IDE (Eclipse or similar)**
1. Import the project as an *Existing Maven Project* (`File > Import > Maven > Existing Maven Projects`).
2. Make sure the project JDK is set to 25.
3. Right-click `DropShippingApplication.java` and choose *Run As > Java Application* (or *Spring Boot App* if Spring Tools is installed).

The server starts on port **8080**.

### 5. Open the frontend

```text
http://localhost:8080/Dropship.html
```

This assumes `Dropship.html` is served as a static resource. The page calls the API on the same origin (`window.location.origin`), so it must be served by this application.

---

## Usage Guide

Examples use `curl`. Substitute your own operator credentials. On Windows PowerShell, use `curl.exe` (plain `curl` is an alias for `Invoke-WebRequest`) or a tool such as Postman. The seeded customer IDs are `CUST01`, `CUST02` and `CUST03`.

### Customer workflows

**1. Browse products**

```bash
curl http://localhost:8080/api/products
```

**2. Place an order**

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"CUST01","productId":"2","quantity":2}'
```

Check `status` in the response: `NEW` means the wholesaler check passed; `OUT_OF_STOCK` means it did not (see [the order placement logic](#order-placement-logic)).

**3. View and cancel orders**

```bash
# View all orders for a customer
curl http://localhost:8080/api/orders/customer/CUST01

# Cancel order 1 (must belong to CUST01)
curl -X DELETE http://localhost:8080/api/orders/1/customer/CUST01
```

### Operator workflows

**4. Authenticate**

Operator requests use HTTP Basic authentication. With `curl`, pass `-u`:

```bash
curl -u "<operator-username>:<operator-password>" http://localhost:8080/api/operator/orders
```

Without credentials the same request returns `401 Unauthorized`.

**5. View all orders**

```bash
curl -u "<operator-username>:<operator-password>" http://localhost:8080/api/operator/orders
```

**6. Update an order's status**

```bash
curl -X PUT http://localhost:8080/api/operator/orders/1/status \
  -u "<operator-username>:<operator-password>" \
  -H "Content-Type: application/json" \
  -d '{"status":"SHIPPED"}'
```

**7. Update a product's retail price**

```bash
curl -X PUT http://localhost:8080/api/operator/products/3/price \
  -u "<operator-username>:<operator-password>" \
  -H "Content-Type: application/json" \
  -d '{"price":26.99}'
```

**8. View total value per customer**

```bash
curl -u "<operator-username>:<operator-password>" \
  http://localhost:8080/api/operator/customers/value
```

### Using the web interface

`Dropship.html` has two tabs.

| Tab | Cards |
|-----|-------|
| **Customer** | Available Products, Place Order, My Orders, Cancel Order |
| **Operator** | All Orders, Update Order Status (`SHIPPED` or `OUT_OF_STOCK` in the dropdown), Update Retail Price, Customer Value |

Opening the Operator tab triggers the client-side login prompt described in [Authentication and Security](#authentication-and-security).

---

## Testing and Validation

The project report documents **manual testing only**: the API is exercised with `curl`, Postman and the HTML interface. The report's source listing includes no JUnit or other automated test classes. `spring-boot-starter-test` is declared in `pom.xml` with test scope, so a test suite can be added without changing dependencies. No test coverage figures are claimed.

<!-- TODO: confirm whether src/test contains any tests (e.g. the default Spring Initializr context-load test). If so, describe them here. -->

Any tests present in the repository run with:

```bash
mvn test
```

### Manual verification checklist

These behaviours follow from the implemented code and can be checked by hand:

| Scenario | Expected result |
|----------|-----------------|
| `GET /api/operator/orders` with no credentials | `401 Unauthorized` |
| `GET /api/products` with no credentials | `200` with the product list |
| `POST /api/orders` with `quantity` of `0` | `400 Bad Request` |
| `POST /api/orders` with unknown `customerId` | `404 Not Found` |
| `DELETE /api/orders/{id}/customer/{otherCustomer}` | `400 Bad Request` (order belongs to a different customer) |
| Operator sets an order to `SHIPPED` | Order returned with `status: "SHIPPED"` and a `shippedAt` value |
| Operator updates a product price, then fetches `/api/products` | New `price` is returned |

---

## Limitations and Future Improvements

### Current limitations (implemented behaviour)

- **No persistence.** All data is held in memory and lost on restart.
- **Basic credential management.** A single operator account is configured through properties, and the password encoder is the demo-only `withDefaultPasswordEncoder()`.
- **Client-side operator credentials.** `Dropship.html` embeds operator credentials in JavaScript and performs its login check in the browser. This is not a security control (see [Authentication and Security](#authentication-and-security)).
- **No customer authentication.** Customer routes are public and trust the `customerId` supplied by the caller.
- **Wholesale data exposure.** `Product` serializes `wholesalePriceGbp` and `inStock`, so the public `/api/products` response includes them once populated.
- **One-way wholesaler integration.** Stock and price are checked at order time, but orders are not forwarded to the wholesaler and stock is not reserved or decremented. The wholesaler URL is hard-coded.
- **Coarse failure handling.** Any wholesaler failure (timeout, network error, HTTP error) results in `OUT_OF_STOCK`, with no distinction or retry. A wholesale price above retail is also recorded as `OUT_OF_STOCK`.
- **No status workflow rules.** Any status transition is allowed, including cancelling shipped orders.
- **Customer value calculation.** It uses the current retail price rather than `retailPriceAtOrder`, and includes `OUT_OF_STOCK` orders.
- **Input handling gaps.** Missing operator request fields and invalid status values throw `IllegalArgumentException` with no dedicated handler. Negative prices are accepted.
- **Frontend rough edges.** The "My Orders" field defaults to `cust-1`, which is not a seeded customer ID (use `CUST01`). The UI does not display stock or wholesale data, and the status dropdown offers only `SHIPPED` and `OUT_OF_STOCK`.
- **No automated tests** are documented.

### Proposed improvements (not implemented)

- Replace in-memory repositories with a database (for example Spring Data JPA) and add transactions around order placement.
- Move operator users into a persistent store with a proper password encoder (for example `BCryptPasswordEncoder`), and add authentication for customers.
- Remove credentials from client-side code and use a real login flow, such as a token-based scheme.
- Add a `@RestControllerAdvice` for consistent JSON error responses, and apply bean validation (the starter is already declared).
- Use `wholesalerId` in the wholesaler lookup, make the wholesaler URL configurable, and set client timeouts.
- Add stock synchronization and wholesaler order submission.
- Enforce valid order status transitions.
- Add unit tests (services, repositories) and MockMvc tests for the security rules and endpoints.

<a id="report-vs-implementation-notes"></a>
<details>
<summary><strong>Report vs. implementation notes</strong></summary>

Where the university report's prose and the source code disagree, the source code is treated as authoritative in this README. The differences found are:

| Topic | Report text | Source code |
|-------|-------------|-------------|
| Product list endpoint | `/api/product` | `GET /api/products` |
| Price update endpoint | `/api/operator/products/products/{id}` | `PUT /api/operator/products/{productId}/price` (alias `/products/{productId}`) |
| Cancel order endpoint | `DELETE /api/orders/customer/{customerId}` | `DELETE /api/orders/{orderId}/customer/{customerId}` |
| Order status endpoint | `/api/operator/orders/orderId` | `PUT /api/operator/orders/{orderId}/status` (alias `/orders/{orderId}`) |
| Cancelling | Described as deleting/cancelling an order | Sets status to `CANCELLED`; the order is retained |
| Wholesaler orders | Orders "are to be made as per the wholesaler" | Only a stock/price `GET` is performed; no order is sent to the wholesaler |
| Wholesaler product code | `wholesalerId` stored "to link" to the external service | `WholesaleClient` is called with the local product ID, not `wholesalerId` |
| Stateless API | Described as stateless | `SecurityConfig` does not set a stateless session policy; Spring Security's default session behaviour applies |
| Order ID | Numeric IDs | `Order` generates a UUID, which `OrderRepository.save` replaces with a numeric ID |

</details>

---

## Author and Academic Context

- **Author:** `[Your Name]`
- **Module:** CSCU9YW, Web Services
- **Institution:** University of Stirling <!-- inferred from the module code; confirm -->
- **Context:** Coursework project demonstrating REST API design, layered Spring Boot architecture, role-based access control with Spring Security, and integration with an external REST service.

The accompanying report covers the project brief, resource design, REST design principles, UI, and the full source listing.
