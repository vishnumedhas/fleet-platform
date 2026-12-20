# Fleet Event Platform

Ingests device events, detects incidents, notifies operators, and shows it all live.

## Stack
Spring Boot 4, MySQL 8, Flyway, React (Vite), Node.js simulator, Docker Compose.

## Run locally
Prerequisites: JDK 17+, Docker Desktop, Node 18+.

Windows: PowerShell must be on PATH (the Maven wrapper `mvnw.cmd` uses it).
The dashboard must run on port 5173. Stop any other dev server using that port,
otherwise the backend rejects its requests (CORS).

1. Start MySQL (from the repo root): `docker compose up -d`
   MySQL listens on host port **3307**. Wait until `docker ps` shows (healthy).
2. Create the test database (needed only for tests):
   `docker exec -it fleet-mysql mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS fleet_test;"`
3. Start the backend (port 8080):
   ```
   cd backend\platform
   mvnw.cmd spring-boot:run
   ```
4. Start the frontend in a new terminal:
   ```
   cd frontend
   npm install
   npm run dev
   ```
   Open http://localhost:5173
5. Create two rules (a fresh database has none). Open a new terminal and run these
   two commands (Windows Command Prompt syntax):
   ```
   curl -X POST http://localhost:8080/api/rules -H "Content-Type: application/json" -d "{\"name\":\"High temperature\",\"type\":\"THRESHOLD\",\"eventType\":\"temperature\",\"fieldName\":\"temperature\",\"operator\":\"GT\",\"threshold\":80,\"severity\":\"HIGH\",\"operatorName\":\"Ravi\"}"
   curl -X POST http://localhost:8080/api/rules -H "Content-Type: application/json" -d "{\"name\":\"Device silent\",\"type\":\"HEARTBEAT_MISSING\",\"durationSec\":60,\"severity\":\"CRITICAL\",\"operatorName\":\"Anita\"}"
   ```
   You can also create rules on the dashboard's Rules page.
6. Run the simulator in a new terminal:
   ```
   cd simulator
   node simulator.js --devices 5 --rate 2 --offline-after 30 --offline-for 90 --dup-rate 0.2 --bad-rate 0.1
   ```
   The simulator registers its own devices on first run and saves their API keys to
   `simulator/keys.json` (not committed).

## Simulator options
| Flag | Default | Meaning |
|---|---|---|
| `--devices` | 3 | Number of simulated devices |
| `--rate` | 1 | Events per second, per device |
| `--prefix` | sim | Device id prefix (sim-1, sim-2, ...) |
| `--offline-after` | 0 | Seconds until sim-1 goes offline (0 = never) |
| `--offline-for` | 90 | How long it stays offline, in seconds |
| `--dup-rate` | 0 | Chance a batch also contains old duplicates |
| `--bad-rate` | 0 | Chance an event is malformed |

While offline, the device buffers events. On reconnect it replays them in a burst.

## How to evaluate
1. Start everything and open the dashboard.
2. Run the simulator command above and watch events and incidents appear live.
3. After 30 seconds sim-1 goes offline, then reconnects and replays a burst containing
   duplicates and malformed events.
4. Watch the incident count increase instead of duplicate incidents appearing.
5. Check the logs and the `rule_evaluations` table to see why each incident was or wasn't created.

Failure demo: `POST /api/admin/webhook-failing?value=true` simulates a notification outage.
Retries and FAILED states show on the dashboard. Set it back to `false` to recover.

## Tests
Run from `backend\platform` (needs MySQL running and the `fleet_test` database from step 2):
```
mvnw.cmd test
```
Covers duplicates, malformed events, incident dedupe, lease recovery,
notification retry, and backpressure (7 tests).

## Screenshots
![Dashboard with incidents and replay](docs/dashboard.png)
![JUnit 7/7](docs/junit.png)

See ARCHITECTURE.md for design, guarantees, trade-offs and limitations.