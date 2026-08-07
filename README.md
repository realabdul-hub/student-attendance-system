# Student Attendance System

A desktop Student Attendance Management System built with **JavaFX**, **FXML (Scene Builder)**, and **MySQL** using Maven.

## Features

- **Login / authentication** – SHA-256 salted password hashing, role-based access
- **User management** – create team accounts (ADMIN / TEACHER), reset passwords, delete users (with safeguards)
- **University branding** – Koforidua Technical University logo on the login page
- **Student management** – add, edit, delete, search students (with photo upload / camera capture), each with faculty, department, program and course
- **Attendance** – one-by-one marking: pick the course and date, then step through each student pressing **PRESENT / ABSENT / LATE** (auto-advances to the next student); a roster shows each student's status; single record per student per date; filter by faculty / department / program / course. You can also mark attendance **directly from the Students page**: select a student and press PRESENT / ABSENT / LATE for the chosen date and course (upserts today's record)
- **Reports & analytics** – daily attendance, per-course charts (bar + line), statistics cards, filtered by faculty / department / program / course
- **QR codes** – generate student QR codes and scan them (simulated camera scanner)
- **Export** – PDF (PDFBox), Excel (Apache POI), and CSV exports
- **Email** – notify students by email
- **Fingerprint & GPS** – simulated (demo) biometric and location capture. Fingerprint is a real press-and-hold interaction: enroll a print in **Settings → Fingerprint** (press and HOLD the scan button; releasing early fails the scan), then verify it at login or when marking attendance. Login/attendance only work once a fingerprint is enrolled and enabled.
- **Backup / restore** – CSV backup with restore, automatic export folders
- **Notifications & reminders** – reminder service with native notifications
- **Dark mode** – theme switching, persisted in `app.properties`
- **Splash screen** – animated startup splash

## Requirements

- Java 21+ (developed and tested with **Java 25.0.3**)
- Maven (the repo includes the `mvnw` wrapper, so a global Maven install is optional)
- MySQL Server 8.x running on `localhost:3306`

## Database setup

The app **auto-creates** the `student_attendance` schema and all tables on first run.

- Default MySQL credentials expected: user `root`, empty password, host `localhost`, port `3306`.
- If your credentials differ, change them on the **Settings** page inside the app (host / port / user / password).
- A `setup.sql` file is included if you prefer to provision MySQL manually.

### Default login

| Username | Password |
|----------|----------|
| `admin`  | `admin123` |

### Sharing one database across the group

Every install already stores its connection settings in
`%USERPROFILE%\.student-attendance\app.properties` (editable on the **Settings →
Database** page). To let all group members read and write the same data:

1. Create one **shared MySQL server** – the easiest is a free hosted MySQL
   (e.g. freesqldatabase.com or db4free.net). The host emails you the host name,
   port, database name, user and password.
2. On **each member's machine**, open the app and go to **Settings → Database**,
   enter the shared host / port / database / user / password, tick **Use SSL** if
   the host requires it, then **Save & Reconnect**. The schema and default
   `admin / admin123` account are created automatically on first connect, so the
   first person to connect seeds everything and everyone else sees the same data.
3. For a locally-hosted MySQL over the network instead, set the host to the
   server PC's IP and make sure MySQL listens on the network (bind-address) and
   port 3306 is open in its firewall.

## Run

Set `JAVA_HOME` if needed, then:

```
mvnw.cmd javafx:run
```

(On Linux/macOS: `./mvnw javafx:run`)

### "JavaFX runtime components are missing" error?

This happens only when an IDE (or `java`) launches `MainApplication` directly
instead of `Launcher`. The app must always be started through the **`Launcher`**
class, which launches JavaFX safely from the classpath:

- IntelliJ: use the bundled **Run Student Attendance** run configuration
  (`.idea/runConfigurations/Launcher.run.xml`, targets `com.example.demo1.Launcher`).
- Command line: `mvnw.cmd javafx:run`, or run the packaged
  `StudentAttendanceSystem.exe` from the distribution zip.
- Never run `com.example.demo1.MainApplication` directly.

## Test

```
mvnw.cmd test
```

The test suite covers password hashing/validation, CSV/Excel/PDF export, QR code generation, backup/restore round-trips, date utilities, settings persistence, and FXML view loading. A `DaoIntegrationTest` suite additionally runs end-to-end against a live MySQL server (using an isolated `student_attendance_test` database, auto-skipped when MySQL is unreachable); point it at other credentials with `-Dtest.mysql.host=... -Dtest.mysql.port=... -Dtest.mysql.user=... -Dtest.mysql.password=...`.

## Package

```
mvnw.cmd clean package
```

This compiles the app and runs the full test suite, producing
`target/demo1-1.0-SNAPSHOT.jar` plus a `target/lib/` folder with all runtime
dependencies. The JAR is not run directly with `java -jar` because JavaFX is
distributed as modules that must be resolved at launch. Always run the
application with:

```
mvnw.cmd javafx:run
```

## Distribution (for group work)

The repo includes a **self-contained Windows build** so every group member gets
the exact same application, with no Maven or JavaFX setup needed. It bundles a
Java runtime (JDK 25) and all libraries.

- Pre-built zip: `target/dist/StudentAttendanceSystem-1.0.0-win.zip` (extract and
  run `StudentAttendanceSystem\StudentAttendanceSystem.exe`).
- Target machines only need **MySQL** running (or a shared hosted MySQL – see
  "Sharing one database across the group" above); the app auto-creates the schema
  and reads its settings from `%USERPROFILE%\.student-attendance\app.properties`
  (set credentials on the Settings page if they differ from `root`/empty).

To rebuild the distribution:

1. `mvnw.cmd clean package` (builds the jar and copies dependencies to `target/lib`)
2. Copy `target/demo1-1.0-SNAPSHOT.jar` and every jar in `target/lib` into one flat
   folder (e.g. `target/jpackage-input`).
3. Run the bundled `jpackage` from the JDK (`bin\jpackage.exe`):

```
"C:\Program Files\Java\jdk-25.0.3\bin\jpackage.exe" --type app-image ^
  --name "StudentAttendanceSystem" --app-version "1.0.0" ^
  --vendor "Koforidua Technical University" ^
  --input "target\jpackage-input" --main-jar "demo1-1.0-SNAPSHOT.jar" ^
  --main-class "com.example.demo1.Launcher" --dest "target\dist" ^
  --java-options "-Dfile.encoding=UTF-8" --java-options "--enable-native-access=ALL-UNNAMED"
```

4. Zip `target/dist/StudentAttendanceSystem` to share with the group.

## Project layout

```
src/main/java/com/example/demo1/
  Launcher.java          entry point
  MainApplication.java   app + scene/theme handling
  Settings.java          persisted configuration (app.properties)
  Session.java           current logged-in user
  db/                    DBConnection + DAOs (Student, Attendance, User)
  model/                 Student, Attendance, User
  util/                  Password, QR, PDF, Excel, CSV, Email, Backup, Toast,
                         Validator, Date, Image, Reminder, Notification,
                         Fingerprint, Location
  controller/            one controller per FXML view
src/main/resources/com/example/demo1/
  fxml/                  Scene Builder view files
  css/                   app.css (light) and dark.css
  images/                university logo
src/test/java/           unit + FXML smoke tests
```

## Application data folders

Created under `%USERPROFILE%\.student-attendance`:

- `photos/` – student photo uploads / camera captures
- `exports/` – exported PDF / Excel / CSV files
- `backups/` – database backups
- `app.properties` – saved settings and theme preference

## Notes

- If MySQL is not running, the app still opens: the splash shows a warning, and you can (re)configure the connection on the Settings page.
- Hardware-dependent features (fingerprint scanner, GPS, camera) are **simulated** for demo purposes.
