# EventSphere Desktop — GUI Application

A native JavaFX desktop GUI client for **EventSphere** (Event & Venue Booking Platform), connecting directly to PostgreSQL via HikariCP and featuring BCrypt authentication, an interactive `WebView` 3D Venue Explorer, OpenPDF invoice/report generation, and CSV exports.

---

## 1. Technology Stack

- **Language**: Java 25 LTS (compiled with `--release 25`, verified on JDK 26)
- **Desktop UI Framework**: **JavaFX 26** (`javafx-controls`, `javafx-fxml`, `javafx-web`) with a centralized CSS design token system ([styles.css](src/main/resources/css/styles.css))
- **Build & Run Tool**: Apache Maven (`exec-maven-plugin:3.5.0`, `javafx-maven-plugin:0.0.8`)
- **Database**: PostgreSQL 18 (`org.postgresql:postgresql:42.7.3`) + **HikariCP** (`5.1.0`)
- **Security**: **BCrypt** (`at.favre.lib:bcrypt:0.10.2`, cost 12) + SHA-256 password reset tokens
- **PDF Invoices & Reports**: **OpenPDF** (`com.github.librepdf:openpdf:1.3.30`)
- **Testing**: JUnit 5 (`5.10.2`) + Maven Surefire (`3.2.5`)

---

## 2. Database Schema & Compatibility

The application uses and preserves the shared EventSphere PostgreSQL schema ([sql/schema.sql](sql/schema.sql), aligned with the live web platform database):

| Area | Tables Used |
| :--- | :--- |
| **Accounts & Auth** | `admin_users`, `host_users`, `customer_users`, `password_resets`, `login_tokens` |
| **Venues & 3D Explorer** | `venues` (including `model_url`, `available`), `venue_hotspots`, `venue_blackouts` |
| **Bookings & Billing** | `events`, `bookings`, `bills`, `promocodes`, `waitlist` |
| **Engagement & Audit** | `favorites`, `feedback`, `notifications`, `audit_logs` |

> **Tip**: On a fresh database, you can initialize missing tables from the Login screen via **DB Settings** → **Save & Init Schema** (with confirmation).

---

## 3. Implemented Desktop Modules & Screens

### A. Authentication & Database Settings ([login.fxml](src/main/resources/fxml/login.fxml))
- Async role-aware login (`CUSTOMER`, `HOST`, `ADMIN`) against `customer_users`, `host_users`, and `admin_users` using BCrypt, with a **Show password** toggle.
- Customer self-registration (`full_name`, `email`, `password`) and two-step SHA-256 password reset (`password_resets`).
- Live database connection status indicator and **DB Settings** dialog to configure JDBC URL/credentials and initialize `sql/schema.sql`.
- Session state managed via [SessionContext.java](src/main/java/com/eventsphere/desktop/SessionContext.java).

### B. Customer Workspace ([customer_dashboard.fxml](src/main/resources/fxml/customer_dashboard.fxml))
- **Venues & 3D Explorer**: Async filterable venue table (`event_type`, `location`, `max_capacity`, `hourly_rate`) with **Clear** filters, structured **Compare Selected** `TableView`, favorites toggle, reviews list, and embedded `WebView` 3D floorplan ([venue-3d.html](src/main/resources/web/venue-3d.html) / [venue-3d.js](src/main/resources/web/venue-3d.js)) with `SEATING`, `STAGE`, and `DINING` layer toggles and clickable hotspots.
- **Book & Checkout**: Single-venue and multi-venue booking with blackout and hour-overlap conflict checks, promo code validation, live cost calculation, waitlist signup, and review submission.
- **My Bookings & Bills**: View, edit, or cancel bookings (with confirmation), mark bills paid, and export/open PDF invoices via [PdfInvoiceService.java](src/main/java/com/eventsphere/desktop/service/PdfInvoiceService.java).
- **Favorites, Notifications & Profile**: Manage favorite venues, read/clear notifications, and update customer profile/password.

### C. Host Workspace ([host_dashboard.fxml](src/main/resources/fxml/host_dashboard.fxml))
- **My Venues & 3D Hotspots**: Create, edit, and delete host-owned venues (with confirmation), browse image & `.glb`/`.gltf` 3D floorplans, and manage `venue_hotspots` (`zone_title`, `zone_type`, `description`).
- **Blackout Calendar**: Block/unblock maintenance or private dates (`venue_blackouts`).
- **Bookings, Analytics & Notifications**: Revenue and booking summary cards, per-venue `BarChart` analytics, booking list, and host notifications loaded asynchronously.

### D. Admin Console ([admin_dashboard.fxml](src/main/resources/fxml/admin_dashboard.fxml))
- **Bookings**: Approve (`CONFIRMED`) or cancel platform bookings (with confirmation).
- **Venues**: List, create, toggle availability, and delete venues (with confirmation).
- **Users**: Filter by role (`CUSTOMER`, `HOST`, `ADMIN`) and create new users.
- **Promo Codes & Feedback**: Create/toggle promo codes and inspect customer feedback.
- **Audit & Security Logs**: Filter and inspect recent `audit_logs` entries.
- **Reports & Export**: Async export of platform bookings to CSV ([CsvExportService.java](src/main/java/com/eventsphere/desktop/service/CsvExportService.java)) or PDF ([PdfInvoiceService.java](src/main/java/com/eventsphere/desktop/service/PdfInvoiceService.java)).

---

## 4. Project Layout

```text
EventSphere Desktop App/
├── pom.xml
├── README.md
├── sql/
│   └── schema.sql
└── src/
    ├── main/
    │   ├── java/com/eventsphere/
    │   │   ├── dao/                           # JDBC DAOs (User, Venue, Booking, Bill, Promo, Audit, etc.)
    │   │   ├── desktop/
    │   │   │   ├── EventSphereApp.java        # JavaFX Application entry point & stage shell
    │   │   │   ├── Launcher.java              # Classpath launcher (JDK 26 compatible)
    │   │   │   ├── SessionContext.java        # Logged-in user & role state
    │   │   │   ├── controller/                # Login, CustomerDashboard, HostDashboard, AdminDashboard
    │   │   │   └── service/                   # AsyncTaskUtil, PdfInvoiceService, CsvExportService, Venue3DService
    │   │   ├── model/                         # Domain POJOs (User, Venue, Booking, Bill, etc.)
    │   │   ├── security/                      # PasswordVerifier (BCrypt)
    │   │   └── util/                          # DBUtil (HikariCP), FormatUtil, TokenUtil
    │   └── resources/
    │       ├── css/styles.css                 # Centralized JavaFX design system
    │       ├── fxml/                          # login, customer_dashboard, host_dashboard, admin_dashboard
    │       └── web/                           # venue-3d.html & venue-3d.js
    └── test/
        └── java/com/eventsphere/              # JUnit 5 unit tests for services, security, and utilities
```

---

## 5. Environment Configuration, Build & Run

Configure PostgreSQL connection environment variables (or configure them in the **DB Settings** dialog at startup):

```powershell
$env:EVENTSPHERE_DB_URL = "jdbc:postgresql://localhost:5432/eventsphere"
$env:EVENTSPHERE_DB_USER = "postgres"
$env:EVENTSPHERE_DB_PASSWORD = "your_password"
```

### Build, Test & Launch

```powershell
# Compile
mvn clean compile

# Run JUnit 5 unit tests
mvn clean test

# Launch the desktop application (uses Launcher on classpath; recommended on JDK 26)
mvn compile exec:java
```

> **Note on JDK 26**: Use `mvn compile exec:java` rather than `mvn javafx:run`, because `javafx.web` still declares `requires jdk.jsobject` on the module path while JDK 26 removed `jdk.jsobject` from the JDK. Launching via `Launcher` on the classpath avoids that boot-layer error.
