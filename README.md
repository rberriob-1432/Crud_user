# CRUD de Usuarios — Spring Boot 3 (Java 21) + React + TypeScript + PostgreSQL

Aplicación full stack de gestión de usuarios con arquitectura por capas en el backend y frontend React organizado por features.

## Estructura del proyecto

```
crud-usuarios/
├── docker-compose.yml          # PostgreSQL 18 en el puerto 5434
├── backend/                    # Spring Boot 3.5 + Java 21 + Maven
│   └── src/main/java/com/example/users/
│       ├── controller/         # UserController (capa REST)
│       ├── service/            # UserService (reglas de negocio + transacciones)
│       ├── repository/         # UserRepository (Spring Data JPA)
│       ├── domain/             # User (entidad JPA)
│       ├── dto/                # UserRequest, UserUpdateRequest, UserResponse (records)
│       ├── mapper/             # UserMapper (DTO <-> entidad)
│       ├── exception/          # Excepciones de negocio + GlobalExceptionHandler
│       └── config/             # PasswordEncoder (BCrypt) + CORS
└── frontend/                   # React 19 + TypeScript + Vite
    └── src/
        ├── api/                # httpClient + usersApi
        ├── types/              # Tipos TS del contrato
        ├── hooks/              # useUsers (estado + acciones CRUD)
        ├── components/         # UserTable, UserForm, ConfirmDialog
        └── pages/              # UsersPage, UserDetailPage
```

## Requisitos

- Java 21 y Maven 3.9+
- Docker (para PostgreSQL) o una instancia propia de PostgreSQL
- Node.js 20+ y npm

## Puesta en marcha

### 1. Base de datos

```bash
docker compose up -d
```

Esto levanta PostgreSQL en `localhost:5434` con base `usersdb`, usuario `users` y contraseña `users`.
Al arrancar el backend, **Flyway** crea la tabla `users` automáticamente (`V1__create_users_table.sql`).

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

- API: `http://localhost:8090/api/v1/users`
- Configuración en `src/main/resources/application.yml` (sobrescribible con variables de entorno `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`).

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

- Aplicación: `http://localhost:5173`
- Vite hace proxy de `/api` hacia `http://localhost:8090` (ver `vite.config.ts`), por lo que no hay problemas de CORS en desarrollo.

## Endpoints

| Método   | Ruta                   | Descripción                | Respuestas                          |
|----------|------------------------|----------------------------|-------------------------------------|
| `POST`   | `/api/v1/users`        | Crear usuario              | `201` + `Location` + `UserResponse` |
| `GET`    | `/api/v1/users`        | Listar todos los usuarios  | `200` + `UserResponse[]`            |
| `GET`    | `/api/v1/users/{id}`   | Consultar usuario por ID   | `200` + `UserResponse`              |
| `PUT`    | `/api/v1/users/{id}`   | Actualizar usuario         | `200` + `UserResponse`              |
| `DELETE` | `/api/v1/users/{id}`   | Eliminar usuario           | `204 No Content`                    |

### Ejemplos con `curl`

```bash
# Crear
curl -X POST http://localhost:8090/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ana Pérez","email":"ana@example.com","password":"secret123"}'

# Listar
curl http://localhost:8090/api/v1/users

# Consultar por ID
curl http://localhost:8090/api/v1/users/1

# Actualizar (password opcional: si se omite o va vacío, se conserva)
curl -X PUT http://localhost:8090/api/v1/users/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ana Nueva","email":"ana.nueva@example.com"}'

# Eliminar
curl -X DELETE http://localhost:8090/api/v1/users/1
```

## Validaciones y errores

- **Entrada (`UserRequest`)**: `name` obligatorio (máx. 100), `email` obligatorio y con formato válido (máx. 150), `password` obligatoria (8–72 caracteres, límite de BCrypt).
- **Entrada (`UserUpdateRequest`)**: mismos campos; `password` es opcional.
- **Negocio**: email único (se normaliza a minúsculas y sin espacios); el email duplicado devuelve `409`.
- **Contraseña**: nunca se devuelve en la respuesta; se almacena hasheada con BCrypt (`password_hash`).
- **Errores**: respuestas `application/problem+json` (RFC 7807) con `title`, `detail`, `status`, `timestamp` y, en errores de validación, un mapa `errors` campo → mensaje.

| Código | Situación                                  |
|--------|--------------------------------------------|
| `400`  | Datos inválidos o JSON mal formado         |
| `404`  | Usuario inexistente                        |
| `409`  | Email ya registrado / conflicto de datos   |
| `500`  | Error inesperado                           |

## Tests

```bash
cd backend
mvn test
```

- `UserServiceTest`: tests unitarios con Mockito (creación, email duplicado, consultas, actualización, borrado, 404).
- `UserControllerTest`: tests de la capa web con `@WebMvcTest` + `MockMvc` (códigos HTTP, validación, errores, cabecera `Location`).

## Compilación de producción

```bash
# Backend
cd backend && mvn clean package
java -jar target/users-crud-1.0.0.jar

# Frontend
cd frontend && npm run build
# Servir dist/ con el servidor estático que prefieras y configurar VITE_API_URL
# o un proxy hacia el backend.
```
