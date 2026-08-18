CREATE TABLE IF NOT EXISTS app_health (
  id BIGSERIAL PRIMARY KEY,
  module VARCHAR(80) NOT NULL,
  status VARCHAR(40) NOT NULL,
  checked_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS audit_events (
  id BIGSERIAL PRIMARY KEY,
  actor VARCHAR(160),
  action VARCHAR(160) NOT NULL,
  entity_name VARCHAR(120),
  entity_id VARCHAR(80),
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS app_users (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(160) NOT NULL,
  email VARCHAR(160) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(80) NOT NULL DEFAULT 'ADMINISTRATEUR',
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
  photo_path VARCHAR(255),
  last_login_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

ALTER TABLE app_users ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS photo_path VARCHAR(255);

CREATE TABLE IF NOT EXISTS app_roles (
  code VARCHAR(80) PRIMARY KEY,
  nom VARCHAR(120) UNIQUE NOT NULL,
  protected_role BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS app_role_permissions (
  role_code VARCHAR(80) NOT NULL REFERENCES app_roles(code) ON DELETE CASCADE,
  permission VARCHAR(100) NOT NULL,
  PRIMARY KEY (role_code, permission)
);

INSERT INTO app_roles(code, nom, protected_role) VALUES
  ('ADMINISTRATEUR', 'Administrateur', TRUE),
  ('COMMERCIAL', 'Commercial', TRUE),
  ('RESPONSABLE_STOCK', 'Responsable stock', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO app_role_permissions(role_code, permission)
SELECT 'ADMINISTRATEUR', permission FROM (VALUES
  ('DASHBOARD_VIEW'),('DASHBOARD_EXPORT'),('AI_USE'),('AUDIT_VIEW'),('AUDIT_EXPORT'),
  ('USERS_VIEW'),('USERS_MANAGE'),('PRODUCTS_VIEW'),('PRODUCTS_MANAGE'),
  ('CATEGORIES_VIEW'),('CATEGORIES_MANAGE'),('SUPPLIERS_VIEW'),('SUPPLIERS_MANAGE'),
  ('CLIENTS_VIEW'),('CLIENTS_MANAGE'),('STOCK_VIEW'),('STOCK_EXPORT'),
  ('MOVEMENTS_VIEW'),('MOVEMENTS_MANAGE'),('WAREHOUSES_VIEW'),('WAREHOUSES_MANAGE'),
  ('SALES_VIEW'),('SALES_MANAGE'),('SALES_EXPORT'),('PURCHASES_VIEW'),
  ('PURCHASES_MANAGE'),('PURCHASES_EXPORT'),('FINANCE_VIEW'),('FINANCE_MANAGE'),
  ('FINANCE_EXPORT'),('SHIPMENTS_VIEW'),('SHIPMENTS_MANAGE')
) AS permissions(permission)
ON CONFLICT (role_code, permission) DO NOTHING;

INSERT INTO app_role_permissions(role_code, permission) VALUES
  ('COMMERCIAL','DASHBOARD_VIEW'),('COMMERCIAL','DASHBOARD_EXPORT'),('COMMERCIAL','AI_USE'),
  ('COMMERCIAL','PRODUCTS_VIEW'),('COMMERCIAL','CLIENTS_VIEW'),('COMMERCIAL','CLIENTS_MANAGE'),
  ('COMMERCIAL','SALES_VIEW'),('COMMERCIAL','SALES_MANAGE'),('COMMERCIAL','SALES_EXPORT'),
  ('RESPONSABLE_STOCK','DASHBOARD_VIEW'),('RESPONSABLE_STOCK','DASHBOARD_EXPORT'),('RESPONSABLE_STOCK','AI_USE'),
  ('RESPONSABLE_STOCK','PRODUCTS_VIEW'),('RESPONSABLE_STOCK','PRODUCTS_MANAGE'),
  ('RESPONSABLE_STOCK','CATEGORIES_VIEW'),('RESPONSABLE_STOCK','CATEGORIES_MANAGE'),
  ('RESPONSABLE_STOCK','SUPPLIERS_VIEW'),('RESPONSABLE_STOCK','SUPPLIERS_MANAGE'),
  ('RESPONSABLE_STOCK','STOCK_VIEW'),('RESPONSABLE_STOCK','STOCK_EXPORT'),
  ('RESPONSABLE_STOCK','MOVEMENTS_VIEW'),('RESPONSABLE_STOCK','MOVEMENTS_MANAGE'),
  ('RESPONSABLE_STOCK','WAREHOUSES_VIEW'),('RESPONSABLE_STOCK','WAREHOUSES_MANAGE'),
  ('RESPONSABLE_STOCK','PURCHASES_VIEW')
ON CONFLICT (role_code, permission) DO NOTHING;

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT REFERENCES app_users(id) ON DELETE CASCADE,
  email VARCHAR(160) NOT NULL,
  reset_token VARCHAR(120) UNIQUE NOT NULL,
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS login_events (
  id BIGSERIAL PRIMARY KEY,
  email VARCHAR(160) NOT NULL,
  status VARCHAR(40) NOT NULL,
  message VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

INSERT INTO app_health(module, status)
SELECT 'erp-intelligent', 'READY'
WHERE NOT EXISTS (SELECT 1 FROM app_health WHERE module = 'erp-intelligent');

CREATE TABLE IF NOT EXISTS categories (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(120) UNIQUE NOT NULL,
  description TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS sub_categories (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(120) NOT NULL,
  category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL,
  UNIQUE (nom, category_id)
);

CREATE TABLE IF NOT EXISTS brands (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(120) UNIQUE NOT NULL
);

CREATE TABLE IF NOT EXISTS units (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(40) UNIQUE NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(80) UNIQUE NOT NULL,
  code_barre VARCHAR(80),
  designation VARCHAR(180) NOT NULL,
  description TEXT,
  image VARCHAR(255),
  prix_achat NUMERIC(14,2) NOT NULL DEFAULT 0,
  prix_vente NUMERIC(14,2) NOT NULL DEFAULT 0,
  stock_actuel NUMERIC(14,2) NOT NULL DEFAULT 0,
  stock_minimum NUMERIC(14,2) NOT NULL DEFAULT 0,
  stock_maximum NUMERIC(14,2) NOT NULL DEFAULT 0,
  unit_id BIGINT REFERENCES units(id) ON DELETE SET NULL,
  category_id BIGINT REFERENCES categories(id) ON DELETE RESTRICT,
  sub_category_id BIGINT REFERENCES sub_categories(id) ON DELETE SET NULL,
  brand_id BIGINT REFERENCES brands(id) ON DELETE SET NULL,
  fournisseur_principal VARCHAR(180),
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS warehouses (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(160) NOT NULL,
  adresse TEXT,
  capacite NUMERIC(14,2)
);

-- Quantites reellement disponibles par produit et par depot.  Le stock global
-- du produit reste une projection utile aux anciens ecrans et aux alertes.
CREATE TABLE IF NOT EXISTS warehouse_stocks (
  warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE CASCADE,
  product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  quantity NUMERIC(14,2) NOT NULL DEFAULT 0,
  PRIMARY KEY (warehouse_id, product_id),
  CHECK (quantity >= 0)
);

CREATE TABLE IF NOT EXISTS stock_movements (
  id BIGSERIAL PRIMARY KEY,
  type VARCHAR(40) NOT NULL,
  product_id BIGINT REFERENCES products(id) ON DELETE SET NULL,
  produit VARCHAR(180),
  quantite NUMERIC(14,2) NOT NULL DEFAULT 0,
  movement_date DATE NOT NULL DEFAULT CURRENT_DATE,
  utilisateur VARCHAR(160)
);

ALTER TABLE stock_movements ADD COLUMN IF NOT EXISTS warehouse_id BIGINT REFERENCES warehouses(id) ON DELETE SET NULL;

CREATE TABLE IF NOT EXISTS clients (
  id BIGSERIAL PRIMARY KEY,
  nom_societe VARCHAR(180) NOT NULL,
  ice VARCHAR(40),
  adresse TEXT,
  telephone VARCHAR(60),
  email VARCHAR(160),
  pays VARCHAR(80),
  ville VARCHAR(80),
  plafond_credit NUMERIC(14,2) NOT NULL DEFAULT 0
);

ALTER TABLE clients ADD COLUMN IF NOT EXISTS logo_path VARCHAR(255);

CREATE TABLE IF NOT EXISTS suppliers (
  id BIGSERIAL PRIMARY KEY,
  raison_sociale VARCHAR(180) NOT NULL,
  ice VARCHAR(40),
  identifiant_fiscal VARCHAR(40),
  rc VARCHAR(40),
  adresse TEXT,
  telephone VARCHAR(60),
  email VARCHAR(160),
  pays VARCHAR(80),
  ville VARCHAR(80)
);

ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS logo_path VARCHAR(255);

CREATE TABLE IF NOT EXISTS sales_orders (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(80) UNIQUE NOT NULL,
  client VARCHAR(180),
  statut VARCHAR(60) NOT NULL,
  total NUMERIC(14,2) NOT NULL DEFAULT 0,
  order_date DATE NOT NULL DEFAULT CURRENT_DATE,
  stock_applied BOOLEAN NOT NULL DEFAULT FALSE
);
ALTER TABLE sales_orders ADD COLUMN IF NOT EXISTS warehouse_id BIGINT REFERENCES warehouses(id) ON DELETE SET NULL;

CREATE TABLE IF NOT EXISTS purchase_orders (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(80) UNIQUE NOT NULL,
  fournisseur VARCHAR(180),
  statut VARCHAR(60) NOT NULL,
  total NUMERIC(14,2) NOT NULL DEFAULT 0,
  order_date DATE NOT NULL DEFAULT CURRENT_DATE,
  stock_applied BOOLEAN NOT NULL DEFAULT FALSE
);
ALTER TABLE purchase_orders ADD COLUMN IF NOT EXISTS warehouse_id BIGINT REFERENCES warehouses(id) ON DELETE SET NULL;

ALTER TABLE sales_orders ADD COLUMN IF NOT EXISTS stock_applied BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE purchase_orders ADD COLUMN IF NOT EXISTS stock_applied BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS sales_order_lines (
  id BIGSERIAL PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES sales_orders(id) ON DELETE CASCADE,
  product_id BIGINT REFERENCES products(id) ON DELETE SET NULL,
  designation VARCHAR(180),
  quantite NUMERIC(14,2) NOT NULL DEFAULT 0,
  prix_unitaire NUMERIC(14,2) NOT NULL DEFAULT 0,
  remise NUMERIC(14,2) NOT NULL DEFAULT 0,
  tva NUMERIC(14,2) NOT NULL DEFAULT 0,
  total_ligne NUMERIC(14,2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
  id BIGSERIAL PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
  product_id BIGINT REFERENCES products(id) ON DELETE SET NULL,
  designation VARCHAR(180),
  quantite NUMERIC(14,2) NOT NULL DEFAULT 0,
  prix_unitaire NUMERIC(14,2) NOT NULL DEFAULT 0,
  remise NUMERIC(14,2) NOT NULL DEFAULT 0,
  tva NUMERIC(14,2) NOT NULL DEFAULT 0,
  total_ligne NUMERIC(14,2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS payments (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(80) UNIQUE NOT NULL,
  type VARCHAR(60) NOT NULL,
  montant NUMERIC(14,2) NOT NULL DEFAULT 0,
  statut VARCHAR(60) NOT NULL,
  partner_type VARCHAR(40),
  partner_name VARCHAR(180),
  order_type VARCHAR(40),
  order_id BIGINT,
  payment_date DATE NOT NULL DEFAULT CURRENT_DATE
);

ALTER TABLE payments ADD COLUMN IF NOT EXISTS partner_type VARCHAR(40);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS partner_name VARCHAR(180);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS order_type VARCHAR(40);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS order_id BIGINT;
ALTER TABLE payments ADD COLUMN IF NOT EXISTS payment_date DATE NOT NULL DEFAULT CURRENT_DATE;

CREATE TABLE IF NOT EXISTS shipments (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(80) UNIQUE NOT NULL,
  mode VARCHAR(60) NOT NULL,
  port VARCHAR(120),
  statut VARCHAR(60) NOT NULL,
  eta DATE
);

CREATE INDEX IF NOT EXISTS idx_products_reference ON products(reference);
CREATE INDEX IF NOT EXISTS idx_products_category ON products(category_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_product ON stock_movements(product_id);
CREATE INDEX IF NOT EXISTS idx_sales_order_lines_order ON sales_order_lines(order_id);
CREATE INDEX IF NOT EXISTS idx_purchase_order_lines_order ON purchase_order_lines(order_id);

INSERT INTO categories(nom, description) VALUES
  ('PVC', 'Produits plastiques et PVC'),
  ('Sanitaire', 'Distribution sanitaire'),
  ('Import', 'Articles importes'),
  ('Export', 'Articles destines a l export')
ON CONFLICT (nom) DO NOTHING;

INSERT INTO brands(nom) VALUES ('Atlas Plast'), ('AquaPro'), ('Global Trade'), ('Demo')
ON CONFLICT (nom) DO NOTHING;

INSERT INTO units(nom) VALUES ('Piece'), ('Carton'), ('Kg'), ('Metre')
ON CONFLICT (nom) DO NOTHING;

INSERT INTO warehouses(nom, adresse, capacite)
SELECT 'Depot principal', 'Zone industrielle Tanger', 5000
WHERE NOT EXISTS (SELECT 1 FROM warehouses WHERE nom = 'Depot principal');

INSERT INTO warehouses(nom, adresse, capacite)
SELECT 'Depot sanitaire', 'Casablanca', 2500
WHERE NOT EXISTS (SELECT 1 FROM warehouses WHERE nom = 'Depot sanitaire');

-- Migration idempotente des stocks historiques vers le depot principal.
INSERT INTO warehouse_stocks(warehouse_id, product_id, quantity)
SELECT w.id, p.id, p.stock_actuel
FROM warehouses w CROSS JOIN products p
WHERE w.nom = 'Depot principal' AND p.stock_actuel > 0
ON CONFLICT (warehouse_id, product_id) DO NOTHING;

UPDATE stock_movements SET warehouse_id = (SELECT id FROM warehouses WHERE nom = 'Depot principal' LIMIT 1)
WHERE warehouse_id IS NULL;
UPDATE sales_orders SET warehouse_id = (SELECT id FROM warehouses WHERE nom = 'Depot principal' LIMIT 1)
WHERE warehouse_id IS NULL;
UPDATE purchase_orders SET warehouse_id = (SELECT id FROM warehouses WHERE nom = 'Depot principal' LIMIT 1)
WHERE warehouse_id IS NULL;

INSERT INTO products(reference, designation, category_id, brand_id, unit_id, stock_actuel, stock_minimum, prix_achat, prix_vente)
SELECT 'PVC-TUBE-110', 'Tube PVC evacuation 110mm', c.id, b.id, u.id, 42, 20, 35, 58
FROM categories c, brands b, units u
WHERE c.nom = 'PVC' AND b.nom = 'Atlas Plast' AND u.nom = 'Piece'
ON CONFLICT (reference) DO NOTHING;

INSERT INTO products(reference, designation, category_id, brand_id, unit_id, stock_actuel, stock_minimum, prix_achat, prix_vente)
SELECT 'SAN-MIT-001', 'Mitigeur lavabo chromee', c.id, b.id, u.id, 8, 15, 180, 265
FROM categories c, brands b, units u
WHERE c.nom = 'Sanitaire' AND b.nom = 'AquaPro' AND u.nom = 'Piece'
ON CONFLICT (reference) DO NOTHING;

INSERT INTO products(reference, designation, category_id, brand_id, unit_id, stock_actuel, stock_minimum, prix_achat, prix_vente)
SELECT 'PVC-RAC-050', 'Raccord PVC pression 50mm', c.id, b.id, u.id, 120, 40, 7, 13
FROM categories c, brands b, units u
WHERE c.nom = 'PVC' AND b.nom = 'Atlas Plast' AND u.nom = 'Piece'
ON CONFLICT (reference) DO NOTHING;

INSERT INTO products(reference, designation, category_id, brand_id, unit_id, stock_actuel, stock_minimum, prix_achat, prix_vente)
SELECT 'IMP-POMPE-220', 'Pompe circulation import 220V', c.id, b.id, u.id, 6, 10, 420, 690
FROM categories c, brands b, units u
WHERE c.nom = 'Import' AND b.nom = 'Global Trade' AND u.nom = 'Piece'
ON CONFLICT (reference) DO NOTHING;

INSERT INTO stock_movements(type, produit, product_id, quantite, movement_date, utilisateur)
SELECT 'ENTREE', p.designation, p.id, 50, CURRENT_DATE - 4, 'Administrateur ERP'
FROM products p
WHERE p.reference = 'PVC-TUBE-110'
AND NOT EXISTS (SELECT 1 FROM stock_movements WHERE type = 'ENTREE' AND product_id = p.id);

INSERT INTO stock_movements(type, produit, product_id, quantite, movement_date, utilisateur)
SELECT 'SORTIE', p.designation, p.id, 12, CURRENT_DATE - 2, 'Administrateur ERP'
FROM products p
WHERE p.reference = 'SAN-MIT-001'
AND NOT EXISTS (SELECT 1 FROM stock_movements WHERE type = 'SORTIE' AND product_id = p.id);

INSERT INTO clients(nom_societe, ice, ville, plafond_credit)
SELECT 'Bati Nord SARL', '001458879000012', 'Tanger', 80000
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE nom_societe = 'Bati Nord SARL');

INSERT INTO suppliers(raison_sociale, ice, pays, ville)
SELECT 'Maroc Polymere', '002245619000044', 'Maroc', 'Casablanca'
WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE raison_sociale = 'Maroc Polymere');

INSERT INTO sales_orders(numero, client, statut, total, order_date)
SELECT 'VTE-2026-001', 'Bati Nord SARL', 'FACTUREE', 18750, CURRENT_DATE
WHERE NOT EXISTS (SELECT 1 FROM sales_orders WHERE numero = 'VTE-2026-001');

INSERT INTO sales_orders(numero, client, statut, total, order_date)
SELECT 'VTE-2026-002', 'Bati Nord SARL', 'EN_PREPARATION', 7400, CURRENT_DATE - 12
WHERE NOT EXISTS (SELECT 1 FROM sales_orders WHERE numero = 'VTE-2026-002');

INSERT INTO purchase_orders(numero, fournisseur, statut, total, order_date)
SELECT 'ACH-2026-001', 'Maroc Polymere', 'RECEPTIONNEE', 12300, CURRENT_DATE - 5
WHERE NOT EXISTS (SELECT 1 FROM purchase_orders WHERE numero = 'ACH-2026-001');

INSERT INTO payments(reference, type, montant, statut)
SELECT 'PAY-001', 'ENCAISSEMENT', 9000, 'EN_ATTENTE'
WHERE NOT EXISTS (SELECT 1 FROM payments WHERE reference = 'PAY-001');

INSERT INTO payments(reference, type, montant, statut)
SELECT 'PAY-002', 'DECAISSEMENT', 4500, 'VALIDE'
WHERE NOT EXISTS (SELECT 1 FROM payments WHERE reference = 'PAY-002');

INSERT INTO shipments(reference, mode, port, statut, eta)
SELECT 'IMP-2026-CN-001', 'MARITIME', 'Tanger Med', 'EN_TRANSIT', CURRENT_DATE + 9
WHERE NOT EXISTS (SELECT 1 FROM shipments WHERE reference = 'IMP-2026-CN-001');

INSERT INTO shipments(reference, mode, port, statut, eta)
SELECT 'EXP-2026-EU-004', 'TERRESTRE', 'Algeciras', 'DOCUMENTS_OK', CURRENT_DATE + 3
WHERE NOT EXISTS (SELECT 1 FROM shipments WHERE reference = 'EXP-2026-EU-004');

INSERT INTO warehouse_stocks(warehouse_id, product_id, quantity)
SELECT w.id, p.id, p.stock_actuel
FROM warehouses w CROSS JOIN products p
WHERE w.nom = 'Depot principal' AND p.stock_actuel > 0
ON CONFLICT (warehouse_id, product_id) DO NOTHING;
