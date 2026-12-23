# Phase 4: API Specification

Base path: `/api/v1/auth`. Content type: `application/json`, except empty
responses. Times are UTC. Error envelope:

```json
{
  "timestamp": "2026-01-01T12:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "fieldErrors": { "email": "must be a well-formed email address" }
}
```

## POST `/api/v1/auth/register`

- Authentication: none.
- Request: `fullName` (required, 1–120 chars), `email` (required, valid,
  max 254 chars), `username` (required, 3–32 chars, pattern
  `[a-zA-Z0-9][a-zA-Z0-9._-]*`), `password` (required, 12–72 UTF-8 bytes,
  at least three of lowercase/uppercase/digit/non-alphanumeric classes).
- Client-supplied roles are not accepted; server assigns `STUDENT`.
- Success: `201 Created`, `UserResponse`.
- Errors: 400 invalid fields/password; 409 duplicate email or username.

Request:

```json
{
  "fullName": "Alex Student",
  "email": "alex@example.com",
  "username": "alex.student",
  "password": "Long!Passphrase42"
}
```

Response:

```json
{
  "id": 1,
  "fullName": "Alex Student",
  "email": "alex@example.com",
  "username": "alex.student",
  "roles": ["STUDENT"]
}
```

## POST `/api/v1/auth/login`

- Authentication: none.
- Request: `identifier` (required email or username), `password` (required).
- Success: `200 OK`, `TokenResponse`.
- Errors: 400 malformed/missing fields; 401 generic `Invalid credentials` for
  unknown identity, wrong password, disabled account, or locked account.

Request:

```json
{ "identifier": "alex.student", "password": "Long!Passphrase42" }
```

Response (token strings abbreviated for illustration):

```json
{
  "accessToken": "<signed-jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "refreshToken": "<opaque-refresh-token>",
  "user": {
    "id": 1,
    "fullName": "Alex Student",
    "email": "alex@example.com",
    "username": "alex.student",
    "roles": ["STUDENT"]
  }
}
```

## POST `/api/v1/auth/refresh`

- Authentication: none; possession of refresh token is required.
- Request: `refreshToken` (required).
- Success: `200 OK`, same `TokenResponse` shape with a newly rotated refresh
  token.
- Errors: 400 missing/blank field; 401 invalid, expired, revoked, or reused
  refresh token.

Request: `{ "refreshToken": "<opaque-refresh-token>" }`

## POST `/api/v1/auth/logout`

- Authentication: required bearer access JWT.
- Request: `refreshToken` (required); must belong to authenticated user.
- Success: `204 No Content`; revokes the supplied refresh token. Access JWT
  remains valid until its 15-minute expiry.
- Errors: 400 missing field; 401 missing/invalid access JWT; 403 token does
  not belong to authenticated user.

Request: `{ "refreshToken": "<opaque-refresh-token>" }`

## GET `/api/v1/auth/me`

- Authentication: required bearer access JWT.
- Request: no body.
- Success: `200 OK`, `UserResponse` in the same shape as registration.
- Errors: 401 missing, invalid, malformed, or expired JWT.

## Common error and information-disclosure rules

Errors use the common envelope. Validation errors may identify invalid field
names but never echo password values. Login uses the same status and message
for all authentication failures. No response includes a password, password
hash, raw refresh token hash, signing key, or stack trace.
