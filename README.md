# FindIt – Lost & Found Management Platform

A modern, full-stack Lost & Found platform built with **Java 21, Spring Boot 3.4, Spring Security + JWT, Spring Data JPA, React 18, and Vite**.

## Key Features
- **Authentication & Authorization**: Secure Sign In & Sign Up with **BCrypt** password hashing, **JWT** stateless authentication, role-based access control (`USER`, `ADMIN`), logout, and protected routes.
- **Professional Dashboard**: Live KPI metrics (total reports, lost items, found items, recovered items, pending claims), interactive **Recharts** visualizations (7-day Lost vs Found bar chart, category breakdown donut chart), user report summary, and live activity feed.
- **Lost & Found Management**: Create, edit, and delete reports; upload and preview item photos (stored under `./uploads/`, max 5MB, validated image types); search, filter by type/category/status, sort, paginate, and toggle grid/table views.
- **Claim Management**: Submit claims on found items with required ownership proof; prevent duplicate, self, or unauthorized claims; approve/reject claims with review notes and automatic item status updates (`CLAIM_PENDING` → `CLAIMED` / `OPEN`).
- **User Profile**: View and update display name, phone, and department; inspect personal report and claim histories.
- **Admin Console**: Platform statistics & recovery rate, manage users (change role, enable/disable), moderate all reports & flagged suspicious listings, monitor claims, and inspect the audit activity log.
- **Design System**: Forest green, cream, and white SaaS interface with responsive sidebar navigation, loading skeletons, empty states, confirmation modals, and toast notifications.

## Demo Accounts (Seeded Automatically)
| Role | Email | Password |
| :--- | :--- | :--- |
| **Admin** | `admin@findit.app` | `Admin@123` |
| **Member** | `student@example.com` | `Student@123` |
| **Member** | `desk@example.com` | `Campus@123` |
| **Member** | `maya@findit.app` | `Maya@123` |

## Project Structure
- `backend/` — Spring Boot API (`model`, `repo`, `dto`, `exception`, `security`, `service`, `web`, `config`)
- `frontend/` — React + Vite application (`api.js`, `context/`, `components/`, `pages/`, `style.css`)

## Running Locally

### 1. Start the Backend (H2 database by default)
```powershell
cd backend
mvn spring-boot:run
```
Backend API: `http://localhost:8080`
H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/findit`, user: `sa`, blank password)

### 2. Start the Frontend
In a separate terminal:
```powershell
cd frontend
npm install
npm run dev
```
Frontend App: `http://localhost:5173`

### 3. Run Tests & Production Build
```powershell
# Backend integration tests (uses in-memory H2 profile)
mvn -f backend/pom.xml test

# Frontend production build
npm run --prefix frontend build
```

## Optional MySQL Configuration
Create a MySQL database named `findit`, then start the backend with:
```powershell
$env:SPRING_PROFILES_ACTIVE="mysql"
$env:DB_URL="jdbc:mysql://localhost:3306/findit?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER="root"
$env:DB_PASSWORD="yourpassword"
mvn spring-boot:run
```

> Override `JWT_SECRET` and `CORS_ALLOWED_ORIGINS` via environment variables before deploying to production.

## API Overview
- **Auth**: `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`
- **Profile**: `GET /api/users/me`, `PUT /api/users/me`
- **Dashboard**: `GET /api/dashboard/stats`
- **Items**: `GET /api/items` (paged/filtered/sorted), `GET /api/items/categories`, `GET /api/items/my`, `GET /api/items/{id}`, `POST /api/items`, `PUT /api/items/{id}`, `DELETE /api/items/{id}`, `POST /api/items/{id}/image`, `POST /api/items/{id}/flag`
- **Claims**: `POST /api/items/{itemId}/claims`, `GET /api/claims/my`, `GET /api/claims/incoming`, `GET /api/items/{itemId}/claims`, `PATCH /api/claims/{id}/review`
- **Admin (`ROLE_ADMIN`)**: `GET /api/admin/stats`, `GET /api/admin/users`, `PATCH /api/admin/users/{id}/role`, `PATCH /api/admin/users/{id}/status`, `GET /api/admin/items`, `POST /api/admin/items/{id}/unflag`, `DELETE /api/admin/items/{id}`, `GET /api/admin/claims`, `GET /api/admin/activity`
- **Files**: `GET /api/files/{filename}`

## Deployment configuration

For local development, the existing demo accounts are seeded by default.
Set `FINDIT_DEMO_SEED=false` for a shared database before its first startup.
Use `SPRING_PROFILES_ACTIVE=mysql,production` for a configured MySQL deployment,
provide a strong `JWT_SECRET` and explicit `CORS_ALLOWED_ORIGINS`, and provision
the schema and initial administrator separately. The production profile validates
rather than updates the schema. Disabling demo seeding does not remove existing demo accounts.

Copy `frontend/.env.example` to `frontend/.env.local` to configure the API origin.
Run `npm ci` in frontend to install exactly the locked dependencies.

## Saved reports

Open an item and select **Save report**. The Saved Reports dashboard is accessible
from each role's sidebar; remove entries or refresh their current status.
The shortlist is scoped to each user ID and stored on this browser, not synchronized
to the backend. Report IDs (not report content) are saved locally.

## Automated checks

From the repository root:

```powershell
npm --prefix frontend run check
npm --prefix frontend test
npm --prefix frontend run build
mvn -B -f backend/pom.xml test
```

GitHub Actions runs frontend and backend checks on pushes and pull requests.

## Update 02 workflows

- Potential Matches suggests recent opposite-type reports in the same category using transparent title, location and date signals. Suggestions are not proof of identity or ownership; comparison is limited to the latest 100 candidates.
- Notifications includes a paginated history, page-local search, unread filtering, and a server-scoped mark-all-read action.
- Browse reports supports start/end dates and CSV export of the displayed results. Personal report history can also be exported.
- Claims, staff queues, moderator reports, and administrative users/reports have additional search and filter controls.

Apply Update 01 before Update 02. The Java and frontend workflows in GitHub Actions run the full dependency-backed suites.

### Recovery and role workflow checks

- Sign in as a student, create an unpublished report draft, reload, restore it, and publish. The browser-local text draft should disappear after a successful save.
- Save a browse filter preset, reload, apply it, and delete it. Open a copied report link while signed in.
- Open Recovery, Matches, Saved Reports and Notifications. Check empty lists, filters, refresh behavior and direct report links.
- As staff, validate handover inputs, reject duplicate submissions and export a handover summary. The export excludes recipient emails and student ID values.
- As moderator, review a report or resolve a dispute, refresh the queue and export the visible report summary.
- Run `npm --prefix frontend run check` and `npm --prefix frontend test`. With frontend dependencies installed, run `npm --prefix frontend run build`. With Maven installed, run `mvn -f backend/pom.xml test` before deployment.
