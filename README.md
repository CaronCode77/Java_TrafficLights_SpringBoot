# Java Traffic Lights

A browser-based simulation of a traffic intersection with north/south and
east/west traffic signals, pedestrian crossings, and emergency-vehicle phases.

## Current stack

- **Language:** Java 17
- **Web framework:** Spring Boot 3.4.3
- **Build tool:** Apache Maven 3.9+
- **Web UI:** Static HTML, CSS, and JavaScript served by Spring Boot
- **Testing:** JUnit 5 tests with Spring Boot Test

## Software architecture

The application is a Spring Boot web app. The static interface in
`src/main/resources/static/index.html` displays north/south and east/west
vehicle and pedestrian signals, a shared status area, and controls for
pedestrian and emergency requests. `TrafficLightController` provides the HTTP
API, while `TrafficLightService` keeps the simulation state in memory and
advances it on a 100-millisecond schedule.

Normal traffic phases alternate between north/south and east/west. Each
direction has a 7-second green phase followed by a 3-second yellow transition.
Pedestrian requests are queued and served in a 9-second crossing phase followed
by a 4-second yellow transition. Emergency requests take priority at the next
phase transition; the emergency phase flashes the active direction's yellow
and blue lights and the opposing direction's red and blue lights every
500 milliseconds. The emergency phase continues until its request is toggled
off.

Synchronized service methods protect phase transitions and state access.
Simulation state is held in memory and resets when the application exits.

## Run locally

Requirements: JDK 17 or newer and Apache Maven 3.9 or newer.

Run the application from the repository root:

```sh
mvn org.springframework.boot:spring-boot-maven-plugin:3.4.3:run
```

Open <http://localhost:8080> in a browser.

To compile and package without running the application:

```sh
mvn package
```

Run the test suite with:

```sh
mvn test
```

## Run in GitHub Codespaces

The application serves its browser interface on port `8080`. Open the
repository in a Codespace and run the application using the command above.
Codespaces forwards port `8080` and opens the app in a browser. If it does not
open automatically, select port `8080` in the **Ports** tab and choose **Open
in Browser**.

## Application controls

| Control | Behavior |
|---|---|
| Request N/S crossing | Queue a north/south pedestrian crossing |
| Request E/W crossing | Queue an east/west pedestrian crossing |
| Toggle N/S emergency | Toggle the north/south emergency request on or off |
| Toggle E/W emergency | Toggle the east/west emergency request on or off |

Pedestrian requests are served during a safe crossing phase. Emergency
requests take priority at the next phase transition.

## API routes

| Method | Route | Behavior |
|---|---|---|
| `GET` | `/api/state` | Return the current simulation state |
| `POST` | `/api/pedestrians/{direction}` | Queue a pedestrian crossing (`ns` or `ew`) |
| `POST` | `/api/emergencies/{direction}/toggle` | Toggle an emergency request (`ns` or `ew`) |

Control routes return the updated simulation state. Invalid directions return
`400 Bad Request`.

## Commands

Run these commands from the repository root:

| Command | Purpose |
|---|---|
| `mvn org.springframework.boot:spring-boot-maven-plugin:3.4.3:run` | Run the web application |
| `mvn package` | Compile and package the application |
| `mvn test` | Run the automated tests |
