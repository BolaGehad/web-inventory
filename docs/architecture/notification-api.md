# Notification Lambda and API contract

## Event processor

Inventory invokes `StockAlertEventHandler` asynchronously with a JSON stock transition payload. Required fields are `eventId`, `eventType=STOCK_THRESHOLD_TRANSITION`, `status` (`LOW_STOCK`, `OUT_OF_STOCK`, or `IN_STOCK`), branch metadata, product SKU/name, quantity/minimum, and `recipientUserIds` (UUIDs). Inventory includes active users assigned to the branch and active system administrators. The Notification service never reads `inventory_db`.

Each recipient is idempotent by `(event_id, recipient_user_id)`. In one `notification_db` transaction Lambda claims the processed-event key and inserts its in-app notification. A failed insert rolls back the idempotency row so Lambda's async retry can try again. Repeated delivery creates no duplicate item. Reading and resolving are separate flags/actions. This service sends no email/SMS/pager messages; those channels are outside current architecture scope.

The stock titles/messages use a small rule set for low stock, zero stock, and recovery above the threshold. API Gateway's JWT authorizer validates issuer, audience and signature using Inventory's public discovery/JWKS. `NotificationApiHandler` accepts the subject only from the authorizer context and scopes every query/update to that user. Direct invocation without authorizer claims is unauthorized.

## HTTP API

All routes are protected by the Inventory JWT authorizer. CloudFront forwards `/api/notifications/*` to this API Gateway HTTP API.

| Method and path | Behavior |
|---|---|
| `GET /api/notifications` | Returns `{ items, unreadCount }`, newest first. Optional `unreadOnly=true` and `limit` (1–100; default 50). |
| `GET /api/notifications/unread-count` | Returns `{ unreadCount }`. |
| `PATCH /api/notifications/{id}/read` | Sets `isRead=true` and `readAt`; does not resolve. |
| `PATCH /api/notifications/{id}/resolve` | Sets `isResolved=true` and `resolvedAt`; does not mark read. |

Notification fields include `id`, `eventId`, `eventType`, `title`, `message`, `productName`, `isRead`, `isResolved`, and ISO `createdAt`. An item belonging to another user returns 404. An absent/invalid token subject returns 401.

## AWS deployment contract

`services/notification-service/template.yaml` builds two Java 21 Lambda functions, an HTTP API JWT authorizer, notification DB VPC connectivity, and an SQS failure destination for the event processor. The Inventory runtime role needs `lambda:InvokeFunction` on the emitted processor ARN, with async `Event` invocation. Configure the Inventory JWT issuer and audience to match the Inventory service; issuer discovery and JWKS must be publicly reachable to API Gateway. Configure the RDS security group to allow the Lambda security group on the PostgreSQL port. Supply DB credentials through the deployment secret workflow; template parameters are `NoEcho` and are not checked-in credentials.

`sam local start-api` can exercise the API Lambda locally when the local notification database values are supplied. `sam local start-lambda` exposes the event processor to the Inventory dispatcher's SDK endpoint override. Production async failures are retried twice by Lambda and sent to the configured SQS queue; monitor and reconcile that queue operationally.
