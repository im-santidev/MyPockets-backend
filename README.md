# MyPockets-backend

REST API to manage personal finances: accounts, categories, and incomes, expenses, refunds and transfers in several currencies.

Built with Java 21, Spring Boot 4, PostgreSQL 18 and Maven.

## Requirements

- JDK 21
- Docker with Docker Compose

Maven is not needed: the project includes its wrapper. On Windows use `mvnw.cmd` instead of `./mvnw` if your terminal does not find it.

## Getting started

1. Copy `.env.example` to `.env` and fill it in. `.env` is never committed.

   | Variable | Use | Example |
   | --- | --- | --- |
   | `MP_PROFILE` | Spring profile, `local` or `test` | `local` |
   | `MP_CONTEXT_PATH` | Prefix of every URL. It can be empty | `/api` |
   | `MP_SERVER_PORT` | Port of the API | `8080` |
   | `MP_CORS_ALLOWED_ORIGINS` | Web origins allowed to call the API, separated by commas. It can be empty | `http://localhost:5173` |
   | `MP_DB_HOST` | Database host | `localhost` |
   | `MP_DB_PORT` | Database port on your computer | `5432` |
   | `MP_DB_NAME`, `MP_DB_USER`, `MP_DB_PASSWORD` | Database name and credentials. Docker creates them on the first start | |
   | `MP_JWT_SECRET` | Key that signs the tokens, at least 32 bytes | output of `openssl rand -base64 48` |

2. Start the database:

   ```sh
   docker compose up -d
   ```

3. Start the API. Hibernate creates the tables:

   ```sh
   ./mvnw spring-boot:run
   ```

4. Check that it works, adding your context path if you set one: `GET http://localhost:8080/app/version`.

## Using the API

Register with `POST /auth/register` and log in with `POST /auth/login`. Send the access token in every other request as `Authorization: Bearer <token>`. It lasts 15 minutes and is renewed with `POST /auth/refresh`.

| Header | Use | Default |
| --- | --- | --- |
| `Accept-Language` | Language of the error messages, `es` or `en` | `es` |
| `Time-Zone` | Time zone of the user, which decides what day today is | `America/Bogota` |

The `postman/` folder has one collection per module with examples of every endpoint. Import it, set `baseUrl` and run it in order.

## Reset the database

This deletes **all** the data. The tables are created again the next time the API starts:

```sh
docker compose down -v
docker compose up -d
```
