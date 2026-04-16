# 🚀 WhatsApp Backend v2.0 — Complete Upgrade Guide

## 📁 Final Project Structure

```
whatsapp-backend/
├── Dockerfile
├── pom.xml                                          ← Updated (JWT + WebSocket deps)
├── src/
│   ├── main/
│   │   ├── java/com/messenger/
│   │   │   ├── MessengerApplication.java            ← Updated (static file serving)
│   │   │   ├── async/
│   │   │   │   └── AsyncConfig.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java              ← Updated (JWT filter wiring)
│   │   │   │   ├── SwaggerConfig.java               ← Updated (Bearer token UI)
│   │   │   │   └── WebSocketConfig.java             ← ✅ NEW
│   │   │   ├── controller/
│   │   │   │   ├── AuthController.java              ← Updated (returns token)
│   │   │   │   ├── ChatController.java              ← Updated (upload, status)
│   │   │   │   └── GroupController.java             ← ✅ NEW
│   │   │   ├── dto/
│   │   │   │   ├── AddMemberRequest.java            ← ✅ NEW
│   │   │   │   ├── ApiResponse.java
│   │   │   │   ├── AuthResponse.java                ← Updated (token field)
│   │   │   │   ├── ChatHistoryResponse.java
│   │   │   │   ├── CreateGroupRequest.java          ← ✅ NEW
│   │   │   │   ├── GroupResponse.java               ← ✅ NEW
│   │   │   │   ├── LoginRequest.java
│   │   │   │   ├── MessageResponse.java             ← Updated (mediaUrl, groupId)
│   │   │   │   ├── RegisterRequest.java
│   │   │   │   ├── SendMessageRequest.java          ← Updated (groupId, mediaUrl)
│   │   │   │   ├── UpdateStatusRequest.java         ← ✅ NEW
│   │   │   │   ├── UserResponse.java
│   │   │   │   ├── WsMessagePayload.java            ← ✅ NEW
│   │   │   │   └── WsStatusUpdate.java              ← ✅ NEW
│   │   │   ├── entity/
│   │   │   │   ├── Group.java                       ← ✅ NEW
│   │   │   │   ├── GroupMember.java                 ← ✅ NEW
│   │   │   │   ├── Message.java                     ← Updated (group, media, SEEN)
│   │   │   │   └── User.java                        ← Updated (groupMemberships)
│   │   │   ├── exception/
│   │   │   │   ├── AuthenticationException.java
│   │   │   │   ├── DuplicateUserException.java
│   │   │   │   ├── GlobalExceptionHandler.java      ← Updated
│   │   │   │   ├── MessageException.java
│   │   │   │   └── UserNotFoundException.java
│   │   │   ├── filter/
│   │   │   │   ├── JwtAuthenticationEntryPoint.java ← ✅ NEW
│   │   │   │   └── JwtFilter.java                   ← ✅ NEW
│   │   │   ├── repository/
│   │   │   │   ├── GroupMemberRepository.java       ← ✅ NEW
│   │   │   │   ├── GroupRepository.java             ← ✅ NEW
│   │   │   │   ├── MessageRepository.java           ← Updated (group, SEEN)
│   │   │   │   └── UserRepository.java
│   │   │   ├── service/
│   │   │   │   ├── FileStorageService.java          ← ✅ NEW
│   │   │   │   ├── GroupService.java                ← ✅ NEW
│   │   │   │   ├── MessageService.java              ← Updated (group, WS helpers)
│   │   │   │   ├── UserDetailsServiceImpl.java      ← ✅ NEW
│   │   │   │   └── UserService.java                 ← Updated (JWT on login)
│   │   │   ├── util/
│   │   │   │   └── JwtUtil.java                     ← ✅ NEW
│   │   │   └── websocket/
│   │   │       └── ChatWebSocketController.java     ← ✅ NEW
│   │   └── resources/
│   │       └── application.properties              ← Updated
│   └── test/java/com/messenger/
│       ├── AuthServiceTest.java                     ← ✅ NEW
│       ├── GroupServiceTest.java                    ← ✅ NEW
│       └── MessageServiceTest.java                  ← ✅ NEW
└── uploads/                                         ← auto-created at runtime
    ├── images/
    └── videos/
```

---

## ⚙️ Step-by-Step Integration Guide

### Step 1 — Replace pom.xml
Swap your existing pom.xml with the new one. Key additions:
- `spring-boot-starter-websocket`
- `jjwt-api`, `jjwt-impl`, `jjwt-jackson` (v0.12.3)
- `spring-security-test`, `mockito-core`

### Step 2 — Update application.properties
Add three new sections to your existing file:
```properties
# JWT
app.jwt.secret=<your-base64-encoded-512-bit-secret>
app.jwt.expiration-ms=86400000

# File Upload
spring.servlet.multipart.max-file-size=50MB
spring.servlet.multipart.max-request-size=50MB
app.upload.dir=uploads
app.upload.base-url=http://localhost:8080
```

**Generate a secure JWT secret (run once):**
```bash
openssl rand -base64 64
```

### Step 3 — Add new entity classes
Copy `Group.java` and `GroupMember.java` to your `entity/` package.
Update `Message.java` and `User.java` with the new fields.

### Step 4 — Add new config classes
Copy `WebSocketConfig.java` to your `config/` package.
Replace `SecurityConfig.java` and `SwaggerConfig.java`.

### Step 5 — Add JWT infrastructure
Create new packages:
- `filter/` → `JwtFilter.java`, `JwtAuthenticationEntryPoint.java`
- `util/` → `JwtUtil.java`
- `websocket/` → `ChatWebSocketController.java`

### Step 6 — Update services
Replace `UserService.java` and `MessageService.java`.
Add `UserDetailsServiceImpl.java`, `GroupService.java`, `FileStorageService.java`.

### Step 7 — Add new repositories
Copy `GroupRepository.java` and `GroupMemberRepository.java`.
Replace `MessageRepository.java` (new SEEN queries, group queries).

### Step 8 — Update controllers
Replace `AuthController.java` and `ChatController.java`.
Add `GroupController.java`.

### Step 9 — Rebuild and run
```bash
mvn clean install
mvn spring-boot:run
```

Database tables are auto-created via `ddl-auto=update`.

---

## 📮 Sample API Requests (Postman / cURL)

### 1. Register
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "alice",
  "email": "alice@example.com",
  "password": "secret123",
  "fullName": "Alice Smith"
}
```
**Response includes:**
```json
{ "data": { "token": "eyJhbGciOiJIUzUxMiJ9...", "userId": 1 } }
```

### 2. Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "usernameOrEmail": "alice",
  "password": "secret123"
}
```
Copy the `token` from the response. Use it as `Authorization: Bearer <token>` in all subsequent requests.

### 3. Send Private Message
```http
POST /api/chat/send
Authorization: Bearer <token>
Content-Type: application/json

{
  "senderId": 1,
  "receiverId": 2,
  "content": "Hello Bob!",
  "messageType": "TEXT"
}
```

### 4. Send Image Message
```http
# Step A: Upload file
POST /api/chat/upload
Authorization: Bearer <token>
Content-Type: multipart/form-data
file: <your-image.jpg>

# Response:
{ "data": "http://localhost:8080/uploads/images/uuid.jpg" }

# Step B: Send message with mediaUrl
POST /api/chat/send
Authorization: Bearer <token>
Content-Type: application/json

{
  "senderId": 1,
  "receiverId": 2,
  "messageType": "IMAGE",
  "mediaUrl": "http://localhost:8080/uploads/images/uuid.jpg"
}
```

### 5. Get Chat History (paginated)
```http
GET /api/chat/messages?userId1=1&userId2=2&page=0&size=20
Authorization: Bearer <token>
```

### 6. Update Message Status
```http
PATCH /api/chat/status
Authorization: Bearer <token>
Content-Type: application/json

{
  "messageId": 5,
  "status": "SEEN"
}
```

### 7. Create Group
```http
POST /api/groups
Authorization: Bearer <token>
Content-Type: application/json

{
  "name": "Dev Team",
  "createdBy": 1,
  "memberIds": [2, 3]
}
```

### 8. Send Group Message
```http
POST /api/chat/send
Authorization: Bearer <token>
Content-Type: application/json

{
  "senderId": 1,
  "groupId": 10,
  "content": "Hello everyone!",
  "messageType": "TEXT"
}
```

### 9. Get Group History
```http
GET /api/chat/group/10/messages?page=0&size=20
Authorization: Bearer <token>
```

### 10. Add Member to Group
```http
POST /api/groups/members/add
Authorization: Bearer <token>
Content-Type: application/json

{
  "groupId": 10,
  "requesterId": 1,
  "userId": 4
}
```

---

## 🔌 WebSocket Client (JavaScript Example)

```javascript
import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

const token = localStorage.getItem('token');
const userId = localStorage.getItem('userId');

const client = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  connectHeaders: {
    Authorization: `Bearer ${token}`
  },
  onConnect: () => {
    // Subscribe to your private message queue
    client.subscribe(`/user/${userId}/queue/messages`, (message) => {
      const msg = JSON.parse(message.body);
      console.log('New message:', msg);
    });

    // Subscribe to message status updates
    client.subscribe(`/user/${userId}/queue/status`, (update) => {
      const status = JSON.parse(update.body);
      console.log('Status update:', status);
    });

    // Subscribe to a group
    client.subscribe('/topic/group/10', (message) => {
      const msg = JSON.parse(message.body);
      console.log('Group message:', msg);
    });
  }
});

client.activate();

// Send a private message via WebSocket
function sendPrivateMessage(receiverId, content) {
  client.publish({
    destination: '/app/chat.private',
    body: JSON.stringify({
      senderId: userId,
      receiverId: receiverId,
      content: content,
      messageType: 'TEXT'
    })
  });
}

// Send a group message
function sendGroupMessage(groupId, content) {
  client.publish({
    destination: '/app/chat.group',
    body: JSON.stringify({
      senderId: userId,
      groupId: groupId,
      content: content,
      messageType: 'TEXT'
    })
  });
}

// Mark message as SEEN
function markSeen(messageId, originalSenderId) {
  client.publish({
    destination: '/app/chat.status',
    body: JSON.stringify({
      messageId: messageId,
      originalSenderId: originalSenderId,
      status: 'SEEN'
    })
  });
}
```

---

## 🌍 Environment Variables for Deployment

```bash
# Database
DB_URL=jdbc:mysql://your-host:3306/messenger_db?useSSL=true&serverTimezone=UTC
DB_USERNAME=your_db_user
DB_PASSWORD=your_db_password

# JWT (generate with: openssl rand -base64 64)
JWT_SECRET=your_base64_512bit_secret_here
JWT_EXPIRATION_MS=86400000

# App
PORT=8080
BASE_URL=https://your-app.onrender.com
UPLOAD_DIR=/app/uploads
```

### Render.com / Railway Deployment
1. Push code to GitHub
2. Connect repo in Render/Railway
3. Set all environment variables above
4. Build command: `mvn clean package -DskipTests`
5. Start command: `java -jar target/whatsapp-backend-2.0.0.jar`

### Docker
```bash
docker build -t whatsapp-backend:2.0 .
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/messenger_db" \
  -e DB_USERNAME=root \
  -e DB_PASSWORD=root \
  -e JWT_SECRET="<your-secret>" \
  whatsapp-backend:2.0
```

---

## 🧪 Running Tests

```bash
# All tests
mvn test

# Specific test class
mvn test -Dtest=AuthServiceTest
mvn test -Dtest=MessageServiceTest
mvn test -Dtest=GroupServiceTest
```

---

## 📋 API Summary

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | ❌ | Register + get JWT |
| POST | `/api/auth/login` | ❌ | Login + get JWT |
| POST | `/api/chat/send` | ✅ | Send private or group message |
| GET | `/api/chat/messages` | ✅ | Get private chat history (paginated) |
| GET | `/api/chat/group/{id}/messages` | ✅ | Get group chat history (paginated) |
| PATCH | `/api/chat/status` | ✅ | Update message DELIVERED/SEEN |
| POST | `/api/chat/upload` | ✅ | Upload image/video, get URL |
| POST | `/api/groups` | ✅ | Create group |
| GET | `/api/groups/{id}` | ✅ | Get group details |
| GET | `/api/groups/user/{id}` | ✅ | Get all groups for user |
| POST | `/api/groups/members/add` | ✅ | Add member (admin only) |
| POST | `/api/groups/members/remove` | ✅ | Remove member (admin/self) |
| WS | `/ws` (STOMP) | ✅ | WebSocket endpoint |
| WS | `/app/chat.private` | ✅ | Send private message via WS |
| WS | `/app/chat.group` | ✅ | Send group message via WS |
| WS | `/app/chat.status` | ✅ | Status update via WS |

Swagger UI: `http://localhost:8080/swagger-ui.html`
