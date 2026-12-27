# Graph Report - EventSphere Desktop App  (2026-12-25)

## Corpus Check
- 49 files · ~17,450 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 5 file(s) not represented in the graph (top: .fxml 4, (none) 1)

## Summary
- 639 nodes · 1783 edges · 22 communities (7 shown, 15 thin omitted)
- Extraction: 71% EXTRACTED · 29% INFERRED · 0% AMBIGUOUS · INFERRED: 512 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `8c769497`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Booking
- javafx.fxml.FXML
- DBUtil.java
- .getConnection
- Venue
- HostDashboardController
- Feedback
- VenueHotspot
- EventSphere Desktop — GUI Application
- LoginController
- CustomerDashboardController.java
- PromoCode
- WaitlistEntry
- Notification
- Event
- PdfInvoiceService.java
- AuditLog
- EventSphereApp.java
- AsyncTaskUtil.java
- .currency
- PdfInvoiceService
- com.eventsphere:eventsphere-desktop

## God Nodes (most connected - your core abstractions)
1. `CustomerDashboardController` - 60 edges
2. `Booking` - 48 edges
3. `Venue` - 44 edges
4. `AdminDashboardController` - 41 edges
5. `User` - 38 edges
6. `HostDashboardController` - 36 edges
7. `Bill` - 32 edges
8. `DBUtil` - 26 edges
9. `Feedback` - 24 edges
10. `VenueHotspot` - 24 edges

## Surprising Connections (you probably didn't know these)
- `Build, Test & Launch` --references--> `Launcher`  [INFERRED]
  README.md → src/main/java/com/eventsphere/desktop/Launcher.java
- `AdminDashboardController` --references--> `AuditDAO`  [EXTRACTED]
  src/main/java/com/eventsphere/desktop/controller/AdminDashboardController.java → src/main/java/com/eventsphere/dao/AuditDAO.java
- `AdminDashboardController` --references--> `BookingDAO`  [EXTRACTED]
  src/main/java/com/eventsphere/desktop/controller/AdminDashboardController.java → src/main/java/com/eventsphere/dao/BookingDAO.java
- `AdminDashboardController` --references--> `FeedbackDAO`  [EXTRACTED]
  src/main/java/com/eventsphere/desktop/controller/AdminDashboardController.java → src/main/java/com/eventsphere/dao/FeedbackDAO.java
- `AdminDashboardController` --references--> `PromoDAO`  [EXTRACTED]
  src/main/java/com/eventsphere/desktop/controller/AdminDashboardController.java → src/main/java/com/eventsphere/dao/PromoDAO.java

## Import Cycles
- None detected.

## Communities (22 total, 15 thin omitted)

### Community 0 - "Booking"
Cohesion: 0.07
Nodes (6): BillDAO, BookingDAO, Bill, Booking, CsvExportServiceTest, PdfInvoiceServiceTest

### Community 2 - "DBUtil.java"
Cohesion: 0.07
Nodes (4): DBUtil, TokenUtil, FormatUtilTest, TokenUtilTest

### Community 3 - ".getConnection"
Cohesion: 0.08
Nodes (9): FavoriteDAO, UserDAO, User, Role, ADMIN, CUSTOMER, HOST, PasswordVerifier (+1 more)

### Community 4 - "Venue"
Cohesion: 0.12
Nodes (3): VenueDAO, Venue3DService, Venue

### Community 5 - "HostDashboardController"
Cohesion: 0.10
Nodes (3): VenueBlackoutDAO, HostDashboardController, VenueBlackout

### Community 8 - "EventSphere Desktop — GUI Application"
Cohesion: 0.10
Nodes (16): 1. Technology Stack, 2. Database Schema & Compatibility, 3. Implemented Desktop Modules & Screens, 4. Project Layout, 5. Environment Configuration, Build & Run, A. Authentication & Database Settings ([login.fxml](src/main/resources/fxml/login.fxml)), B. Customer Workspace ([customer_dashboard.fxml](src/main/resources/fxml/customer_dashboard.fxml)), Build, Test & Launch (+8 more)

### Community 9 - "LoginController"
Cohesion: 0.14
Nodes (3): AuditDAO, LoginController, Task<>

## Knowledge Gaps
- **4 isolated node(s):** `com.eventsphere:eventsphere-desktop`, `ADMIN`, `CUSTOMER`, `HOST`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 158 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **15 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CustomerDashboardController` connect `javafx.fxml.FXML` to `Booking`, `.getConnection`, `Venue`, `HostDashboardController`, `Feedback`, `VenueHotspot`, `LoginController`, `CustomerDashboardController.java`, `PromoCode`, `WaitlistEntry`, `Notification`, `.currency`, `PdfInvoiceService`?**
  _High betweenness centrality (0.136) - this node is a cross-community bridge._
- **What connects `com.eventsphere:eventsphere-desktop`, `ADMIN`, `CUSTOMER` to the rest of the system?**
  _4 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Booking` be split into smaller, more focused modules?**
  _Cohesion score 0.07469135802469136 - nodes in this community are weakly interconnected._
- **Why does `AdminDashboardController` connect `javafx.fxml.FXML` to `Booking`, `.getConnection`, `Venue`, `Feedback`, `LoginController`, `CustomerDashboardController.java`, `PromoCode`, `AuditLog`, `.currency`, `PdfInvoiceService`?**
  _High betweenness centrality (0.133) - this node is a cross-community bridge._
- **Should `javafx.fxml.FXML` be split into smaller, more focused modules?**
  _Cohesion score 0.07543859649122807 - nodes in this community are weakly interconnected._
- **Why does `Booking` connect `Booking` to `javafx.fxml.FXML`, `DBUtil.java`, `HostDashboardController`, `PdfInvoiceService.java`, `.currency`, `PdfInvoiceService`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **Should `DBUtil.java` be split into smaller, more focused modules?**
  _Cohesion score 0.07475678443420379 - nodes in this community are weakly interconnected._