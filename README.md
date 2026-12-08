# Java Traffic Lights

This is a converted ComSci project from Java FX to Springboot (AI pair programming), now a browser-based traffic-intersection simulation built with Java 17 and Spring Boot. The Java server coordinates the traffic phases and serves the web interface; no desktop display or JavaFX installation is needed.

## Run in GitHub Codespaces

Open the repository in a Codespace and run:

```sh
mvn org.springframework.boot:spring-boot-maven-plugin:3.4.3:run
```

Codespaces forwards port `8080` and opens the app in a browser. If it does not
open automatically, select port `8080` in the **Ports** tab and choose **Open in
Browser**.

Run this command from the repository root (the directory containing `pom.xml`).
Using the plugin's full coordinates avoids Maven's `spring-boot` prefix lookup.

## Run locally

Install JDK 17 or newer and Maven 3.9 or newer, then run
`mvn org.springframework.boot:spring-boot-maven-plugin:3.4.3:run` from the
repository root and visit <http://localhost:8080>.

Run the test suite with:

```sh
mvn test
```

## Use the simulation

The page shows live N/S and E/W vehicle and pedestrian signals. Pedestrian buttons queue crossings for the next safe phase. Emergency buttons toggle an 
emergency vehicle request, which takes priority at the next phase transition. The server exposes the current state at `GET /api/state`.
