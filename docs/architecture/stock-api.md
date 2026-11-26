# Stock Operations and Movement API Contract

## Endpoints

| Method | Path | Context | Behavior |
|---|---|---|---|
| POST | `/api/v1/stock-movements` | `X-Branch-Id`, bearer JWT | Atomically update branch stock, append movement, and create a threshold outbox event when entering low/out-of-stock |
| GET | `/api/v1/stock-movements?productId={id}&limit=100` | `X-Branch-Id`, bearer JWT | Return newest movements for the authorized branch; limit is 1–200 |

The POST body is `{ "productId": "uuid", "movementType": "STOCK_IN|STOCK_OUT|ADJUSTMENT", "quantity": 1.250, "reference": "optional", "reason": "optional except adjustment" }`. Stock-in/out accept positive quantities and store positive/negative deltas respectively. Adjustment accepts a signed nonzero delta and requires a reason. All quantities have at most three decimal places and fit `NUMERIC(14,3)`. A request that would result in a negative on-hand amount returns conflict and changes nothing.

Movement history includes branch, product/SKU, actor, type, signed delta, before/after quantities, reference, reason, and occurrence time. The selected branch is looked up against the token subject on every write and read; an unassigned branch is concealed as not found.

## Transaction and concurrency

The service inserts an empty `(branch_id, product_id)` inventory row when a valid active product has no stock row, then locks that row `FOR UPDATE`. It recalculates against the locked quantity, updates it, inserts the movement, and inserts any outbox transition in one Spring-managed PostgreSQL transaction. A failed movement or outbox insert rolls the quantity update back. Concurrent writes serialize on the same branch/product row.

Threshold states are `OUT_OF_STOCK` at zero, `LOW_STOCK` when positive quantity is at or below the branch minimum, and `IN_STOCK` otherwise. The current policy writes `STOCK_THRESHOLD_TRANSITION` events when entering low/out-of-stock from a different state. Outbox delivery and notification recovery/recipient rules are separate roadmap decisions.
