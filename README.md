# EventSphere Desktop

EventSphere Desktop is a native JavaFX client for the EventSphere venue booking platform. It connects to the shared PostgreSQL database through HikariCP and provides separate workspaces for customers, venue hosts, and administrators.

---

## Architecture

```mermaid
flowchart LR
    UI["JavaFX FXML Views & Controllers\n(Login, Customer, Host, Admin)"]
    Async["AsyncTaskUtil\n(Background Worker Pool)"]
    Svc["Desktop Services\n(BookingService, Venue3DService,\nPdfInvoiceService, CsvExportService)"]
    DAO["JDBC DAOs\n(User, Venue, Booking, Bill, Promo, Audit)"]
    Pool["DBUtil (HikariCP Pool)"]
    DB[("PostgreSQL 18\nShared Web + Desktop DB")]
    Web["WebView 3D Explorer\n(venue-3d.html / venue-3d.js)"]

    UI --> Async
    UI --> Svc
    UI --> Web
    Async --> DAO
    Svc --> DAO
    DAO --> Pool
    Pool --> DB
```

---

## Technology Stack

- **Language**: Java 25 LTS (`--release 25`, tested on JDK 26)
- **Desktop UI**: JavaFX 26 (`javafx-controls`, `javafx-fxml`, `javafx-web`) with CSS tokens in [styles.css](src/main/resources/css/styles.css)
- **Build & Run**: Apache Maven (`exec-maven-plugin:3.5.0`, `javafx-maven-plugin:0.0.8`)
- **Database**: PostgreSQL 18 (`org.postgresql:postgresql:42.7.3`) with HikariCP (`5.1.0`)
- **Security**: BCrypt (`at.favre.lib:bcrypt:0.10.2`, cost 12) and SHA-256 password reset tokens
- **Reporting**: OpenPDF (`1.3.30`) for invoices and booking reports, plus CSV export
- **Testing**: JUnit 5 (`5.10.2`) and Maven Surefire (`3.2.5`)

---

## Database Configuration

Set your PostgreSQL connection environment variables before launching the app (or configure them in the **DB Settings** dialog on the login screen). `DBUtil` does not ship with a hardcoded database password.

```powershell
$env:EVENTSPHERE_DB_URL = "jdbc:postgresql://localhost:5432/eventsphere"
$env:EVENTSPHERE_DB_USER = "postgres"
$env:EVENTSPHERE_DB_PASSWORD = "your_password"
```

The desktop client shares the existing web platform schema ([sql/schema.sql](sql/schema.sql)):

| Area | Tables |
| :--- | :--- |
| **Accounts & Auth** | `admin_users`, `host_users`, `customer_users`, `password_resets`, `login_tokens` |
| **Venues & 3D Explorer** | `venues`, `venue_hotspots`, `venue_blackouts` |
| **Bookings & Billing** | `events`, `bookings`, `bills`, `promocodes`, `waitlist` |
| **Engagement & Audit** | `favorites`, `feedback`, `notifications`, `audit_logs` |

On an empty database, open **DB Settings** on the login screen and choose **Save & Init Schema** to create missing tables.

---

## Workspaces

- **Login & DB Settings** ([login.fxml](src/main/resources/fxml/login.fxml)): Role-aware BCrypt sign-in (`CUSTOMER`, `HOST`, `ADMIN`), password visibility toggle, customer registration, two-step SHA-256 password reset, and live connection status.
- **Customer Workspace** ([customer_dashboard.fxml](src/main/resources/fxml/customer_dashboard.fxml)): Venue filtering, multi-venue comparison table, embedded `WebView` 3D floorplan with `SEATING`/`STAGE`/`DINING` layer toggles and hotspots, atomic single/multi-venue booking with blackout and time-slot conflict checks, promo-code billing, waitlist signup, PDF invoice export, favorites, notifications, reviews, and profile editing.
- **Host Workspace** ([host_dashboard.fxml](src/main/resources/fxml/host_dashboard.fxml)): Venue CRUD, image and `.glb`/`.gltf` model path selection, `venue_hotspots` configuration, blackout calendar, per-venue revenue `BarChart`, booking tracking, and notifications.
- **Admin Console** ([admin_dashboard.fxml](src/main/resources/fxml/admin_dashboard.fxml)): Booking approval (`APPROVED`) and cancellation, venue management, user listing and creation, promo-code creation/toggling, feedback inspection, `audit_logs` filtering, and CSV/PDF report exports.

---

## Project Layout

```text
EventSphere Desktop App/
├── .gitignore
├── pom.xml
├── README.md
├── sql/
│   └── schema.sql
└── src/
    ├── main/
    │   ├── java/com/eventsphere/
    │   │   ├── dao/                           # JDBC DAOs (atomic booking/bill/promo transaction)
    │   │   ├── desktop/
    │   │   │   ├── EventSphereApp.java        # JavaFX Application entry point & stage shell
    │   │   │   ├── Launcher.java              # Classpath launcher (JDK 26 compatible)
    │   │   │   ├── SessionContext.java        # Logged-in user & role state
    │   │   │   ├── controller/                # Login, CustomerDashboard, HostDashboard, AdminDashboard
    │   │   │   └── service/                   # AsyncTaskUtil, BookingService, PdfInvoiceService, CsvExportService, Venue3DService
    │   │   ├── model/                         # Domain POJOs
    │   │   ├── security/                      # PasswordVerifier (BCrypt)
    │   │   └── util/                          # DBUtil (HikariCP), FormatUtil, TokenUtil
    │   └── resources/
    │       ├── css/styles.css                 # JavaFX design tokens and component styles
    │       ├── fxml/                          # login, customer_dashboard, host_dashboard, admin_dashboard
    │       └── web/                           # venue-3d.html & venue-3d.js
    └── test/
        └── java/com/eventsphere/              # JUnit 5 unit and conditional DB integration tests
```

---

## Build, Test & Launch

```powershell
# Compile
mvn clean compile

# Run unit tests (and DB integration tests if EVENTSPHERE_DB_PASSWORD is set)
mvn clean test

# Launch the desktop application
mvn compile exec:java
```

Use `mvn compile exec:java` rather than `mvn javafx:run` on JDK 26, because `javafx.web` declares `requires jdk.jsobject` on the module path while JDK 26 removed `jdk.jsobject` from the JDK. Launching via `Launcher` on the classpath avoids that boot-layer error.
