# FitLife API

The Spring Boot service is the **only** application component that accesses MongoDB. The JavaFX desktop client calls this API over HTTP and never receives database credentials. The service uses the existing collections (`login`, `members`, `memberships`, `Staff`, `Program`, and `Bookings`) and does not drop, reset, or migrate existing data. Booking-capacity coordination is stored as an additive, private field on each program document; it does not alter existing records on startup.

## Requirements and local setup

- Java 21+ (tested with Java 25)
- MongoDB 6+ reachable from the API host
- No separate Maven install required

Set API process environment variables; `.env` files are not loaded automatically:

| Variable | Required | Purpose |
| --- | --- | --- |
| `MONGO_URI` | Yes | MongoDB connection string. Use a least-privilege API-only account and TLS for remote databases. |
| `MONGO_DATABASE` | No | Database name; defaults to `gym_db`. |
| `JWT_SECRET` | Yes | Random HMAC signing secret of at least 32 bytes. Keep it in a secret manager. |
| `JWT_LIFETIME_SECONDS` | No | Token lifetime; defaults to 28,800 seconds. |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | Optional | API-side administrator credentials; unset disables environment-based admin login. |
| `PORT` | No | HTTP port; defaults to 8080. Use HTTPS through a trusted reverse proxy outside local development. |

Example PowerShell environment and startup:

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
$env:MONGO_URI = "mongodb://localhost:27017"
$env:MONGO_DATABASE = "gym_db"
$env:ADMIN_USERNAME = "your-local-admin-name"
$env:ADMIN_PASSWORD = "replace-with-a-strong-local-password"
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Point the desktop process at this API with `FITLIFE_API_URL` (default `http://localhost:8080`). The desktop root project has its own Maven Wrapper; neither project requires system Maven.

The API ensures unique indexes for login usernames and member email addresses on startup. Resolve existing duplicate values before enabling the API against a database containing duplicates.

## Routes

All routes other than the public routes below require a valid signed bearer token. Role restrictions are also enforced server-side.

| Route | Access | Purpose |
| --- | --- | --- |
| `POST /api/auth/register` | Public | Create a member login and profile; role is assigned server-side. |
| `POST /api/auth/login` | Public | Verify credentials and issue an expiring bearer token. |
| `GET /api/health` | Public | Liveness check. |
| `GET /api/programs`, `GET /api/programs/{id}` | Public | Read active programs and schedules. |
| `GET /api/programs/{id}/availability?date=YYYY-MM-DD&timeSlot=...` | Public | Advisory capacity check; booking submission always rechecks capacity atomically. |
| `GET /api/programs/{id}/availability/next` | Public | Remaining capacity for the next upcoming session. |
| `GET/PUT /api/members/me` | Member | Read/update only the authenticated member profile. |
| `GET /api/members/me/memberships` | Member | Read own membership history. |
| `GET/POST/PUT/DELETE /api/admin/members[/{id}]` | Admin | Member administration. Registration remains available through the public auth routes. |
| `POST /api/admin/members/{id}/memberships` | Admin | Add/renew a member's membership. |
| `GET/PUT/DELETE /api/admin/memberships[/{id}]` | Admin | Membership oversight and maintenance. |
| `GET/POST/PUT/DELETE /api/admin/staff[/{id}]` | Admin | Staff CRUD; `GET /api/admin/staff/trainers` supplies trainer choices. |
| `GET/POST/PUT/DELETE /api/admin/programs[/{id}]` | Admin | Program and weekly schedule CRUD. |
| `GET /api/bookings/mine`, `POST /api/bookings` | Member | List own bookings and create a booking. The owner is taken from the token, not request data. |
| `PUT/DELETE /api/bookings/{id}` | Member | Update/cancel only an owned booking. Delete is a cancellation that retains history. |
| `GET/PUT/DELETE /api/admin/bookings[/{id}]` | Admin | Booking and payment oversight. |
| `GET /api/admin/dashboard` | Admin | Aggregate member, staff, program, booking, revenue, and recent-booking metrics. |
| `POST /api/admin/member-password-reset` | Admin | Reset a member login with a strong password. |

## Booking and data rules

- Booking dates and times must be in the future, within program availability dates, and match an offered weekday and time range.
- Sessions are limited to 1–100; price is calculated by the API from the stored program fee, never trusted from desktop input.
- Duplicate member/program/date/time bookings are rejected. Cancelled bookings do not prevent a new booking.
- Capacity is checked and claimed with an atomic update on the program document, so simultaneous requests cannot exceed slot capacity. Pending claims expire after a process interruption; committed claims are released on cancellation, deletion, or rescheduling. The public availability route is advisory only.
- Member update/cancel operations derive ownership from the verified token. A member cannot access another member's record by changing an ID in the request.
- Program schedules are validated for weekday, valid start/end times, positive capacity, and overlapping intervals. Invalid program date ranges and inactive programs cannot accept new bookings.
- Program schedule, date, status, name, and capacity changes are rejected while bookings or capacity claims are active, preventing a concurrent configuration edit from invalidating an in-flight capacity check.
- Admin member/program deletion is rejected when active bookings would be orphaned. Existing legacy booking records without stable program IDs are still considered by name when checking duplicates and capacity.

Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes. New hashes use 600,000 iterations; supported legacy salted hashes are verified and upgraded after successful login. Legacy plaintext-password accounts are rejected and require an administrator reset. The desktop stores the access token only in its current process session.

## Tests

Run the API's full clean test suite with `.\mvnw.cmd clean verify` from this directory. Tests cover role guards, booking ownership, date/schedule/capacity rejection, JWT validation, and legacy password handling. The root project has separate desktop model/schedule tests.
