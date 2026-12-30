# ClaimIt

A location-based lost and found website with AI-assisted matching. MCA project.

| Folder | What is in it |
|---|---|
| `app` | The website: Java 21, Spring Boot, Thymeleaf |
| `evaluation` | The comparison of keyword search, matching by meaning, and RAG |
| `docs` | The synopsis, the diagrams and how the system works |
| `local` | MySQL and test email for your computer, and the safe places download |
| `deploy` | Everything to put it on a server with HTTPS |

## Run it the easy way

You need Java 21. No MySQL, Docker or Ollama is needed for this. Gradle comes with the repo.

In a terminal, in this folder:

```bash
./gradlew bootRun --args='--spring.profiles.active=demo'
```

Then open <http://localhost:8080>. On Windows, use `gradlew.bat` instead of `./gradlew`.

To use IntelliJ IDEA instead:

1. Choose **File > Open** and pick this folder. If it asks, open it as a **Gradle** project.
2. Open `app/src/main/java/com/claimit/ClaimitApplication.java` and choose **Modify Run Configuration**.
3. Set **Active profiles** to `demo` and the working directory to this folder, then run it. If there is no field for profiles, add the environment variable `SPRING_PROFILES_ACTIVE=demo`.

To see the whole flow, sign up as two people in two different browsers. Report a found item as one and a lost item as the other, close to each other on the map.

## Run it with MySQL and email

1. Copy `local/.env.example` to `local/.env` and choose your passwords.
2. Run `docker compose -f local/compose.yaml up -d`.
3. In the run configuration, remove the `demo` profile and add these environment variables:
   - `CLAIMIT_DB_PASSWORD`: the same value as in `local/.env`
   - `SPRING_MAIL_HOST=localhost` and `SPRING_MAIL_PORT=1025`
4. Run the app. Read the emails it sends at <http://localhost:8025>.

## Turn on the AI check

1. Install [Ollama](https://ollama.com) and run `ollama pull llama3.2`.
2. Keep Ollama open and start the app.

Without Ollama the app still works and matches by similarity alone. The other AI model is inside the app and needs no setup.

## Show nearby safe places

Run `bash local/fetch-safe-places.sh` once. It downloads police stations, post offices and similar places within 15 km of
Udupi from OpenStreetMap. For another area, add its latitude, longitude and distance in km.

## Tests

Run `./gradlew test`, or right-click `app/src/test/java` in IntelliJ and choose **Run All Tests**. They need no database, Docker or AI.

## If the libraries do not download

Gradle needs `services.gradle.org` once, for Gradle itself, and `repo.maven.apache.org` for the libraries. If your company has its own library
server, ask a colleague for its address and put this in `~/.gradle/init.gradle`, not in this repo:

```groovy
settingsEvaluated { settings ->
    [settings.pluginManagement.repositories, settings.dependencyResolutionManagement.repositories].each { list ->
        list.clear()
        list.maven { url = 'https://ADDRESS-OF-YOUR-COMPANY-SERVER' }
    }
}
```

## Good to know

- Password reset needs email. On your computer, use Mailpit as described above.
- `docs/how-it-works.md` explains the code. Read it before your viva.

Leaflet (BSD-2 licence) is included in `app`. Map data is from OpenStreetMap contributors.
