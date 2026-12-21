# CrowdClock

CrowdClock is an independent Java full-stack student project with a campus event dashboard inspired by SR University's public campus context. It is not an official SR University service. It tracks aggregate people counts, venue capacity, queues, and estimated wait times.

## What it does

- Monitors multiple events, each with its own zones and crowd history.
- Stores campus event category, organizing SRU school/team, venue, date, start/end time, and expected attendance; event details can be edited from the dashboard.
- Shows whether the selected event is upcoming, live, or completed, plus progress toward its expected attendance.
- Includes SRU school and venue suggestions, including SRiX Auditorium, with support for custom campus locations.
- Shows people inside, total capacity, occupancy, queued people, and a queue-weighted average wait.
- Lets an operator add zones and update the latest people, queue, and wait-time counts.
- Raises alerts when a zone reaches 80% capacity or an active queue reaches a 20-minute wait. Capacity at 100% or above is critical.
- Charts recent crowd snapshots and exports the selected event's current zone report to CSV.
- Refreshes the dashboard every 20 seconds and stores event data in a local H2 database.
- The event and crowd dashboard is public and read-only. Event operators must sign in to create, edit, or delete events and zones, update counts, or export reports.

The first launch creates sample workspaces for an Innovation & Research Expo and a Campus Cultural Evening. School names and campus address follow SR University's public website; sample crowd figures and some campus zone names are demonstration data. Counts are manually entered by operators. Do not record names, student IDs, or other personal information. This prototype does not replace approved event permissions, occupancy limits, emergency procedures, or campus safety staff; sensor integrations and operator accounts are not included.

SRU reference pages: [About SR University](https://sru.edu.in/about/), [Schools](https://sru.edu.in/schools/schools.php), [SRiX Auditorium](https://sru.edu.in/acm/), [Code of Conduct](https://sru.edu.in/code_of_conduct.php), and [Privacy Policy](https://www.sru.edu.in/sruadmissions/Login/privacy). These links provide context and are not an endorsement or approval of this student project.

## Stack

- Java 25 and Spring Boot 4.2.0
- Spring MVC REST API and Thymeleaf page delivery
- Spring Data JPA and file-backed H2 database
- HTML, CSS, and JavaScript frontend served by the Java application
- Maven Wrapper for builds, so Maven does not need to be installed globally

## Run locally

You need Java 27 or newer compatible with the selected Spring Boot release, plus internet access on the first run so the Maven Wrapper can download Maven and project dependencies.

On Windows Command Prompt, first change to the CrowdClock project folder, then run the wrapper:

```cmd
cd /d "C:\Users\hp\Documents\Codex\2026-12-15\do\outputs\crowdclock"
mvnw.cmd spring-boot:run
```

In PowerShell:

```powershell
Set-Location "C:\Users\hp\Documents\Codex\2026-12-15\do\outputs\crowdclock"
.\mvnw.cmd spring-boot:run
```

On macOS or Linux:

```sh
./mvnw spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Sign in locally with `operator` / `local-crowdclock`. CrowdClock stores its database in `./data/crowdclock`; the folder is created automatically. Use **Export** to download a CSV snapshot for the selected event.

To build a runnable jar without executing tests:

```powershell
.\mvnw.cmd -DskipTests package
java -jar target/crowdclock-1.0.0.jar
```

## Public deployment

The Netlify build publishes only the HTML, CSS, and JavaScript frontend. The Spring Boot API runs as a Docker web service, and production data uses PostgreSQL. Configure the frontend API URL as the Netlify build variable `CROWD_API_BASE_URL`. Configure these Render variables before starting the backend: `SPRING_PROFILES_ACTIVE=production`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `CROWD_CLOCK_USER`, `CROWD_CLOCK_PASSWORD`, and `CROWD_CLOCK_ALLOWED_ORIGINS` (the exact Netlify site origin). Keep the production password out of source control.

Render's free web service sleeps after 15 minutes without traffic and may take about a minute to wake. Neon Free is $0/month within its quotas (including 1 GB database storage and 100 compute-hours per month); its database compute sleeps after five idle minutes. Review [Render free-tier limits](https://render.com/docs/free) and [Neon plan limits](https://neon.com/docs/introduction/plans) before using it for live event operations. Netlify's long-lived server runtime currently runs Node.js, so it cannot host this Spring Boot backend; see [Netlify Server's runtime requirements](https://docs.netlify.com/build/server/get-started/).

Event lists and crowd dashboards are publicly readable. Create, update, and delete operations and CSV exports require the shared operator account. Anyone with that account can change the same event workspaces, so keep its production password private and share it only with authorized event staff. Do not use this prototype as an official safety, emergency, or occupancy-control system.

## Main API

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/events` | List event workspaces |
| `POST` | `/api/events` | Create an event |
| `PUT` | `/api/events/{eventId}` | Update event category, school/team, venue, schedule, and attendance target |
| `DELETE` | `/api/events/{eventId}` | Delete an event and its zones/history |
| `GET` | `/api/events/{eventId}/dashboard` | Load summary, zones, alerts, and history |
| `POST` | `/api/events/{eventId}/zones` | Add a monitored zone |
| `PUT` | `/api/zones/{zoneId}` | Update occupancy, queue, and wait figures |
| `DELETE` | `/api/zones/{zoneId}` | Remove a zone |
| `GET` | `/api/events/{eventId}/export.csv` | Download current zone metrics |

## Operating assumptions

Crowd counts and wait estimates are operator-reported. The browser polls the Java API every 20 seconds, so updates appear on open public dashboards after the next refresh. Operator sign-in protects write operations and CSV export. This build does not include individual operator accounts, sensor input, or WebSocket push.\n