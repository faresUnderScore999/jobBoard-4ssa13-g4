# How the gateway handles JWTs

Keycloak authenticates users and signs access tokens. The gateway validates each token, checks permissions, and forwards authorized requests to the appropriate service.

```text
Browser ── login and token exchange ──► Keycloak (localhost:8180, AutismCare)
Browser ◄── signed access token ────── Keycloak

Browser ── request with bearer token ► Gateway (localhost:8085)
                                         │
                                         ├── Validate JWT using Keycloak public keys
                                         ├── Read roles and check access
                                         └── Route via Eureka to the target service
```

## 1. Sign in and obtain an access token

The intended browser flow uses the authorization code flow with PKCE. The frontend redirects the user to Keycloak, where they sign in. Keycloak redirects back with an authorization code. The frontend exchanges the code and its PKCE verifier for tokens. This step requires a configured frontend client and a registered redirect URI.

An access token for a parent might contain these claims. This example omits timestamps and other fields.

```json
{
  "sub": "1234-5678-abcd",
  "preferred_username": "ahmed",
  "iss": "http://localhost:8180/realms/AutismCare",
  "resource_access": {
    "gateway": {
      "roles": ["parent"]
    }
  }
}
```

## 2. Send the access token to the gateway

For example, the frontend can list events with this request, where `<access-token>` stands for the signed JWT.

```http
GET /events/events HTTP/1.1
Host: localhost:8085
Authorization: Bearer <access-token>
```

## 3. Validate the token

The gateway runs as a reactive OAuth 2.0 resource server. [application.properties](src/main/resources/application.properties) defines the trusted issuer.

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/AutismCare
```

Spring Security uses the issuer's discovery metadata to locate Keycloak's public signing keys. It caches the keys and checks the JWT signature, issuer, expiration and start of validity. The issuer must match the token's `iss` value exactly.

**The gateway needs no client secret for JWT verification.** Keycloak signs tokens with its private key. The gateway verifies them with public keys and can reuse cached keys across requests. Keep client secrets out of browser code and source control.

## 4. Extract roles and check permissions

[SecurityConfig.java](src/main/java/com/example/gateway/SecurityConfig.java) reads `resource_access.gateway.roles`. Here, `gateway` is the Keycloak client ID. The converter prefixes each role with `ROLE_`, so `parent` becomes `ROLE_parent`. Role names are case-sensitive. Realm roles alone do not satisfy these client-role checks.

Spring Security applies the first matching rule.

| Request | Gateway requirement |
| --- | --- |
| Any method on `/eureka/**` | Public access |
| GET on `/events/**` | Any of `admin`, `specialist`, `educator`, `parent`, `child` |
| POST `/events/registrations/me` and DELETE `/events/registrations/me/{id}` | Any of the five roles above |
| All other methods on `/events/**` | `admin` or `specialist` |
| GET or POST `/games/sessions/me`, DELETE `/games/sessions/me/{id}`, GET `/games/sessions/{id}` | Any of the five roles, with ownership enforced in game-service |
| Other session routes, GET `/games/games/{id}/sessions`, DELETE `/games/games/{id}` | `admin` or `specialist` |
| All remaining paths | Public access |

For example, Ahmed's `parent` role allows `GET /events/events`. If he sends `POST /events/events` with the same token, the gateway returns **403 Forbidden** before the request reaches the event server.

Event-server revalidates the token for registration routes. It filters personal
registrations by the JWT subject and restricts other users’ records and rosters
to admins and specialists. See [My registrations](../event-server/endpoint.md#my-registrations).
Game-service verifies the JWT subject for [My sessions](../game-service/API_ENDPOINTS.md#my-sessions).
The gateway allows game creation and schedule reads without a token.

## 5. Route the request and return the response

For an authorized request under `/events/**`, the gateway matches `lb://event-server`. Spring Cloud LoadBalancer selects an instance discovered through Eureka. The event server processes the request and the gateway relays its response to the caller.

| Response | What to check |
| --- | --- |
| 401 Unauthorized | The protected request lacks a bearer token, or the token is invalid or expired. |
| 403 Forbidden | The token is valid but lacks a required role. Check `resource_access.gateway.roles` and the HTTP method. |
| 503 Service Unavailable | For routes with a fallback, check service availability, Eureka registration and the circuit breaker. |

**Deployment note:** Direct requests to the event and game services bypass gateway checks. Restrict direct network access to those services if they rely on the gateway for authorization.

## References

- [Keycloak JavaScript adapter and browser login](https://www.keycloak.org/securing-apps/javascript-adapter)
- [Spring Security reactive JWT validation](https://docs.spring.io/spring-security/reference/reactive/oauth2/resource-server/jwt.html)
