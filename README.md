# Food Delivery Backend

A RESTful food-delivery backend built with **Java 21** and **Spring Boot 3**. It supports the
core workflows of a food-ordering platform: customers, restaurant owners, and administrators,
restaurant and menu management, a single-restaurant cart, and the full order lifecycle — all
secured with JWT-based authentication and role-based access control.

Built as a portfolio/learning project to practice a production-style Spring Boot REST API end to end.

## Tech stack

- Java 21, Spring Boot 3.4
- Spring Web, Spring Data JPA / Hibernate
- Spring Security + JSON Web Tokens (JJWT)
- Bean Validation
- MySQL (runtime), H2 in-memory (tests)
- JUnit 5, Spring Boot Test, MockMvc

## Roles

| Role               | Can do                                                                 |
|--------------------|------------------------------------------------------------------------|
| `CUSTOMER`         | Browse restaurants/menus, manage a cart, place and track their orders  |
| `RESTAURANT_OWNER` | All of the above, plus create/manage **their own** restaurant, its menu, and its orders |
| `ADMIN`            | Everything (seeded via env vars, not self-registered)                  |

Customers and restaurant owners self-register; `ADMIN` cannot be self-registered.
Ownership is enforced per restaurant: an owner can only manage the restaurants they created.

## Data model

```
User (CUSTOMER / RESTAURANT_OWNER / ADMIN)
  │  owns
  └──< Restaurant ──< MenuItem
                 │
Cart (1 per user, 1 restaurant at a time) ──< CartItem >── MenuItem
  │
Order ──< OrderItem >── MenuItem        Order ── Restaurant, customer, deliveryAddress, status
```

- `User` — name, unique email, hashed password (BCrypt), role.
- `Restaurant` — name, cuisine, address, phone, open flag, owner.
- `MenuItem` — name, description, price, availability, restaurant.
- `Cart` / `CartItem` — a customer's cart (items from one restaurant at a time).
- `Order` / `OrderItem` — a placed order with its lines, delivery address, total, and status.
- `OrderStatus` — `PLACED`, `ACCEPTED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`.

## Running locally

### Prerequisites
- JDK 21, Maven 3.9+, MySQL 8 (or adjust the datasource).

### Configuration
Settings live in `src/main/resources/application.properties` and read from environment variables,
so **no credentials are committed**:

| Variable            | Purpose                           | Default (dev)                          |
|---------------------|-----------------------------------|----------------------------------------|
| `DB_URL`            | JDBC URL                          | `jdbc:mysql://localhost:3306/food_delivery?createDatabaseIfNotExist=true` |
| `DB_USERNAME`       | DB user                           | `root`                                 |
| `DB_PASSWORD`       | DB password                       | `root`                                 |
| `JWT_SECRET`        | Base64 256-bit signing secret     | a placeholder — **set your own**       |
| `JWT_EXPIRATION_MS` | Token lifetime                    | `86400000` (24h)                       |
| `ADMIN_EMAIL`/`ADMIN_PASSWORD` | Optional admin seed on startup | unset                       |

### Start / test
```bash
mvn spring-boot:run     # starts on http://localhost:8080
mvn test                # runs the suite against in-memory H2 (no MySQL needed)
```

## API overview

Base URL: `/api`

### Auth
| Method | Path             | Auth | Description                                   |
|--------|------------------|------|-----------------------------------------------|
| POST   | `/auth/register` | none | Register (`role`: `CUSTOMER` default, or `RESTAURANT_OWNER`) |
| POST   | `/auth/login`    | none | Log in, returns a JWT                         |

### Restaurants & menus
| Method | Path                         | Auth            | Description                     |
|--------|------------------------------|-----------------|---------------------------------|
| GET    | `/restaurants`               | none            | List restaurants (`?search=`, paged) |
| GET    | `/restaurants/{id}`          | none            | Get a restaurant                |
| GET    | `/restaurants/{id}/menu`     | none            | List a restaurant's menu        |
| POST   | `/restaurants`               | owner/admin     | Create a restaurant (you become owner) |
| PUT    | `/restaurants/{id}`          | owner/admin     | Update your restaurant          |
| PUT    | `/restaurants/{id}/open?open=`| owner/admin    | Open/close your restaurant      |
| POST   | `/restaurants/{id}/menu`     | owner/admin     | Add a menu item                 |
| PUT    | `/menu-items/{itemId}`       | owner/admin     | Update a menu item              |
| DELETE | `/menu-items/{itemId}`       | owner/admin     | Delete a menu item              |
| GET    | `/restaurants/{id}/orders`   | owner/admin     | Orders placed to your restaurant|

### Cart (authenticated customer)
| Method | Path                       | Description                           |
|--------|----------------------------|---------------------------------------|
| GET    | `/cart`                    | View your cart                        |
| POST   | `/cart/items`              | Add `{menuItemId, quantity}` (one restaurant at a time) |
| DELETE | `/cart/items/{menuItemId}` | Remove an item                        |
| DELETE | `/cart`                    | Empty the cart                        |

### Orders
| Method | Path                  | Auth        | Description                          |
|--------|-----------------------|-------------|--------------------------------------|
| POST   | `/orders`             | customer    | Place an order `{deliveryAddress}` from the cart |
| GET    | `/orders`             | customer    | Your order history                   |
| GET    | `/orders/{id}`        | customer    | One of your orders                   |
| PUT    | `/orders/{id}/status` | owner/admin | Advance an order's status            |

### Profile
| Method | Path        | Auth | Description                |
|--------|-------------|------|----------------------------|
| GET    | `/users/me` | any  | The current user's profile |

## Example

```bash
# Register as a restaurant owner
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Anita","email":"anita@example.com","password":"secret123","role":"RESTAURANT_OWNER"}'
```

A ready-to-import Postman collection is in
[`docs/food-delivery-backend.postman_collection.json`](docs/food-delivery-backend.postman_collection.json);
it stores the JWT from login/register automatically.

## Project structure

```
src/main/java/com/sahil/fooddelivery
├── config        # Security configuration, startup admin seeding
├── controller    # REST controllers
├── dto           # Request/response records
├── entity        # JPA entities
├── exception     # Custom exceptions + global handler
├── repository    # Spring Data JPA repositories
├── security      # JWT service, auth filter, user details
└── service       # Business logic + ownership checks
```

