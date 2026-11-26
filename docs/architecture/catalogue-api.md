# Shared Product Catalogue API Contract

## Catalogue ownership

- Products and categories are shared across all branches.
- Product on-hand quantity and reorder threshold are projected from `branch_inventory` for one authorized branch; they are not product attributes.
- Every product list/detail/update requires `X-Branch-Id`; the backend checks that branch is active and accessible to the authenticated subject. Product creation may omit it because the catalogue record is global; when supplied, an empty branch-inventory row is initialized for that branch.

## Endpoints

| Method | Path | Access | Behavior |
|---|---|---|---|
| GET | `/api/v1/categories` | Authenticated | Shared categories with product counts |
| POST | `/api/v1/categories` | Manager or administrator | Create a category |
| PATCH | `/api/v1/categories/{id}` | Manager or administrator | Update provided category fields |
| GET | `/api/v1/products?search=...&includeInactive=false` | Authenticated + authorized branch context | Shared products with stock values for selected branch |
| GET | `/api/v1/products/{id}` | Authenticated + authorized branch context | Product details and selected-branch stock |
| POST | `/api/v1/products` | Manager or administrator | Create a global product; optional selected branch initializes zero stock row |
| PATCH | `/api/v1/products/{id}` | Manager or administrator + authorized branch context | Update product catalogue fields and active state |

Product create/update payload uses `categoryId`, `sku`, `name`, `description`, and non-negative `unitPrice`. SKU is trimmed and uppercased. Prices allow at most two decimal places and must fit PostgreSQL `NUMERIC(14,2)`. Category and product names are bounded to their database column lengths. Duplicate SKU/category names return conflict; invalid input returns bad request; missing entities and inaccessible branch scope return not found.

The React product screen reads `quantityOnHand`, `minimumQuantity`, `categoryName`, and `active` from each product response. Category screen reads `productCount`. Writes use the same camel-case field names and manager/admin visibility is reflected in the UI and enforced again by Spring Security.

## Database query safety

The selected branch is resolved from the trusted JWT subject and membership table on every branch-scoped operation. The request header is only a selector. Catalogue data stays global; branch quantities are joined by both product ID and validated branch ID. Database constraints remain the final guard for unique keys, foreign keys and numeric bounds.
