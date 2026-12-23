# GearVault

**Campus equipment booking and return management for university clubs**

GearVault helps student clubs reserve shared equipment for events. A club organiser can request a specific microphone, projector or camera for a time slot. A coordinator reviews the request, hands over the equipment and records its condition when it comes back.

The application distinguishes a **reservation** from a **physical handover**. An approved microphone can still be in the equipment room. An issued microphone stays checked out until someone records its return, even if the scheduled event has ended.

[Booking example](#booking-example) · [Architecture](#architecture) · [Local setup](#local-setup) · [Verification](#verification) · [Troubleshooting](#troubleshooting)

## Booking example

Dhwani and LEO are hosting events on the same day. Both clubs want the same microphone.

| Step | Action | Result |
| --- | --- | --- |
| 1 | Dhwani requests `MIC-01` from 4 to 6 PM. | The request enters the coordinator’s queue. |
| 2 | The coordinator approves it. | GearVault reserves `MIC-01` for Dhwani. |
| 3 | LEO requests `MIC-01` from 5 to 7 PM. | The two events overlap for one hour. |
| 4 | The coordinator attempts to approve LEO’s request. | Approval is blocked. The request stays pending with a conflict flag and a note. |
| 5 | LEO switches its pending request to an available `MIC-02`. | GearVault clears the old conflict flag and keeps the request pending for review. |
| 6 | The coordinator approves the new choice. | Both events now have a microphone reserved. |

The same asset can be reserved for consecutive slots. A booking ending at 6 PM and another starting at 6 PM do not overlap. If the first club returns the equipment late, the second handover is blocked until the first return is recorded.

## User roles

| Feature | Coordinator | Club organiser |
| --- | --- | --- |
| Dashboard | Monitor ready stock, issued assets, pending approvals and maintenance | Track the club’s requests and outstanding equipment |
| Inventory | Add, edit, retire and restore equipment or mark it for maintenance | Browse equipment and check a time slot |
| Requests | Review requests, flag conflicts, suggest alternatives, approve or reject | Submit requests, switch assets on pending requests and cancel eligible bookings |
| Issue and return | Record handovers, return conditions and notes | Follow the club’s request status |
| Accounts | Manage clubs, create organiser accounts, reset passwords and change account access | Sign in with coordinator-provided credentials and change the password |

There is no public registration page. Organisers belong to a club and can access that club’s requests. The interface includes search, status filters, light and dark themes, and separate coordinator and organiser navigation.

## Request lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING : Submit
    PENDING --> PENDING : Flag conflict or switch asset
    PENDING --> APPROVED : Approve
    PENDING --> REJECTED : Reject
    PENDING --> CANCELLED : Cancel
    APPROVED --> CANCELLED : Cancel before issue
    APPROVED --> REJECTED : Coordinator withdraws approval
    APPROVED --> ISSUED : Hand over
    ISSUED --> RETURNED : Record condition
```

A conflict is a flag on a pending request. An overdue item is an issued request whose end time has passed. Neither needs its own request status.

| Return condition | What happens to the asset |
| --- | --- |
| `GOOD` | The checkout closes and the equipment can be issued again, subject to reservations. |
| `DAMAGED` | The asset moves to maintenance and is unavailable for new bookings. |
| `LOST` | The asset is marked inactive and removed from circulation. Its request history is retained. |

## How approval handles simultaneous bookings

Two coordinators can open the same queue before either one approves a request. A check made only when the page loads would be stale by the time the second coordinator clicks **Approve**.

The approval logic lives in [EquipmentRequestDAO.java](src/main/java/com/dao/EquipmentRequestDAO.java). Its `approve()` method uses a JDBC transaction with `READ_COMMITTED` isolation.

1. Read the requested equipment ID and lock that equipment row using `SELECT ... FOR UPDATE`.
2. Lock the request and check that it is still pending and still refers to the same asset.
3. Check the asset’s availability and look for overlapping approved or issued requests.
4. If a conflict exists, save a note and flag the pending request. Otherwise, record the approval and reviewer.
5. Commit the result or roll back the failed transaction, releasing the locks.

The overlap check uses these conditions, shown with descriptive parameter names.

```sql
existing.start_time < requested_end
AND existing.end_time > requested_start
```

Approvals for the same equipment row wait for one another. The second transaction can see the first committed reservation before it decides. Pending requests do not reserve equipment. Direct database writes outside this workflow bypass the application’s approval checks.

## Architecture

GearVault uses a server-rendered MVC structure. Servlets handle HTTP requests, Java models carry application data, DAOs execute SQL through JDBC, and JSP pages render the results.

```mermaid
flowchart TD
    A[Browser] --> B[Servlet filters]
    B --> C[Controller servlet]
    C --> D[DAO]
    D <-->|JDBC| E[(MySQL)]
    D --> F[Java models and results]
    F --> C
    C -->|Forward| G[JSP and JSTL views]
    G -->|HTML| A
    C -->|Redirect after a form submission| A
```

### Technology stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 25, Jakarta Servlets, JDBC |
| Views | JSP, Jakarta Standard Tag Library, HTML, CSS, JavaScript |
| Database | MySQL with InnoDB transactions and row-level locking |
| Authentication | jBCrypt, HTTP sessions, role-based access checks |
| Development | Eclipse IDE for Enterprise Java and Web Developers, Apache Tomcat 11 |

### Source guide

| Path | Responsibility |
| --- | --- |
| [controller](src/main/java/com/controller/) | Login, dashboards, account management, equipment, requests and returns |
| [dao](src/main/java/com/dao/) | Database queries, availability checks and transaction boundaries |
| [model](src/main/java/com/model/) | Users, clubs, equipment, requests and category stock |
| [filter](src/main/java/com/filter/) | Session validation, route permissions, CSRF checks and response headers |
| [utility](src/main/java/com/utility/) | JDBC configuration, password generation, validation helpers and categories |
| [index.jsp](src/main/webapp/index.jsp) | Role selection and sign-in |
| [WEB-INF/views](src/main/webapp/WEB-INF/views/) | Protected JSP pages and reusable layout fragments |
| [assets](src/main/webapp/assets/) | Styles, theme switching, animation and client-side interactions |
| [web.xml](src/main/webapp/WEB-INF/web.xml) | Welcome page, session settings and error handling |

### Database model

| Table | Purpose |
| --- | --- |
| `clubs` | Club identity, category and active status |
| `users` | Coordinator and organiser accounts, password hashes, club membership and login state |
| `equipment` | One row per physical asset, identified by a unique asset code |
| `equipment_requests` | Event details, booking window, club, asset, approval, handover and return records |

One club can have several organisers and many requests. Each request links one club, one requester and one asset. Separate user references record who reviewed, issued and received the equipment.

## Local setup

The Eclipse project is named `UniversityEquipmentTracker02`. The steps below assume the repository root contains `.project`, `.classpath`, `.settings/`, `src/` and [schema.sql](schema.sql).

### 1. Prepare the environment

Use JDK 25 and Eclipse with Java 25 and Web Tools support. The supplied Eclipse configuration targets Apache Tomcat 11.0.4 and Dynamic Web Module 5.0. Select your installed Tomcat 11 runtime if its name differs. For the starter schema, use MySQL 8.0.16 or later with InnoDB.

This is an Eclipse Dynamic Web Project. Dependencies are loaded from `src/main/webapp/WEB-INF/lib/`.

| Dependency | Version in the project |
| --- | --- |
| MySQL Connector/J | 9.7.0 |
| Jakarta JSTL API | 3.0.1 |
| Jakarta JSTL implementation | 3.0.1 |
| jBCrypt | 0.4 |

Tomcat supplies the Servlet and JSP APIs. Avoid adding duplicate copies of those API JARs to the application.

### 2. Import into Eclipse

1. Clone the repository using the HTTPS URL from GitHub’s **Code** menu, or download and extract the ZIP.
2. Select **File → Import → General → Existing Projects into Workspace**.
3. Select the directory containing `.project` and import `UniversityEquipmentTracker02`.
4. In **Window → Preferences → Java → Installed JREs**, register the JDK 25 installation.
5. In **Project → Properties → Targeted Runtimes**, select your Tomcat 11 runtime.
6. In **Java Build Path → Libraries**, remove any missing absolute Windows references to JSTL JARs. Confirm both JSTL JARs appear under **Web App Libraries**.
7. Run **Project → Clean**.

### 3. Prepare MySQL

For a fresh local installation, run [schema.sql](schema.sql) in MySQL Workbench. It creates `university_equipment_tracker_2` and the four tables. The script is a starter schema reconstructed from the application’s DAO queries. It contains no sample accounts, credentials or event records.

**Already have a working database?** Keep it and configure the connection in the next step. The starter script is intended for an empty installation and does not migrate existing data.

Verify the selected database in Workbench.

```sql
USE university_equipment_tracker_2;
SHOW TABLES;
```

The expected tables are `clubs`, `equipment`, `equipment_requests` and `users`.

### 4. Configure the Tomcat database connection

[DBConnection.java](src/main/java/com/utility/DBConnection.java) reads JVM system properties first, then environment variables, then its source defaults. Set the following variables for the **Tomcat process**.

| Environment variable | JVM property | Example value |
| --- | --- | --- |
| `GV_DB_URL` | `gv.db.url` | `jdbc:mysql://localhost:3306/university_equipment_tracker_2` |
| `GV_DB_USER` | `gv.db.user` | `gearvault_app` |
| `GV_DB_PASSWORD` | `gv.db.password` | Your local MySQL application account password |

Use an existing MySQL application account or create one with the required read and write permissions on this database. The example username is not created by the schema script.

In Eclipse, open **Servers**, double-click Tomcat, select **Open launch configuration → Environment**, add the three variables, apply the changes and restart the server. Keep credentials out of committed source files and shared launch configurations.

### 5. Create the first coordinator

Skip this step if a coordinator account already exists. The MySQL account and the GearVault sign-in account serve different purposes.

1. Open [GenerateAdminPassword.java](src/main/java/com/utility/GenerateAdminPassword.java) in Eclipse.
2. Select **Run As → Java Application**. Enter a unique password in the local console. Use at least 12 characters and no more than 72 UTF-8 bytes.
3. Copy the complete BCrypt hash printed by the program.
4. In your local SQL editor, replace the hash placeholder below before running the insert. Keep the single quotes around the hash.

```sql
USE university_equipment_tracker_2;

INSERT INTO users
    (full_name, email, password_hash, role, club_id, active, must_change_password)
VALUES
    ('Campus Coordinator', 'coordinator@example.com',
     'REPLACE_WITH_GENERATED_BCRYPT_HASH', 'COORDINATOR', NULL, 1, 1);
```

Select **Coordinator** at sign-in. Enter `coordinator@example.com` and the original password you typed in Eclipse. The first sign-in prompts you to choose a new password.

### 6. Run the application

Right-click the project and select **Run As → Run on Server**. Choose Tomcat 11, add the project and finish the wizard.

- With Tomcat on port 8080, open [GearVault on localhost](http://localhost:8080/UniversityEquipmentTracker02/).
- With the demo configuration on port 8998, open [GearVault on port 8998](http://localhost:8998/UniversityEquipmentTracker02/).

If your configuration differs, use the HTTP port from Eclipse’s **Servers** view and the context root from **Project Properties → Web Project Settings**.

### 7. Add the first equipment and clubs

1. Sign in as coordinator and create the clubs **Dhwani** and **LEO**.
2. Open **Club Organizers** and create one account per club using distinct email addresses.
3. Open **Equipment Inventory** and add `MIC-01` and `MIC-02` under **Microphones**.
4. Sign in as each organiser and change the temporary password. Use separate browser profiles to keep active sessions independent.
5. Follow the [booking example](#booking-example) using a future date.

## Main application routes

All paths below are relative to the deployed context root. These routes serve pages and form submissions.

| Role | Route | Purpose |
| --- | --- | --- |
| Public | `/` and `/LoginController` | Display the login page and submit credentials |
| Coordinator | `/admin/dashboard` | View stock, approvals and returns |
| Coordinator | `/admin/equipment` | Manage inventory |
| Coordinator | `/admin/clubs` and `/admin/organizers` | Manage clubs and accounts |
| Coordinator | `/admin/requests` | Review club requisitions |
| Coordinator | `/admin/requests/issue` | Record a handover |
| Coordinator | `/admin/returns` | View the issue desk and record returns |
| Organiser | `/organizer/dashboard` | View the club dashboard |
| Organiser | `/organizer/equipment` | Browse stock and check time slots |
| Organiser | `/organizer/requests` | Create, view, modify or cancel eligible requests |
| Signed-in users | `/change-password` and `/logout` | Manage credentials and end the session |

## Authentication and access control

- Passwords are checked with BCrypt. New organiser accounts and password resets require a password change.
- Protected routes check the signed-in role and account status. An inactive club cannot sign in through an organiser account.
- Protected POST requests require a session CSRF token.
- The web descriptor sets a 30-minute inactivity timeout and HTTP-only session cookies.
- Login throttling is stored in the running application’s memory. It resets when the application restarts.

## Verification

Use disposable data for these manual checks.

| Scenario | Expected result |
| --- | --- |
| Approve overlapping requests for the same asset from two coordinator sessions | Only one overlapping reservation is approved. The other request remains pending with a conflict. |
| Book an asset from 4 to 6 PM and again from 6 to 7 PM | Both reservations can be approved if no other booking overlaps. |
| Try to issue an asset that another club still holds | Handover is blocked until the open checkout is returned. |
| Switch a conflicted pending request to a free asset | The conflict flag clears and the request remains pending for review. |
| Return a damaged asset | The return is recorded and the asset enters maintenance. |
| Open a coordinator route while signed in as an organiser | Access is denied. |
| Scroll through Club Requisitions and move the pointer between cards | The highlight follows the pointer without shifting the table or sidebar. |

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Eclipse reports missing JSTL libraries | Remove machine-specific JAR paths and verify both JSTL files under `WEB-INF/lib`. |
| Jakarta Servlet classes are missing or duplicated | Select the correct targeted Tomcat runtime and remove duplicate Servlet API JARs. |
| Dashboard statistics fail to load | Read the first SQL exception in the Tomcat console. Check the schema name, table columns, account permissions and Tomcat environment variables. |
| The login page returns 404 | Confirm the project is published to Tomcat and the URL uses the configured context root and port. |
| The first coordinator cannot sign in | Verify the selected role, the active flag and the complete BCrypt hash in `users`. |
| A CSS or JavaScript update does not appear | Edit `assets/css/` and `assets/js/` directly under `src/main/webapp/`, republish the project and hard-refresh the page. |

## Author

**Konda Bhanu Teja**  
B.Tech in Computer Science and Engineering, Artificial Intelligence and Machine Learning  
VIT-AP University
