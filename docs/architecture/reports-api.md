# Dashboard and reports API

## `GET /api/v1/dashboard/summary`

Available to authenticated users. Requires `X-Branch-Id` for staff/managers and checks membership through the branch access service. Administrators can pass an active branch ID or omit the header to aggregate all inventory locations. Returns `totalProducts`, `totalCategories`, `lowStockProducts`, `outOfStockProducts`, `branchId`, `replenishment` (first five low/out positions), and `asOf`. Catalogue count is distinct shared products; low/out counts are branch stock positions (global admin totals may count the same catalogue product once per branch).

## `GET /api/v1/reports`

Manager and system administrator only. Uses the selected accessible branch; system administrators may omit `X-Branch-Id` for global totals.

Query parameters:

- `days`: movement lookback, 1–365, default 30.
- `bucket`: `day` or `week`, default `week`.
- `deadStockDays`: inactivity threshold, 1–3650, default 60.

The response includes:

- `summary`: catalogue and low/out stock counts.
- `inventoryValue`: sum of `quantity_on_hand * unit_price` across stock positions in scope.
- `movementTrend`: grouped movement deltas as inbound positive quantities and outbound absolute negative quantities.
- `valuationByCategory`: active SKU counts and stock value per category.
- `replenishment`: in-scope positions at or below minimum, with `reorderQuantity = max(minimum - onHand, 0)` and low/out status.
- `deadStock` and `deadStockValue`: positive on-hand positions with no movement during the selected inactivity window; items with no recorded movement are included.
- `asOf`, `branchId`, and the effective period values.

All values derive from Inventory's authoritative database. This schema has no sales, purchase lead-time, currency, or cost-of-goods data, so reports intentionally omit sales velocity, currency labels, turnover ratio, runway prediction, and at-risk revenue rather than inventing them. The UI presents monetary amounts as neutral numeric value until a currency is part of the product model.
