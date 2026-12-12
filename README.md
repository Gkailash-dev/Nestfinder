# Nestfinder
# NestFinder

NestFinder is a Spring Boot REST backend for a rental-property listing app ("find a rental house"). Property owners submit listings (with a photo uploaded to Cloudinary), visitors can browse and search them, and users sign in with a username/password or Google OAuth2. Admins can list and delete users and properties. It serves a separate single-page frontend (hosted on Vercel, per the CORS and redirect URLs in the code).

> Documentation derived from the code in this repository only. Items marked **TODO: confirm** could not be verified from the repo.

## Features

- Browse all property listings (`/all`) and keyword search across listing fields (`/search`)
- Per-type counts for the home page (`/counts`: house, parking, shop)
- Add a listing with owner details, rent, description and one image (uploaded to Cloudinary)
- User registration (username, email, password hashed with BCrypt) and form login returning JSON
- Google OAuth2 login; first-time Google users are auto-created
- Role-based access (`ADMIN`, `USER`) with JSON 401 responses instead of redirects
- Admin endpoints to list/delete users and delete properties

## Tech stack

| Area | Technology (from `pom.xml`) |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.0.2 (`spring-boot-starter-webmvc`, `-security`, `-oauth2-client`, `-data-mongodb`) |
| Database | MongoDB (Atlas-style `mongodb+srv` connection; see MongoConfig) |
| Image storage | Cloudinary (`cloudinary-http44` 1.29.0) |
| Build | Maven (wrapper `mvnw` included) |
| Boilerplate | Lombok |
| Tests | `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-mongodb-test` (JUnit 5) |
| Frontend | Not in this repo (separate app on Vercel; **TODO: confirm** repo/tech) |

## Architecture / folder structure

```
src/main/java/com/example/demo/
├── HouseApplication.java            # Spring Boot entry point
├── WebSecurityConfigration.java     # Security filter chain, form login, OAuth2, CORS, BCrypt bean
├── CoustomOauth2Successhandler.java # Creates/loads user after Google login, redirects to frontend
├── CustomUserDetailServices.java    # Loads users by username for form login
├── CustomUserDetails.java           # UserDetails adapter over Usermodel
├── Controller/                      # REST controllers (HTTP layer)
├── Service/                         # Business logic + Mongo config
├── Repo/                            # Spring Data MongoDB repositories
├── model/                           # Mongo documents (Housedata, Usermodel)
└── cloud/                           # Cloudinary config and upload service
src/main/resources/application.properties
src/test/java/.../HouseApplicationTests.java
Dockerfile, pom.xml, mvnw / mvnw.cmd
```

| Package | Purpose |
|---|---|
| `Controller` | `Controlleraddhouse` (add listing), `ShowingController` (list/search/counts/admin user list), `UserDatacontroller` (register, who-am-I), `DeleteData` (admin deletes) |
| `Service` | `Houseservice`, `ShowingService`, `UserDataservice`, `DeleteService`; `MongoConfig` (Mongo client). `CorsConfig` in this folder has no `.java` extension and is not compiled. |
| `Repo` | `Houserepo` (regex search, count by type), `Userrepo` (find by username/email) |
| `model` | `Housedata` (collection `houses`), `Usermodel` (default collection name) |
| `cloud` | `CloudinaryConfig` (reads `cloudinary.*` properties), `CloudinaryService` (uploads into folder `product_images`) |

## Prerequisites

- JDK 17
- Maven 3.9+ (or use the included `./mvnw`)
- A MongoDB instance you control (**use a dev/test database, never production**; see warning below)
- A Cloudinary account (cloud name, API key, API secret)
- A Google OAuth2 client (client id and secret) if you need Google login
- Docker (optional, to build the image)

## Setup and run locally

> **Warning:** `MongoConfig` currently builds its own `MongoClient` from a hardcoded connection string and ignores `spring.data.mongodb.uri`. Running the app or the tests locally as-is will connect to that database. Do not run it until this is changed (see `CODE_REVIEW.md`, finding H1) or you have isolated it.

1. Clone the repository and `cd` into it.
2. Provide configuration through a local, git-ignored override rather than editing committed files, for example environment variables (Spring relaxed binding) with placeholder values:
   ```bash
   export PORT=8080
   export SPRING_DATA_MONGODB_URI='mongodb://localhost:27017/nestfinder_dev'
   export CLOUDINARY_CLOUD_NAME='<your-cloud-name>'
   export CLOUDINARY_API_KEY='<your-api-key>'
   export CLOUDINARY_API_SECRET='<your-api-secret>'
   export SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_ID='<google-client-id>'
   export SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_SECRET='<google-client-secret>'
   ```
   Note: the Mongo override only takes effect once `MongoConfig` stops hardcoding the URI (**TODO: confirm** after that fix).
3. Run: `./mvnw spring-boot:run`
4. The API listens on `http://localhost:${PORT:8080}`. The OAuth success redirect and CORS are hard-wired to the production frontend URL, so browser-based local testing needs code changes (see review).

## Environment variables / configuration

`application.properties` currently contains literal values for several keys (not `${...}` placeholders). Values are intentionally not reproduced here. Property keys that the app reads:

| Name / property key | Purpose | Required |
|---|---|---|
| `PORT` | HTTP port (`server.port=${PORT:8080}`) | Optional (default 8080) |
| `spring.data.mongodb.uri` | MongoDB URI (currently ignored in effect, see warning) | Required (intended) |
| `cloudinary.cloud-name` | Cloudinary account name | Required |
| `cloudinary.api-key` | Cloudinary API key | Required |
| `cloudinary.api-secret` | Cloudinary API secret | Required |
| `spring.security.oauth2.client.registration.google.client-id` | Google OAuth client id | Required for Google login |
| `spring.security.oauth2.client.registration.google.client-secret` | Google OAuth client secret | Required for Google login |
| `spring.security.oauth2.client.registration.google.scope` | OAuth scopes (`email,profile`) | Optional |
| `spring.servlet.multipart.max-file-size` / `max-request-size` | Upload limits (10MB / 10MB) | Optional |
| `server.servlet.session.cookie.same-site` / `.secure` | Session cookie flags (`None` / `true`) | Optional |
| `spring.config.location` | Present in properties file; purpose **TODO: confirm** | TODO: confirm |

No Spring profiles (`application-*.properties`) exist in the repo. No `.env` file is present.

## API endpoints

Auth column reflects `WebSecurityConfigration` as written.

| Method | Path | Purpose | Auth |
|---|---|---|---|
| GET | `/all` | List all properties | Public |
| GET | `/search?keyword=` | Case-insensitive regex search across listing text fields | Public |
| GET | `/counts` | Counts for `house`, `parking`, `shop` | Public |
| POST | `/add` | Create listing (multipart: ownerName, phoneNumber, email, propertyType, location, rent, description, imageUrls (file), advancePayment) | Public |
| POST | `/adduser` | Register user (form params: username, password, email); returns existing user if email exists | Public |
| GET | `/who` | Returns `{"who": "<username>"}` or `Guest` | Public |
| POST | `/login` | Form login (`username`, `password`); JSON result with role | Public |
| GET | `/oauth2/authorization/google` | Start Google login (Spring default path) | Public |
| GET | `/admin/getuser` | List all users | **Public (permitAll)**, see review H2 |
| DELETE | `/admin/delete/{id}` | Delete user by id | ADMIN |
| DELETE | `/admin/deletepro/{id}` | Delete property by id | ADMIN |
| GET | `/k` | Debug "hello" endpoint | Authenticated |

## Database overview

MongoDB, database name `MySpringProject` (set in `MongoConfig`).

**`houses`** (`Housedata`): `id`, `ownerName`, `phoneNumber`, `email`, `location`, `propertyType`, `rent` (Double), `description`, `imageUrls` (single Cloudinary URL string), `status` (never set by code), `advancePayment` (String).

**users** (`Usermodel`, default collection name): `id`, `username`, `email` (unique index), `role`, `password` (BCrypt hash; stored under the field name `Password`). Google users have no password.

Relationships: none. Listings are not linked to users (no owner id). Roles are plain strings; role format differs by sign-up path (`USER` vs `ROLE_USER`; see review). No migrations or seed scripts exist; how admin users are created is **TODO: confirm**.

## Testing

- Only `HouseApplicationTests.contextLoads()` exists (full-context smoke test).
- Command: `./mvnw test`. **Do not run it against production**: because of the hardcoded Mongo client, the context test would connect to that database. Isolate configuration first.

## Deployment overview

Evidence in the repo:
- `Dockerfile`: multi-stage; build stage `maven:3.9.4-eclipse-temurin-17` runs `mvn clean install -DskipTests`; runtime `eclipse-temurin:17-jre` runs `java -jar app.jar`, `EXPOSE 8080`.
- `server.port=${PORT:8080}` (suggests a PaaS that injects `PORT`).
- Frontend is on Vercel (`nestfinderfrontend.vercel.app` in CORS/redirect code); the session cookie is `SameSite=None; Secure` for cross-site use.
- No Azure DevOps/GitHub Actions pipeline files, App Service config, or IaC are in the repo. Actual backend host and CI/CD: **TODO: confirm**.

## Future improvements

See `CODE_REVIEW.md` for the full prioritised plan. Headlines: move secrets to environment/secret store and rotate them, protect `/admin/getuser` and `/add`, add DTOs and validation, pagination and indexes, global exception handling, real tests, and a CI pipeline.
