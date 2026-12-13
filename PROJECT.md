# Meridian Commerce Platform

Meridian Commerce (`com.codev:meridian-commerce`) is a single-service enterprise commerce application covering catalog management, multi-warehouse inventory, customer loyalty tiers, dynamic pricing, order orchestration, payments, shipping, notifications, and administrative revenue reporting.

## Tech Stack

- **Language & Build:** Java 11, Maven 3.8+
- **Framework:** Spring Boot 2.5.14 (Web, Data JPA, Security, Validation, Actuator)
- **Database:** H2 in-memory database (seeded on startup with reference and sample data)
- **Authentication:** Stateless JWT (`jjwt`) with BCrypt password hashing and role-based access control (`CUSTOMER`, `STAFF`, `ADMIN`)
- **API Documentation:** Swagger / OpenAPI (`springfox-boot-starter`)
- **Testing:** JUnit 5, Spring Boot Test, Spring Security Test

## Domain & Capabilities

| Package (`com.codev.commerce.*`) | Responsibility |
| --- | --- |
| `catalog` | Product categories, products, base pricing, and price change history |
| `inventory` | Warehouses, stock levels, replenishment, and multi-warehouse stock reservation, commit, and release |
| `customer` | Customer profiles, addresses, loyalty points ledger, and spend-based tier progression (`BRONZE` → `PLATINUM`) |
| `pricing` | Regional tax calculation, volume pricing rules, tier and campaign discounts, coupon validation, and basket quotes |
| `order` | Order placement, status history, cancellation, and fulfillment lifecycle transitions |
| `payment` | Payment capture/decline processing and refunds |
| `shipping` | Carrier shipping cost calculation, shipment creation, tracking, and delivery confirmation |
| `notification` | Outbound notification records and entity audit trail |
| `reporting` | Administrative revenue and order-status reporting |
| `security` | Account registration, login, JWT issuance/validation, and role-based access control |
| `common` | Shared domain primitives (`Money`, `BaseEntity`, pagination, exception types, API error model) |
| `config` | Application properties, exception handling, request correlation filter, API docs setup, and sample data seeding |

## REST API Surface

| Area | Base Path | Key Operations |
| --- | --- | --- |
| Authentication | `/api/auth` | `POST /register`, `POST /login`, `GET /me` |
| Catalog | `/api` | `GET/POST /products`, `GET /products/page`, `GET /products/{id}`, `PATCH /products/{id}/price`, `GET/POST /categories` |
| Inventory | `/api/inventory` | `GET /products/{productId}`, `POST /replenish` |
| Customers | `/api/customers` | `GET/POST /`, `GET /{id}`, `GET /{id}/tier`, `POST /{id}/tier/preview`, `GET/POST /{id}/addresses` |
| Pricing | `/api/pricing` | `POST /quote`, `GET /coupons/validate` |
| Orders | `/api/orders` | `GET/POST /`, `GET /{id}`, `POST /{id}/cancel` |
| Payments | `/api/payments` | `GET/POST /`, `POST /{id}/refund` |
| Shipping | `/api/shipments` | `GET/POST /`, `POST /{id}/deliver` |
| Admin Reporting | `/api/admin/reports` | `GET /revenue`, `GET /tax-summary` |

## Repository Layout

```text
.
├── pom.xml
├── README.md
├── PROJECT.md
└── src
    ├── main
    │   ├── java/com/codev/commerce/
    │   │   ├── CommerceApplication.java
    │   │   ├── catalog/
    │   │   ├── common/
    │   │   ├── config/
    │   │   ├── customer/
    │   │   ├── inventory/
    │   │   ├── notification/
    │   │   ├── order/
    │   │   ├── payment/
    │   │   ├── pricing/
    │   │   ├── reporting/
    │   │   ├── security/
    │   │   └── shipping/
    │   └── resources/
    │       ├── application.yml
    │       └── data.sql
    └── test
        ├── java/com/codev/commerce/
        └── resources/
            └── application-test.yml
```

## Building, Running, and Testing

### Prerequisites

- JDK 11 (for the current baseline)
- Maven Wrapper (`./mvnw` / `mvnw.cmd`, bundled) or Maven 3.8+

Enable the repository's git hooks before committing:

```bash
git config core.hooksPath .githooks
# or, if using pre-commit:
pre-commit install
```

### Build and Test

```bash
# Run the full unit and integration test suite
./mvnw test

# Clean build and test
./mvnw clean test
```

### Run Locally

```bash
# Start the application on http://localhost:8080
./mvnw spring-boot:run
```

Useful local endpoints when running:

- **Health & Actuator:** `GET http://localhost:8080/actuator/health`
- **API Documentation:** `GET http://localhost:8080/v2/api-docs`
- **H2 Database Console:** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:meridian_commerce`, user `sa`, blank password)

### Configuration & Sample Data

- Runtime configuration lives in `src/main/resources/application.yml` (test overrides in `src/test/resources/application-test.yml`).
- Reference data (tax rates, pricing rules, discount campaigns, coupons) is loaded from `src/main/resources/data.sql`.
- When `app.commerce.seed-sample-data` is `true` (default), startup seeds sample catalog, warehouse, customer, and user accounts (`admin` / `AdminPass123!` and `staff` / `StaffPass123!`).
