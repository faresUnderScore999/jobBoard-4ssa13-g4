# Auth User Service - API Documentation

**Base URL:** `http://localhost:8088/gestion-user`  
**Authentication:** JWT Bearer Token (Access Token + Refresh Token)  
**Database:** Neon PostgreSQL

---

## Table of Contents

1. [Authentication Endpoints](#1-authentication-endpoints)
2. [User Endpoints](#2-user-endpoints)
3. [Request/Response Examples](#3-requestresponse-examples)
4. [Roles](#4-roles)
5. [Error Codes](#5-error-codes)
6. [Token Flow](#6-token-flow)

---
## 1. Authentication Endpoints

All auth endpoints are **public** (no authentication required).

### 1.1 Register a New User

```http
POST /gestion-user/auth/register
Content-Type: application/json
```

Creates a new user account and returns both access and refresh tokens.

**Request Body:**
```json
{
  "email": "parent@example.com",
  "password": "SecurePass123",
  "firstName": "John",
  "lastName": "Doe",
  "role": "PARENT",
  "parentId": null
}
```

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900000,
  "user": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "keycloakUserId": null,
    "email": "parent@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "role": "PARENT",
    "parentId": null,
    "active": true
  }
}
```

### 1.2 Login

```http
POST /gestion-user/auth/login
Content-Type: application/json
```

Authenticates a user with email and password. Returns access and refresh tokens.

**Request Body:**
```json
{
  "email": "parent@example.com",
  "password": "SecurePass123"
}
```

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900000,
  "user": { ... }
}
```

**Error (400 Bad Request):**
```json
{
  "status": 400,
  "message": "Invalid email or password"
}
```

## 2. User Endpoints

User endpoints require a valid **Access Token** in the `Authorization: Bearer <token>` header.

### 2.1 Get Current User Profile

```http
GET /gestion-user/auth/me
Authorization: Bearer <accessToken>
```

Returns the profile of the currently authenticated user.

**Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "keycloakUserId": null,
  "email": "parent@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "role": "PARENT",
  "parentId": null,
  "active": true
}
```

### 2.2 Get All Users (ADMIN only)

```http
GET /gestion-user/users
Authorization: Bearer <accessToken>
```

Returns a list of all users. Requires **ADMIN** role.

**Response (200 OK):**
```json
[
  {
    "id": "...",
    "email": "admin@example.com",
    "firstName": "Admin",
    "lastName": "User",
    "role": "ADMIN",
    "active": true
  }
]
```

## 3. Complete Endpoint Summary

| Method | Endpoint | Description | Auth | Role |
|--------|----------|-------------|------|------|
| `POST` | `/gestion-user/auth/register` | Register new user | Public | — |
| `POST` | `/gestion-user/auth/login` | Login with credentials | Public | — |
| `POST` | `/gestion-user/auth/refresh` | Refresh access token | Public | — |
| `POST` | `/gestion-user/auth/logout` | Logout / revoke tokens | Public | — |
| `GET` | `/gestion-user/auth/me` | Current user profile | Bearer Token | Any |
| `GET` | `/gestion-user/users/me` | Current user profile | Bearer Token | Any |
| `GET` | `/gestion-user/users` | List all users | Bearer Token | ADMIN |
| `GET` | `/gestion-user/users/{id}` | Get user by ID | Bearer Token | Any |

## 4. Roles

The `Role` enum defines the following user types:

| Role | Description |
|------|-------------|
| `ADMIN` | Full system access, user management |
| `SPECIALIST` | Therapist / specialist access |
| `EDUCATOR` | Teacher / educator access |
| `PARENT` | Parent / guardian access |
| `CHILD` | Child profile (linked to a parent) |

The `parentId` field on `User` creates a parent-child relationship (self-referential).

## 5. Error Codes

| Code | Meaning | Description |
|------|---------|-------------|
| 200 | OK | Request succeeded |
| 201 | Created | Resource created |
| 204 | No Content | Logout successful |
| 400 | Bad Request | Invalid input, validation error, or bad credentials |
| 401 | Unauthorized | Missing or invalid access token |
| 403 | Forbidden | Insufficient role (e.g., non-ADMIN accessing admin endpoint) |
| 404 | Not Found | User or resource not found |

**Validation Error Response (400):**
```json
{
  "status": 400,
  "message": "Validation failed",
  "errors": {
    "email": "Email is required",
    "password": "Password must be at least 6 characters"
  }
}
```
## 6. Token Flow

### Access Token
- **TTL:** 15 minutes (900,000 ms)
- **Usage:** Sent in `Authorization: Bearer <token>` header on every authenticated request
- **Storage:** Client-side (localStorage/sessionStorage/httpOnly cookie)
- **Stateless:** Validated by signature, no database lookup

### Refresh Token
- **TTL:** 7 days (604,800,000 ms)
- **Usage:** Sent in request body to `/gestion-user/auth/refresh` to obtain a new access token
- **Storage:** Database table `refresh_tokens` (revocable on logout)
- **Rotation:** On each refresh, the old refresh token is deleted and a new pair is issued

### Complete Flow

```
1. Client → POST /gestion-user/auth/login  (email, password)
2. Server → returns { accessToken, refreshToken, user }
3. Client → GET /gestion-user/users/me     (Authorization: Bearer accessToken)
4. Server → returns user profile
5. (after 15 min) accessToken expires
6. Client → POST /gestion-user/auth/refresh (refreshToken)
7. Server → returns new { accessToken, refreshToken, user }
8. Client → POST /gestion-user/auth/logout (refreshToken)
9. Server → revokes all refresh tokens for user
```

## 7. Example cURL Commands

### Register
```bash
curl -X POST http://localhost:8088/gestion-user/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"parent@example.com","password":"SecurePass123","firstName":"John","lastName":"Doe","role":"PARENT"}'
```

### Login
```bash
curl -X POST http://localhost:8088/gestion-user/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"parent@example.com","password":"SecurePass123"}'
```

### Get Profile (with token)
```bash
curl -X GET http://localhost:8088/gestion-user/auth/me \
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

### Refresh Token
```bash
curl -X POST http://localhost:8088/gestion-user/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<REFRESH_TOKEN>"}'
```

### Logout
```bash
curl -X POST http://localhost:8088/gestion-user/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<REFRESH_TOKEN>"}'
```

## 8. Configuration

| Property | Description | Default |
|----------|-------------|---------|
| `jwt.secret` | Secret key for signing JWTs | `my-super-secret-key-that-is-at-least-256-bits-long!!!` |
| `jwt.access-token-expiration` | Access token TTL in ms | `900000` (15 min) |
| `jwt.refresh-token-expiration` | Refresh token TTL in ms | `604800000` (7 days) |
| `spring.datasource.url` | Neon PostgreSQL JDBC URL | (see application.properties) |

**Note:** Change `jwt.secret` in production to a strong, random secret.

**Generic Error Response (400):**
```json
{
  "status": 400,
  "message": "Email already in use"
}
```
**Error (403 Forbidden):** If the user is not an ADMIN.

### 2.3 Get User by ID

```http
GET /gestion-user/users/{id}
Authorization: Bearer <accessToken>
```

Returns a user by their UUID.

**Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "email": "child@example.com",
  "firstName": "Jane",
  "lastName": "Doe",
  "role": "CHILD",
  "parentId": "550e8400-e29b-41d4-a716-446655440001",
  "active": true
}
```

**Error (404 Not Found):** If user does not exist.
### 1.3 Refresh Access Token

```http
POST /gestion-user/auth/refresh
Content-Type: application/json
```

Exchanges a valid refresh token for a new access token and a new refresh token (token rotation).

**Request Body:**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9.new...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9.new...",
  "tokenType": "Bearer",
  "expiresIn": 900000,
  "user": { ... }
}
```

### 1.4 Logout

```http
POST /gestion-user/auth/logout
Content-Type: application/json
```

Revokes all refresh tokens associated with the user (logs them out from all devices).

**Request Body:**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Response (204 No Content):**
Empty body.

## 9. Swagger / OpenAPI Documentation

The service provides interactive API documentation via SpringDoc OpenAPI:

| Resource | URL (via Gateway) | URL (Direct) |
|----------|-------------------|--------------|
| OpenAPI JSON | `http://192.168.1.20:8085/v3/api-docs/auth-user-service` | `http://localhost:<random-port>/v3/api-docs` |
| Swagger UI | `http://192.168.1.20:8085/swagger-ui/auth-user-service/` | `http://localhost:<random-port>/swagger-ui.html` |

**Notes:**
- The gateway rewrites `/v3/api-docs/auth-user-service` → `/v3/api-docs` and `/swagger-ui/auth-user-service/**` → `/swagger-ui/**`
- Use the Bearer token from `/gestion-user/auth/login` in the Swagger UI "Authorize" button
- The `random-port` is assigned at startup (`server.port=0`) and logged in the console
