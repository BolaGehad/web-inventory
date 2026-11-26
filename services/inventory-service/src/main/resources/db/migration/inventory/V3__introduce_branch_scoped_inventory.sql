CREATE TABLE branches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(32) NOT NULL,
    name VARCHAR(120) NOT NULL,
    address VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_branches_code_ci ON branches (LOWER(code));
CREATE UNIQUE INDEX uq_branches_name_ci ON branches (LOWER(name));

CREATE TABLE user_branches (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    branch_id UUID NOT NULL REFERENCES branches (id) ON DELETE RESTRICT,
    assigned_by_user_id UUID REFERENCES users (id) ON DELETE SET NULL,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, branch_id)
);

CREATE INDEX idx_user_branches_branch_user ON user_branches (branch_id, user_id);

-- Existing V2 data represents one global inventory scope. Preserve it in a
-- clearly named compatibility branch instead of discarding stock history.
INSERT INTO branches (code, name)
SELECT 'MAIN', 'Main Branch'
WHERE EXISTS (SELECT 1 FROM users)
   OR EXISTS (SELECT 1 FROM products)
   OR EXISTS (SELECT 1 FROM stock_movements);

CREATE TABLE branch_inventory (
    branch_id UUID NOT NULL REFERENCES branches (id) ON DELETE RESTRICT,
    product_id UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity_on_hand NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (quantity_on_hand >= 0),
    minimum_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (minimum_quantity >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (branch_id, product_id)
);

INSERT INTO branch_inventory (branch_id, product_id, quantity_on_hand, minimum_quantity)
SELECT b.id, p.id, p.quantity_on_hand, p.minimum_quantity
FROM products p
CROSS JOIN branches b
WHERE b.code = 'MAIN';

ALTER TABLE stock_movements ADD COLUMN branch_id UUID;

UPDATE stock_movements sm
SET branch_id = b.id
FROM branches b
WHERE b.code = 'MAIN';

ALTER TABLE stock_movements ALTER COLUMN branch_id SET NOT NULL;
ALTER TABLE stock_movements
    ADD CONSTRAINT fk_stock_movements_branch_product
    FOREIGN KEY (branch_id, product_id)
    REFERENCES branch_inventory (branch_id, product_id)
    ON DELETE RESTRICT;

CREATE INDEX idx_stock_movements_branch_occurred ON stock_movements (branch_id, occurred_at DESC);

INSERT INTO user_branches (user_id, branch_id)
SELECT DISTINCT u.id, b.id
FROM users u
JOIN user_roles ur ON ur.user_id = u.id
JOIN roles r ON r.id = ur.role_id
CROSS JOIN branches b
WHERE r.name IN ('INVENTORY_STAFF', 'INVENTORY_MANAGER')
  AND b.code = 'MAIN'
  AND NOT EXISTS (
      SELECT 1
      FROM user_roles admin_ur
      JOIN roles admin_role ON admin_role.id = admin_ur.role_id
      WHERE admin_ur.user_id = u.id
        AND admin_role.name = 'SYSTEM_ADMINISTRATOR'
  );

DROP INDEX idx_products_stock_threshold;
ALTER TABLE products DROP COLUMN quantity_on_hand;
ALTER TABLE products DROP COLUMN minimum_quantity;
