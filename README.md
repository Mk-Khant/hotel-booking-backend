# Hotel Booking – Backend

REST API for a hotel booking system: guests browse room types, search availability by date and number of guests, and book with an uploaded E-Receipt. Staff approve or reject bookings. Built with Spring Boot, PostgreSQL and JWT security.

**Frontend repository:** https://github.com/Mk-Khant/hotel-booking-frontend (React + TypeScript)

## Features

- **JWT authentication** with three roles: `ADMIN`, `RECEPTIONIST`, `GUEST` (stateless, 1 hour tokens)
- **Room types with quantity**: each room type has a number of rooms and a maximum number of guests
- **Availability search** by dates, room name and guests (`GET /api/rooms/available`)
- **Double booking protection**: overlapping bookings are counted per room type, with a pessimistic lock on the room row
- **Booking workflow**: `PENDING` → `APPROVED` / `REJECTED` (decided bookings are final, rejected bookings free the room)
- **E-Receipt required** when booking (image upload, validated)
- **Admin tools**: manage receptionist accounts (create, disable, enable)
- **Safe deletes**: a room type with active bookings cannot be deleted, and the room count cannot be lowered below existing overlapping bookings
- **Consistent errors**: every error returns `{ "message", "code", "timestamp" }`
- **Database migrations** with Flyway (V1–V8)

## Tech stack

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · PostgreSQL 17 · Flyway · jjwt · Maven · Docker Compose · JUnit 5 · Mockito · Testcontainers

## Architecture

```
Controller  →  Service  →  Repository (dao)  →  PostgreSQL
   │              │
  DTOs        business rules (availability, status, guards)
```

Security is configured in `SecurityConfig` (first matching rule wins) and a `JwtAuthenticationFilter` reads the `Authorization: Bearer <token>` header.

## Run locally with Docker

Requirements: Docker Desktop.

1. Copy the example environment file and edit it:

   ```bash
   cp .env.example .env
   ```

   Set a strong `DB_PASSWORD`, and generate a JWT secret:

   ```bash
   openssl rand -base64 32
   ```

   Put the result in `JWT_SECRET`. **Never commit `.env`.**

2. Start the database and the API:

   ```bash
   docker compose up -d --build
   ```

3. The API is available at `http://localhost:8080`.

Flyway creates the schema on the first start. In development, three demo accounts are created automatically (**development only, removed for production**):

| Username | Password | Role |
|---|---|---|
| `admin` | `admin@123` | ADMIN |
| `reception` | `reception@123` | RECEPTIONIST |
| `mary` | `12345` | GUEST |

New users who register always get the `GUEST` role. Password rule for new accounts: at least 8 characters with upper case, lower case, a digit and a special character.

## API overview

| Method | Endpoint | Who |
|---|---|---|
| POST | `/api/auth/register` | public |
| POST | `/api/auth/login` | public |
| GET | `/api/rooms`, `/api/rooms/{id}`, `/api/rooms/search` | public |
| GET | `/api/rooms/available?checkIn=&checkOut=&roomName=&guests=` | public |
| POST / PUT / DELETE | `/api/rooms`, `/api/rooms/{id}` | ADMIN |
| POST | `/api/bookings` (multipart, E-Receipt required) | any logged-in user |
| GET | `/api/bookings` (guests see their own, staff see all) | any logged-in user |
| PUT | `/api/bookings/{id}/status?status=APPROVED\|REJECTED` | ADMIN, RECEPTIONIST |
| DELETE | `/api/bookings/{id}` | ADMIN |
| GET / POST | `/api/admin/staff` | ADMIN |
| PUT | `/api/admin/staff/{id}/enabled?value=true\|false` | ADMIN |

## Tests

```bash
./mvnw test
```

- **Unit tests** (JUnit 5 + Mockito): JWT service, booking rules, room availability and guards, staff service
- **Integration tests** (Testcontainers): a real PostgreSQL 17 container, real Flyway migrations and the full HTTP flow (register, login, create room, book, approve, role rules)

The integration tests need Docker running. They use their own temporary database and never touch your local data.

## Roadmap

- [x] JWT security and roles
- [x] Booking workflow and availability search
- [x] Unit and integration tests
- [ ] Swagger / OpenAPI documentation
- [ ] Online deployment

## Author

Min Khant Kyaw – [GitHub](https://github.com/Mk-Khant)
