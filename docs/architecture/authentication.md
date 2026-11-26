# Inventory authentication contract

Authentication, token issuance, and role enforcement live in the Inventory Management Service. User records and role assignments live only in `inventory_db`.

## Login

`POST /api/v1/auth/login` accepts JSON with `email` and `password`. A successful response contains:

~~~json
{
  "accessToken": "<signed JWT>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "<UUID>",
    "email": "user@example.test",
    "displayName": "Inventory User",
    "roles": ["INVENTORY_STAFF"]
  }
}
~~~

Invalid credentials and disabled users receive the same empty `401 Unauthorized` response. Missing or blank credentials receive `400 Bad Request`. Password hashes are never included in API responses. There is no self-registration, refresh-token cookie, or refresh endpoint in this contract.

The access token lifetime defaults to 15 minutes. Clients send it as `Authorization: Bearer <accessToken>`. The token contains the user UUID as `sub`, email, roles, issuer, audience, issue time, and expiration.

## Roles

The V2 migration seeds these canonical role IDs:

- `INVENTORY_STAFF`
- `INVENTORY_MANAGER`
- `SYSTEM_ADMINISTRATOR`

Role descriptions are defined in the project overview. New endpoints must add server-side authorization based on those documented responsibilities. A role in a JWT is not a substitute for endpoint authorization.

## Signing and validation

Tokens use RS256 and an RSA key pair. Set these environment variables in the Inventory service:

- `JWT_PRIVATE_KEY_BASE64`: Base64-encoded PKCS#8 RSA private key DER; keep it in a secret store.
- `JWT_PUBLIC_KEY_BASE64`: Base64-encoded X.509 SubjectPublicKeyInfo RSA public key DER.
- `JWT_ISSUER`: absolute HTTPS URL used as the JWT `iss` claim.
- `JWT_AUDIENCE`: expected audience claim, also configured in the API Gateway authorizer.
- `JWT_ACCESS_TOKEN_TTL`: optional ISO-8601 duration; defaults to `PT15M`.

RSA keys must be at least 2048 bits and the public/private moduli must match. The service accepts RS256 tokens only, and verifies signature, issuer, audience, and time claims. Do not use the local `.local` issuer in a deployed environment.

The service exposes `/.well-known/openid-configuration` and `/.well-known/jwks.json`. The discovery document publishes the issuer and JWKS URL; the JWKS response contains only the public RSA key. The issuer URL and both paths must be publicly reachable by API Gateway before enabling a native API Gateway JWT authorizer.

The repository contains no React application or Nginx configuration, so this response contract has not yet been checked against a frontend implementation. Preserve the frontend and verify its expected token storage and response handling when its source is available.
