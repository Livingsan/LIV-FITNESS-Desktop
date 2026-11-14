# FitLife: Full-Stack Enterprise Gym Management Platform

A multi-tiered, enterprise-grade gym and fitness management ecosystem built with a modern **JavaFX Desktop Client** and an isolated **Spring Boot REST API** backed by **MongoDB**. The platform provides secure role-based access control (Admin & Member), real-time atomic class booking and capacity coordination, automated membership lifecycle management, trainer and staff administration, and comprehensive operational dashboards.

## Preview

![FitLife Admin Dashboard](screenshots/admin%20dashboard.png)

> **Note:** This project is engineered with an isolated, multi-tiered architecture where all direct database access and business logic are confined exclusively to the secure Spring Boot REST API. The desktop client never receives or stores database credentials, operating purely over typed HTTP services with stateless JWT Bearer token authentication.

---

## Features

### 🏋️ Member Experience & Self-Service

- **Self-Service Registration & Onboarding:** Intuitive member registration with automated profile initialization, client-side input validation, and password strength requirements.
- **Interactive Class & Program Browser:** Real-time visibility into available gym programs, weekly workout sessions, certified trainer allocations, and difficulty levels.
- **Atomic Booking Engine:** Claim workout slots with atomic capacity verification and race-condition prevention, ensuring no class ever exceeds its physical facility limit.
- **Personal Booking Management:** View upcoming active bookings, track session dates and times, and cancel or reschedule bookings with instant slot release.
- **Membership Status & Profile:** Real-time visibility into active membership tiers, expiration dates, renewal tracking, and personal contact profile management.

### ⚙️ Admin & Operations Management

- **Centralized Operational Dashboard:** Real-time business intelligence aggregating total active members, staff headcount, active programs, total reservations, and revenue metrics.
- **Member Directory & Profile Oversight:** Comprehensive member administration with full CRUD capabilities, membership renewal processing, and emergency password resets.
- **Class, Program & Schedule Management:** Configure training programs with multi-day recurring schedules, capacity limits, duration intervals, and assigned fitness trainers.
- **Staff & Trainer Administration:** Maintain staff rosters, role designations, trainer specializations, and contact details with full auditability.
- **Reservation & Payment Coordination:** Full oversight of facility-wide bookings, payment verification, session status, and cancellation histories.

### 🔒 Enterprise Security & Architecture

- **Strict Tier Decoupling:** Zero database drivers, DAOs, or MongoDB connection strings exist within the desktop client; all operations route through the REST API.
- **Stateless JWT Bearer Authentication:** Secure HMAC-SHA256 token verification with configurable token lifetimes, request interception, and role-based route guards (`ADMIN`, `MEMBER`).
- **Cryptographic Password Hardening:** Salted PBKDF2-HMAC-SHA256 password hashing with 600,000 iterations, automatic legacy hash verification and upgrades, and strict rejection of plaintext credentials.
- **Atomic Capacity Claims:** MongoDB document-level atomic counters protect class reservations against concurrent double-booking race conditions.
- **Vulnerability Hardened Stack:** Built on patched Apache Tomcat `10.1.61` and Jackson BOM `2.18.12`, fully shielded against known web container and JSON deserialization CVEs.

---

## Screenshots

### Main Landing & Welcome Portal
![FitLife Home Portal](screenshots/Home.png)

### Admin Operations Dashboard
![FitLife Admin Dashboard](screenshots/admin%20dashboard.png)

### Programs & Class Schedule Catalog
![Program Scheduling](screenshots/program-details.png)


---

## Tech Stack

| Layer | Technology |
|---|---|
| **Desktop Client** | Java 21, JavaFX 21.0.6, SceneBuilder FXML, CSS3 |
| **API Backend Framework** | Spring Boot 3.5.16, Spring Security 6.5.11, Spring Data MongoDB |
| **Embedded Web Container** | Apache Tomcat 10.1.61 (Hardened) |
| **Serialization & Security** | Jackson 2.18.12 (Hardened), Java JWT (HMAC-SHA256), PBKDF2 Hashing |
| **Database** | MongoDB 6.0+ (NoSQL Document Store) |
| **Build & Dependency Management** | Apache Maven 3.9.9 via pinned Maven Wrappers (`mvnw`) |
| **Testing & Quality Assurance** | JUnit 5 (Jupiter), Mockito 5.24.0, Byte Buddy 1.18.14 |

---

## Getting Started

### Prerequisites

- [Java Development Kit (JDK) 21+](https://www.oracle.com/java/technologies/downloads/) (Tested with JDK 21 and JDK 25)
- [MongoDB Community Server 6.0+](https://www.mongodb.com/try/download/community) (Or MongoDB Atlas Cloud instance)
- *Note:* No system Maven installation is required. Both subprojects include self-contained Maven Wrappers (`mvnw`).

---

### Installation & Environment Setup

1. **Clone the Repository:**

   ```bash
   git clone <your-repo-url> "GymManagementApp"
   cd "GymManagementApp"
   ```

2. **Configure API Environment:**
   - Copy `api/.env.example` to create your local `api/.env` file (or set environment variables in your shell):

     ```powershell
     cd api
     Copy-Item .env.example .env
     ```

   - Configure runtime parameters in `api/.env` (or environment):

     ```env
     # Required MongoDB connection string
     MONGO_URI=mongodb://localhost:27017

     # Target database name
     MONGO_DATABASE=gym_db

     # Secure HMAC-SHA256 signing secret (at least 32 bytes)
     JWT_SECRET=your_secure_random_base64_secret_key_here

     # Token lifetime in seconds (default: 8 hours = 28800)
     JWT_LIFETIME_SECONDS=28800

     # Initial Bootstrap Administrator Account
     ADMIN_USERNAME=admin
     ADMIN_PASSWORD=YourSecureAdminPassword123!

     # API Server Port
     PORT=8080
     ```

3. **Configure Desktop Environment:**
   - The desktop client reads the API host URL from the environment variable:

     ```powershell
     $env:FITLIFE_API_URL = "http://localhost:8080"
     ```

---

## Running the Application

Open separate terminal windows to launch each component:

### 1. Terminal 1 — Database (MongoDB)
Ensure local MongoDB service is running or start it manually:
```powershell
mongod --dbpath "C:\data\db"
```

### 2. Terminal 2 — Spring Boot REST API
Navigate to the `api` folder, set your environment variables, and launch the service:
```powershell
cd api
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"    # Adjust to your JDK path if needed
$env:MONGO_URI = "mongodb://localhost:27017"
$env:MONGO_DATABASE = "gym_db"
$env:JWT_SECRET = "U2VjdXJlU2VjcmV0S2V5Rm9ySldUVG9rZW5HZW5lcmF0aW9uMTIzNDU2"
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "AdminPassword123!"

.\mvnw.cmd spring-boot:run
```
*The API will start and listen on **http://localhost:8080**.*

### 3. Terminal 3 — JavaFX Desktop Application
In the root directory, set the API target and launch the JavaFX client:
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"    # Adjust to your JDK path if needed
$env:FITLIFE_API_URL = "http://localhost:8080"

.\mvnw.cmd javafx:run
```
*The JavaFX GUI window will open directly on your desktop.*

---

## Project Structure

```text
GymManagementApp/
├── .env.example                          # Public root environment template
├── .gitignore                            # Root Git exclusion rules
├── pom.xml                               # JavaFX desktop client build definition
├── mvnw / mvnw.cmd                       # Root Maven wrapper scripts
├── README.md                             # Comprehensive project documentation
│
├── .mvn/wrapper/                         # Root Maven wrapper binaries & config
│   ├── maven-wrapper.jar
│   └── maven-wrapper.properties
│
├── screenshots/                          # System interface screenshots for README
│   ├── admin dashboard.png
│   ├── Home.png
│   └── program-details.png
│
├── src/                                  # JavaFX Desktop Application
│   ├── main/
│   │   ├── java/org/example/gymmanagementapp/
│   │   │   ├── GymApp.java               # JavaFX Application entry point
│   │   │   ├── FitlifeApiClient.java     # HTTP Client & REST integration
│   │   │   ├── SessionContext.java       # JWT token & user session holder
│   │   │   ├── *Controller.java          # Screen controllers (Dashboard, Member, etc.)
│   │   │   ├── *ApiService.java          # Typed HTTP services
│   │   │   └── *Model.java               # Client domain models
│   │   └── resources/
│   │       ├── *.fxml                    # SceneBuilder FXML view layouts
│   │       └── styles.css                # Custom CSS theme styling
│   └── test/java/...                     # Desktop client unit tests
│
└── api/                                  # Spring Boot REST API Subproject
    ├── .env.example                      # Public API environment template
    ├── pom.xml                           # Spring Boot build & dependency configuration
    ├── mvnw / mvnw.cmd                   # API Maven wrapper scripts
    ├── README.md                         # Detailed API technical documentation
    ├── .mvn/wrapper/                     # API Maven wrapper binaries & config
    └── src/
        ├── main/
        │   ├── java/org/example/fitlife/api/
        │   │   ├── FitlifeApiApplication.java # Spring Boot entry point
        │   │   ├── auth/                 # Auth controllers, requests & services
        │   │   ├── resources/            # Management & admin controllers
        │   │   ├── security/             # JWT filter, token services & SecurityConfig
        │   │   └── MongoIndexConfig.java # MongoDB unique index lifecycle
        │   └── resources/
        │       └── application.properties # Spring configuration bindings
        └── test/java/...                 # API integration and security tests
```

---

## API Endpoints Overview

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register new member account and create profile |
| `POST` | `/api/auth/login` | Public | Authenticate credentials and return signed JWT Bearer token |
| `GET` | `/api/health` | Public | Service health check and liveness verification |
| `GET` | `/api/programs` | Public | Retrieve active gym programs and scheduled classes |
| `GET` | `/api/programs/{id}/availability` | Public | Advisory remaining capacity query for a date/slot |
| `GET` | `/api/members/me` | Member | Retrieve authenticated member profile |
| `PUT` | `/api/members/me` | Member | Update authenticated member contact and profile details |
| `GET` | `/api/members/me/memberships` | Member | Retrieve member's personal membership and billing history |
| `GET` | `/api/bookings/mine` | Member | Retrieve all bookings created by the authenticated member |
| `POST` | `/api/bookings` | Member | Reserve a workout slot with atomic capacity enforcement |
| `DELETE` | `/api/bookings/{id}` | Member | Cancel an owned booking and release slot capacity |
| `GET` | `/api/admin/dashboard` | Admin | Aggregate dashboard statistics, metrics, and revenue |
| `GET` | `/api/admin/members` | Admin | List, filter, and search all registered gym members |
| `POST` | `/api/admin/members/{id}/memberships` | Admin | Issue or renew a membership tier for a member |
| `GET/POST/PUT/DELETE` | `/api/admin/programs[/{id}]` | Admin | Program catalog and recurring weekly schedule CRUD |
| `GET/POST/PUT/DELETE` | `/api/admin/staff[/{id}]` | Admin | Staff and personal trainer roster management |
| `GET/PUT/DELETE` | `/api/admin/bookings[/{id}]` | Admin | Facility-wide booking oversight and payment verification |
| `POST` | `/api/admin/member-password-reset` | Admin | Administrative override to reset member credentials |

---

## Security & Architecture Highlights

- **Principle of Least Privilege:** Database ports and credentials remain completely unexposed to the presentation layer. The desktop client interacts strictly as an unprivileged HTTP consumer.
- **Robust Input Validation:** Strict constraints enforced across both client and server: ISO date formatting, future-date checks, positive numeric quantities, email formatting, and boundary restrictions.
- **Deterministic Concurrency:** Capacity reservation uses atomic MongoDB field manipulation, ensuring data integrity even under high concurrent booking loads.
- **Security Audit Verified:** Embedded Tomcat `10.1.61` and Jackson `2.18.12` overrides ensure protection against known deserialization, HTTP/2 multiplexing, and header injection vectors.

---

## License & Disclaimer

This project is created and provided for **educational, portfolio, and demonstration purposes**. All brand names, sample member data, and dummy records are purely illustrative.

---

## Author

**LIVINGSAN**
