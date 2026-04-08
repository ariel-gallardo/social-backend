# Social Network — Backend

API backend de una red social con chat en tiempo real, amigos, historias y carga de imágenes a S3.

## Stack tecnológico

| Capa | Tecnología |
|------|------------|
| Framework | Spring Boot 3.4 |
| Lenguaje | Java 17 |
| API principal | Spring for GraphQL |
| API REST | Spring MVC (`/api/uploads`) |
| Tiempo real | WebSocket + STOMP |
| Seguridad | Spring Security + JWT |
| Base de datos | MySQL 8 (JPA / Hibernate + Flyway) |
| Almacenamiento | AWS S3 (imágenes) |
| Tests | JUnit 5 + Mockito |

---

## Requisitos

- Java 17+
- Maven (o usar el wrapper `./mvnw` incluido)
- MySQL corriendo en el puerto configurado (default: `3307`)
- (Opcional) Cuenta AWS con un bucket S3 para subida de imágenes

---

## Variables de entorno

Copiar `.env.example` a `.env` y completar los valores:

```bash
cp .env.example .env
# nano .env  → completar credenciales reales
```

| Variable | Descripción | Default |
|---|---|---|
| `JWT_SECRET_KEY` | Clave secreta HMAC para firmar JWT (hex, mín 32 bytes) | valor hardcodeado |
| `JWT_EXPIRATION` | Expiración del token en ms | `86400000` (24 h) |
| `CORS_ALLOWED_ORIGINS` | Orígenes CORS permitidos, separados por coma | `http://localhost:4200` |
| `DB_URL` | URL JDBC completa de MySQL | `jdbc:mysql://localhost:3307/social_network_db?createDatabaseIfNotExist=true&serverTimezone=UTC` |
| `DB_USERNAME` | Usuario MySQL de la app | `social_user` |
| `DB_PASSWORD` | Contraseña del usuario MySQL | `social_password` |
| `DB_DRIVER` | Driver JDBC | `com.mysql.cj.jdbc.Driver` |
| `DB_DIALECT` | Dialecto Hibernate | `org.hibernate.dialect.MySQLDialect` |
| `MYSQL_DATABASE` | Base creada por Docker MySQL | `social_network_db` |
| `DB_ROOT_PASSWORD` | Contraseña root MySQL (Docker) | `root` |
| `AWS_S3_BUCKET` | Nombre del bucket S3 | — |
| `AWS_S3_REGION` | Región AWS (ej. `us-east-1`) | `us-east-1` |
| `AWS_S3_ACCESS_KEY` | Access Key ID de AWS IAM | — |
| `AWS_S3_SECRET_KEY` | Secret Access Key de AWS IAM | — |

> **Seguridad:** `.env` está en `.gitignore`. Nunca subas credenciales al repositorio.
> En producción configurá las variables directamente en la plataforma (Railway, Render, ECS, etc.).

### Generar un JWT secret seguro

```bash
openssl rand -hex 32
```

---

## Base de datos

El archivo `application.properties` usa variables de entorno (con defaults) para:

```
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3307/social_network_db?createDatabaseIfNotExist=true&serverTimezone=UTC}
spring.datasource.username=${DB_USERNAME:social_user}
spring.datasource.password=${DB_PASSWORD:social_password}
spring.datasource.driver-class-name=${DB_DRIVER:com.mysql.cj.jdbc.Driver}
spring.jpa.properties.hibernate.dialect=${DB_DIALECT:org.hibernate.dialect.MySQLDialect}
```

El esquema ahora se versiona con **Flyway**. Las migraciones viven en [src/main/resources/db/migration](src/main/resources/db/migration).

Configuración principal:

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
```

- `validate` evita que Hibernate cambie la estructura por detrás.
- Flyway crea y evoluciona el esquema de forma explícita.
- `baseline-on-migrate=true` ayuda a adoptar una base existente creada antes con Hibernate.

Migraciones actuales:

- `V1__create_core_tables.sql`: esquema base
- `V2__seed_demo_data.java`: datos demo y conversaciones iniciales
- `V3__add_query_indexes.sql`: índices para consultas frecuentes de conversaciones, mensajes y bloqueos

---

## Ejecutar localmente

```bash
# Cargar .env y arrancar
export $(cat .env | xargs) && ./mvnw spring-boot:run

# Sin archivo .env (usa los defaults de application.properties)
./mvnw spring-boot:run
```

El servidor arranca en `http://localhost:8080`.

**GraphiQL (explorador visual):** `http://localhost:8080/graphiql`

---

## Usuarios demo

La migración/seed de Flyway crea estos usuarios demo en bases nuevas:

| Usuario | Contraseña |
|---|---|
| `me` | `password` |
| `sarah` | `password` |
| `michael` | `password` |
| `elena` | `password` |
| `lucas` | `password` |
| `sofia` | `password` |

Además crea conversaciones demo iniciales entre `me` ↔ `sarah` y `me` ↔ `michael`.

---

## API GraphQL

**Endpoint:** `POST http://localhost:8080/graphql`  
**Header requerido** (excepto `login` / `register`): `Authorization: Bearer <token>`

### Autenticación

```graphql
# Login
mutation {
  login(username: "me", password: "password") {
    token
    user { id username fullName }
  }
}

# Registro
mutation {
  register(username: "nuevo", password: "secret123", fullName: "Nombre Completo") {
    token
    user { id username }
  }
}
```

### Perfil

```graphql
query { me { id username fullName avatarUrl isActive } }

mutation { updateProfile(fullName: "Nuevo Nombre", avatarUrl: "https://s3-url...") { id fullName avatarUrl } }

mutation { changePassword(currentPassword: "old", newPassword: "new123") }
```

### Conversaciones

```graphql
query { getConversations { id updatedAt participants { id fullName avatarUrl isActive } } }

query { getConversation(id: "1") { id messages { id content imageUrl timestamp sender { id fullName } } } }

mutation { startConversation(userId: "2") { id participants { fullName } } }
```

### Mensajes

```graphql
# Mensajes paginados — úsalo para scroll infinito (de más nuevo a más viejo)
query {
  getConversationMessagesPage(conversationId: "1", page: 1, size: 25) {
    items { id content imageUrl timestamp sender { id fullName avatarUrl } }
    hasMore
    page
    size
  }
}

# Enviar mensaje de texto, con imagen S3, o ambos
mutation {
  sendMessage(conversationId: "1", content: "Hola!", imageUrl: "https://...") {
    id content timestamp
  }
}
```

> Si existe un bloqueo entre los participantes, `sendMessage` lanza un error.

### Amigos y solicitudes

```graphql
query { getFriendRequests { id requester { fullName } receiver { fullName } status } }

query { getFriendStatus(userId: "3") { status isFriend hasPendingRequest } }

mutation { sendFriendRequest(receiverId: "3") { id status } }

mutation { acceptFriendRequest(requestId: "5") { id status } }

mutation { rejectFriendRequest(requestId: "5") { id status } }

mutation { removeFriend(userId: "3") }
```

Estados de `FriendStatus.status`: `NONE` | `PENDING` | `ACCEPTED` | `BLOCKED` | `BLOCKED_BY_OTHER`

### Bloqueo de usuarios

```graphql
# Bloquear — elimina la amistad y evita nuevos mensajes y solicitudes
mutation { blockUser(userId: "3") }

# Desbloquear — elimina la relación BLOCKED y permite retomar contacto
mutation { unblockUser(userId: "3") }
```

**Lógica de bloqueo:**
- `blockUser` cambia la relación a `BLOCKED` y cancela la amistad aceptada
- `sendMessage` falla si hay un bloqueo en cualquier dirección entre los participantes
- `sendFriendRequest` falla si hay bloqueo en cualquier dirección
- `unblockUser` elimina la relación `BLOCKED` sin restaurar la amistad

### Historial de personas

```graphql
query {
  getPeoplePage(search: "ana", page: 1, size: 12) {
    items { id fullName username avatarUrl isActive }
    totalElements totalPages page size
  }
}
```

### Historias (Stories)

Las historias expiran a las 24 horas automáticamente.

```graphql
query { getStories { id content imageUrl createdAt expiresAt creator { fullName avatarUrl } } }

query { getStoryCreators { id fullName avatarUrl } }

mutation { createStory(content: "Mi historia", imageUrl: "https://...") { id expiresAt } }

mutation { deleteStory(storyId: "1") }
```

---

## REST API

### `POST /api/uploads` — Subir imagen a S3

Sube una imagen y devuelve la URL pública.

**Header:** `Authorization: Bearer <token>`  
**Content-Type:** `multipart/form-data`

| Campo | Tipo | Descripción |
|---|---|---|
| `file` | File | Imagen (jpg, jpeg, png, webp, gif). Máx recomendado: 5 MB |
| `folder` | String | Carpeta destino: `chat`, `profile` o `story` |

**Respuesta exitosa (200):**
```json
{
  "key": "chat/2026/03/12/uuid.jpg",
  "url": "https://bucket.s3.us-east-1.amazonaws.com/chat/2026/03/12/uuid.jpg"
}
```

**Errores:**
| Código | Causa |
|---|---|
| `400` | Archivo vacío o tipo MIME no permitido |
| `401` | Token ausente o inválido |
| `500` | Credenciales AWS no configuradas o error de S3 |

---

## Estructura backend

El backend quedó organizado por capas:

```
src/main/java/com/social/network/
├── presentation/
│   ├── controller/   # GraphQL y REST controllers
│   └── dto/          # request/response payloads
├── application/
│   └── service/      # casos de uso / orchestration
├── domain/
│   ├── model/        # entidades JPA
│   └── repository/   # repositorios Spring Data
├── infrastructure/
│   ├── config/       # CORS, WebSocket, presencia
│   └── security/     # JWT, filtros y security config
├── services/
│   └── storage/      # integración S3
└── BackendApplication.java
```

Los payloads que antes estaban anidados en controllers ahora viven en `presentation.dto`, y la lógica principal de negocio/orquestación quedó en `application.service` para que los controllers sean adaptadores finos. En chat y amistad también se separó lectura (query services) de escritura (command services) para mantener responsabilidades claras.

---

## WebSocket — Tiempo real

**Endpoint de conexión:** `ws://localhost:8080/ws`  
Usar la librería [@stomp/stompjs](https://stomp-js.github.io/) o equivalente con un ticket JWT.

### Suscripciones (escuchar eventos)

| Topic | Evento |
|---|---|
| `/topic/conversations/{id}` | Nuevo mensaje en la conversación |
| `/topic/conversations/{id}/typing` | Indicador de escritura de otro usuario |
| `/topic/conversations/{id}/read` | Confirmación de leído |
| `/topic/users/{userId}/conversations` | Lista de conversaciones actualizada |

### Destinos (enviar desde el cliente)

| Destino | Payload | Acción |
|---|---|---|
| `/app/typing/{conversationId}` | `{ "typing": true }` | Notificar que el usuario está escribiendo |
| `/app/read/{conversationId}` | — | Marcar conversación como leída |

---

## Tests

```bash
# Todos los tests
./mvnw test

# Tests específicos
./mvnw -Dtest=ChatControllerUnitTest,UploadControllerUnitTest test
```

Cobertura: lógica de envío de mensajes, envío con imagen S3, rechazo de mensajes bloqueados, upload de imágenes (éxito y rechazo de archivo vacío).
