# Branch Inventory and Access Contract

## Domain boundary

- Branches are first-class inventory locations.
- Product and category records are shared across branches.
- `branch_inventory` owns on-hand quantity and minimum quantity for a `(branch_id, product_id)` pair.
- Each staff or manager account is assigned one or more branches. A user without an assignment cannot access branch inventory.
- `SYSTEM_ADMINISTRATOR` has global branch scope and does not need a membership row.
- A stock movement records its branch explicitly and must reference an existing `(branch_id, product_id)` inventory row.
- Cross-branch transfers are outside the current scope; they require explicit business rules.

## Inventory API

- `GET /api/v1/branches` returns active branches the authenticated user may access. System administrators can request inactive branches for administration.
- `GET /api/v1/branches/{branchId}` returns a branch only when the user has access; non-member lookup is concealed as not found.
- `POST /api/v1/branches` and `PATCH /api/v1/branches/{branchId}` are restricted to `SYSTEM_ADMINISTRATOR`.
- Listing branch memberships for the forthcoming user-management screen is deferred to the user-management API slice.
- `PUT /api/v1/users/{userId}/branches` replaces that user's branch assignments and is restricted to `SYSTEM_ADMINISTRATOR`.
- Future product inventory, stock, movement, dashboard, and report requests carry `X-Branch-Id`. Inventory validates the requested branch against the JWT subject and current membership on every request. A client-supplied branch ID is never treated as authorization.
- The React client stores the selected branch ID in session state and sends it as `X-Branch-Id`; each API request remains independently authorized.

## Migration behavior

V3 introduces branch tables and moves inventory quantities out of the shared `products` catalogue. If V2 data contains users, products, or movements, the migration creates a `MAIN` / `Main Branch` compatibility location, copies existing quantities and movements into that branch, and assigns legacy staff/managers to it. Existing system administrators remain global. A clean database starts with no branch; a system administrator creates the first branch. The old quantity columns are removed after backfill.
