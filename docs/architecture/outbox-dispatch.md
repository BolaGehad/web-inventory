# Inventory outbox dispatch contract

Stock threshold transitions, including recovery above the configured minimum, create the inventory outbox row in the same transaction as the stock balance and movement. The outbox row UUID is the notification event's stable `eventId`; every retry sends the same payload and ID. The Inventory service includes the active users assigned to that branch and active system administrators in `recipientUserIds`, so the Notification Lambda does not query `inventory_db`. Migration V5 backfills recipients into pending events created before this contract.

The Inventory dispatcher claims due `PENDING` rows using `FOR UPDATE SKIP LOCKED` and a time-limited lease. It commits the claim before invoking Lambda, so no database transaction is held over network I/O. A crashed worker's `IN_FLIGHT` event becomes claimable after its lease expires. The claim token guards completion updates from stale workers.

AWS invocation uses Lambda `InvocationType=Event`. HTTP 202 means Lambda accepted the event, not that notification processing succeeded. Accepted events become `DISPATCHED`; delivery retries and failure destinations after acceptance belong to Lambda's asynchronous invocation configuration. Notification processing must deduplicate by `eventId` and recipient.

Failures before invocation acceptance increment `attempt_count` and retry after 5, 10, 20, 40, and 80 seconds. After five failed invocations, status becomes `FAILED` for operator reconciliation. Delays cap at five minutes for any future policy extension. A process crash after Lambda accepts but before the database status update can produce duplicate delivery; stable IDs and Lambda idempotency handle that unavoidable at-least-once behavior.

Dispatch is off unless `OUTBOX_DISPATCH_ENABLED=true`. AWS uses the default credential chain and `AWS_REGION`. Local SAM can be selected with `LAMBDA_ENDPOINT=http://localhost:3001`; SAM supports AWS SDK invocation through `sam local start-lambda`. Set `NOTIFICATION_LAMBDA_FUNCTION` to the logical function name in the SAM template. Tests keep dispatch disabled and use a fake `LambdaEventInvoker` where needed.

The dispatcher polls batches of 20 every five seconds with 60-second leases by default. Settings can be overridden with `OUTBOX_BATCH_SIZE`, `OUTBOX_POLL_DELAY_MS`, and `OUTBOX_LEASE_SECONDS`. Monitor counts/age of `PENDING`, expired `IN_FLIGHT`, and `FAILED` rows; this slice provides persistence and bounded retry, while dashboards, alerting, and reconciliation operations remain later work.
