# FOODSHARE — Smart Food Demand Prediction, Management & Redistribution Platform

**Prevent First. Redistribute the Remaining Safe Surplus.**

FOODSHARE is a full-stack, multi-college SaaS platform for college hostels, canteens, wardens, and charitable organisations (NGOs, Ashrams, Old-Age Homes, Orphanages).

---

## Architecture Overview

- **Backend**: Java 21, Spring Boot 3.4, Spring Security (JWT access token + `HttpOnly` refresh token cookie), Spring Data JPA, Flyway migrations (`V1__init_schema.sql`, `V2__seed_defaults.sql`), MySQL 8, Redis caching, OpenAPI/Swagger (`/swagger-ui.html`).
- **Frontend**: React 19, TypeScript, Vite, Tailwind CSS, TanStack Query, React Hook Form + Zod, Recharts, Lucide Icons.
- **Timezone**: `Asia/Kolkata` for all meal schedules and booking cutoff enforcement.

### Five Role-Based Portals

1. **Student (`ROLE_STUDENT`)**: Mobile-first home dashboard, 7-day meal planner (`HAVING` / `NOT_HAVING`), cutoff locking, post-cutoff exception requests, booking history, notifications, dietary profile.
2. **Warden (`ROLE_WARDEN`)**: Hostel-isolated monitoring, non-responder tracking & reminders, hostel demand verification & submission to canteen, exception approval/rejection with mandatory reason, hostel analytics.
3. **Canteen Manager (`ROLE_CANTEEN_MANAGER`)**: Menu management, hostel-wise demand consolidation, Smart Food Demand Engine (`confirmed + (noResponse * rate) + buffer%`) with override audit, food preparation & meals served tracking, inventory, safety-verified surplus publishing, donation tracking, analytics.
4. **Organisation (`ROLE_ORGANISATION`)**: Public registration (`POST /api/v1/organisations/register`), admin verification gate, distance-based nearby surplus discovery (Haversine GPS matching), full/partial donation acceptance with optimistic locking, handover receipt confirmation.
5. **College Super Admin (`ROLE_SUPER_ADMIN`)**: Multi-college management, hostels, canteens, user & role provisioning, CSV student bulk import, organisation verification, meal schedule/cutoff configuration, system analytics, audit logs.

---

## Local Development Setup

### Prerequisites
- Java 21+ (or JDK 25 compiling `--release 21`)
- Maven 3.9+
- Node.js 20+ & npm
- MySQL 8 (or Docker)

### 1. Run Backend (with `dev` profile)
```bash
cd backend
cp ../.env.example ../.env
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```
Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

When running with `SPRING_PROFILES_ACTIVE=dev`, `DevDataSeeder` initializes a sample college, hostel, canteen, verified NGO, and demo accounts (password: `Password@123`):
- Student: `student@foodshare.edu`
- Warden: `warden@foodshare.edu`
- Canteen Manager: `canteen@foodshare.edu`
- Organisation (NGO): `ngo@foodshare.edu`
- College Super Admin: `admin@foodshare.edu`

### 2. Run Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## Docker Deployment

```bash
cp .env.example .env
# Edit .env with strong passwords and JWT_SECRET
docker compose up --build -d
```
The application is served via Nginx at `http://localhost` (proxying `/api/` and `/swagger-ui` to the Spring Boot backend).

---

## Running Automated Tests

### Backend (JUnit 5 + Spring Boot Test + H2 MySQL Mode + Flyway)
```bash
cd backend
mvn test
```

### Frontend (Vitest + React Testing Library + TypeScript Build)
```bash
cd frontend
npm test
npm run build
```

---

## Database Backup Guidance

For production MySQL 8 deployments, schedule daily logical backups using `mysqldump`:
```bash
mysqldump --single-transaction --routines --triggers -u "$DB_USERNAME" -p"$DB_PASSWORD" foodshare | gzip > "foodshare_$(date +%F).sql.gz"
```
Store encrypted backups off-host and test restoration periodically against a staging database.
