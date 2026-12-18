# Prueba Técnica New Intech
### Sistema de votaciones - API RESTful

API REST en Java y Spring Boot con PostgreSQL para manejar votantes, candidatos, emisión de voto único y estadísticas de votación. También trae validación cruzada para que un votante no pueda ser candidato (ni al revés), filtros con paginación, autenticación JWT y Swagger.

## Qué se usó

- **Java 21** (compilado y probado con JDK 25 LTS)
- **Spring Boot 3.5.16** (Web, Data JPA, Validation, Security, Actuator)
- **PostgreSQL 16** + **Flyway** para las migraciones
- **JWT (`jjwt` 0.12.6)** y BCrypt para la autenticación stateless
- **Swagger UI / OpenAPI 3** (`springdoc-openapi` 2.8.17)
- **JUnit 5, Mockito, MockMvc** y H2 en modo `PostgreSQL` para los tests

## Cómo está organizado

```text
├── docs/
│   ├── Voting-System.postman_collection.json
│   └── statistics-capture.svg
├── src/
│   ├── main/
│   │   ├── java/com/voting/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── exception/
│   │   │   ├── model/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   └── resources/
│   │       ├── db/migration/V1__init_schema.sql
│   │       ├── application.yml
│   │       └── application-local.yml
│   └── test/
│       ├── java/com/voting/
│       └── resources/application-test.yml
├── docker-compose.yml
├── Dockerfile
├── .env.example
└── pom.xml
```

### Algunas decisiones que tomé

- **Evitar doble voto incluso con peticiones al tiempo:** en `POST /votes` bloqueo las filas de `Voter` y `Candidate` (`PESSIMISTIC_WRITE`) dentro de la transacción, reviso `has_voted` y además `votes.voter_id` tiene `UNIQUE` en PostgreSQL. En esa misma transacción se marca `has_voted = true` y se suma el voto al candidato.
- **Cruce votante / candidato:** como `Candidate` no tiene email ni cédula en el modelo del enunciado, comparo por nombre (sin importar mayúsculas/minúsculas) al registrar votantes o candidatos y devuelvo `409 Conflict` si ya existe en el otro lado.
- **No romper votos ya emitidos:** si intentas hacer `DELETE` a un votante que ya votó o a un candidato que ya tiene votos, responde `409 Conflict`.
- **Errores claros:** el `@RestControllerAdvice` unifica las respuestas `400`, `401`, `403`, `404`, `409` y `500` en un JSON (`ApiError`) con el detalle por campo cuando falla alguna validación.

## Qué necesitas para correrlo

- **Java 21 o superior** (el proyecto ya trae `mvnw` y `mvnw.cmd`, no hace falta tener Maven instalado).
- **Docker y Docker Compose**, o un **PostgreSQL 16** corriendo en local.

## Cómo levantarlo en local

### Con Docker Compose (API + PostgreSQL 16)

1. Copia `.env.example` a `.env` y pon tus valores para `DB_PASSWORD` y `JWT_SECRET` (mínimo 32 bytes). Si quieres que cree un usuario admin al iniciar, llena también `ADMIN_USERNAME` y `ADMIN_PASSWORD`:
   ```bash
   cp .env.example .env
   ```
2. Levanta todo:
   ```bash
   docker compose up --build
   ```

La API queda en `http://localhost:8080` y PostgreSQL en `localhost:5432`.

### Con PostgreSQL local usando Maven Wrapper

1. Crea la base de datos y el usuario en Postgres:
   ```sql
   CREATE DATABASE voting_db;
   CREATE USER voting_user WITH PASSWORD 'TU_PASSWORD_SEGURO';
   GRANT ALL PRIVILEGES ON DATABASE voting_db TO voting_user;
   ```
2. Pasa `DB_PASSWORD` y `JWT_SECRET` (mínimo 32 bytes; puedes guiarte con `.env.example`) y arranca la app:
   - **Windows (PowerShell):**
     ```powershell
     $env:DB_PASSWORD="TU_PASSWORD_SEGURO"
     $env:JWT_SECRET="TU_SECRETO_JWT_DE_AL_MENOS_32_BYTES"
     .\mvnw.cmd spring-boot:run
     ```
   - **Linux / macOS:**
     ```bash
     DB_PASSWORD="TU_PASSWORD_SEGURO" JWT_SECRET="TU_SECRETO_JWT_DE_AL_MENOS_32_BYTES" ./mvnw spring-boot:run
     ```

Flyway aplica `V1__init_schema.sql` solo al arrancar.

### Sin Postgres instalado (perfil `local`)

Si quieres probar la API rápido sin levantar PostgreSQL, está el perfil `local` (usa H2 en memoria en modo `PostgreSQL`):

- **Windows (PowerShell):**
  ```powershell
  $env:JWT_SECRET="TU_SECRETO_JWT_DE_AL_MENOS_32_BYTES"
  .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
  ```
- **Linux / macOS:**
  ```bash
  JWT_SECRET="TU_SECRETO_JWT_DE_AL_MENOS_32_BYTES" ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
  ```

### Correr los tests

```powershell
# Windows
.\mvnw.cmd test

# Linux / macOS
./mvnw test
```

## Swagger y Postman

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- **Colección de Postman:** [docs/Voting-System.postman_collection.json](docs/Voting-System.postman_collection.json) (tanto *Registrar usuario* como *Iniciar sesión* guardan el `jwt_token` automáticamente en las variables de la colección).

## Autenticación JWT

Las rutas de `/voters`, `/candidates` y `/votes` piden token Bearer en la cabecera `Authorization: Bearer <token>`.

Puedes crear un usuario con `POST /auth/register` o entrar con `POST /auth/login`. Si pasas `ADMIN_USERNAME` y `ADMIN_PASSWORD` por variables de entorno al iniciar, se crea ese usuario inicial automáticamente.

## Endpoints

| Recurso | Método | Ruta | Qué hace |
| :--- | :--- | :--- | :--- |
| Autenticación | `POST` | `/auth/register` | Crea un usuario y devuelve JWT |
| Autenticación | `POST` | `/auth/login` | Inicia sesión y devuelve JWT |
| Votantes | `POST` | `/voters` | Registra un votante nuevo |
| Votantes | `GET` | `/voters` | Lista votantes (filtros `name`, `email`, `has_voted` y `page`, `size`, `sort`) |
| Votantes | `GET` | `/voters/{id}` | Busca un votante por ID |
| Votantes | `DELETE` | `/voters/{id}` | Elimina un votante por ID |
| Candidatos | `POST` | `/candidates` | Registra un candidato nuevo |
| Candidatos | `GET` | `/candidates` | Lista candidatos (filtros `name`, `party` y `page`, `size`, `sort`) |
| Candidatos | `GET` | `/candidates/{id}` | Busca un candidato por ID |
| Candidatos | `DELETE` | `/candidates/{id}` | Elimina un candidato por ID |
| Votos | `POST` | `/votes` | Emite un voto (`voter_id`, `candidate_id`) |
| Votos | `GET` | `/votes` | Lista todos los votos emitidos |
| Votos | `GET` | `/votes/statistics` | Muestra las estadísticas de votación |

## Ejemplos con `curl`

### 1. Registrar usuario (o hacer login) y guardar el token

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"operador1","password":"TuPasswordSeguro123"}' | jq -r '.token')
```

En PowerShell:
```powershell
$TOKEN = (Invoke-RestMethod -Method Post -Uri "http://localhost:8080/auth/login" -ContentType "application/json" -Body '{"username":"operador1","password":"TuPasswordSeguro123"}').token
```

### 2. Registrar candidatos

```bash
curl -X POST http://localhost:8080/candidates \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Laura Mendoza","party":"Alianza Digital"}'

curl -X POST http://localhost:8080/candidates \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Carlos Paredes","party":"Frente Civico"}'

curl -X POST http://localhost:8080/candidates \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Elena Vargas","party":"Movimiento Verde"}'
```

### 3. Registrar un votante

```bash
curl -X POST http://localhost:8080/voters \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Ana Torres","email":"ana.torres@example.com"}'
```

### 4. Listar con filtros y paginación

```bash
curl "http://localhost:8080/voters?has_voted=false&page=0&size=10&sort=id,asc" \
  -H "Authorization: Bearer $TOKEN"

curl "http://localhost:8080/candidates?party=Alianza&page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Emitir un voto y probar voto duplicado

```bash
# Voto válido -> 201 Created
curl -X POST http://localhost:8080/votes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"voter_id":1,"candidate_id":1}'

# Segundo intento del mismo votante -> 409 Conflict
curl -X POST http://localhost:8080/votes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"voter_id":1,"candidate_id":2}'
```

### 6. Consultar estadísticas

```bash
curl http://localhost:8080/votes/statistics \
  -H "Authorization: Bearer $TOKEN"
```

## Captura de las estadísticas generadas

Respuesta real de `GET /votes/statistics` después de registrar 3 candidatos y emitir 5 votos válidos (y validar el `409 Conflict` cuando un votante intenta votar dos veces):

![Estadísticas de votación](docs/statistics-capture.svg)

```json
{
  "total_voters_who_voted": 5,
  "total_votes": 5,
  "candidates": [
    {
      "candidate_id": 1,
      "name": "Laura Mendoza",
      "party": "Alianza Digital",
      "votes": 3,
      "percentage": 60.0
    },
    {
      "candidate_id": 2,
      "name": "Carlos Paredes",
      "party": "Frente Civico",
      "votes": 1,
      "percentage": 20.0
    },
    {
      "candidate_id": 3,
      "name": "Elena Vargas",
      "party": "Movimiento Verde",
      "votes": 1,
      "percentage": 20.0
    }
  ]
}
```
