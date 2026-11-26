# Administrative user management API

All endpoints require `SYSTEM_ADMINISTRATOR` and use Inventory's `users`, `user_roles`, `roles`, and `user_branches` tables.

| Method/path | Behavior |
|---|---|
| `GET /api/v1/users` | Lists account name, email, enabled state, canonical role, and assigned branches. |
| `POST /api/v1/users` | Creates an account with `displayName`, `email`, `password`, `role`, and optional `branchIds`. |
| `PATCH /api/v1/users/{id}` | Updates any supplied `displayName`, `role`, `enabled`, and/or `branchIds`. |
| `PUT /api/v1/users/{id}/branches` | Replaces branch assignments (existing endpoint). |

Canonical role values are `INVENTORY_STAFF`, `INVENTORY_MANAGER`, and `SYSTEM_ADMINISTRATOR`. Staff/managers must have one or more active branch assignments. Administrators are globally scoped and may have no branch assignment. Account email is lowercased before persistence; the initial password must be 12–72 characters and is encoded by the configured Spring Security `PasswordEncoder` before it reaches the database. Disabled accounts cannot authenticate.

The schema and infrastructure currently implement no invitation token, email delivery, mandatory password reset, employee ID, or 2FA. The administrator supplies an initial password and shares it through an organization-approved secure channel. The UI states this explicitly; it does not claim to send an invite. Self-demotion/deactivation and removal of the last active administrator are rejected.
