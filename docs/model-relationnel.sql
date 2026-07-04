CREATE TABLE app_users (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(160) NOT NULL,
  email VARCHAR(160) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(80) NOT NULL DEFAULT 'ADMINISTRATEUR',
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  last_login_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE password_reset_tokens (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT REFERENCES app_users(id) ON DELETE CASCADE,
  email VARCHAR(160) NOT NULL,
  reset_token VARCHAR(120) UNIQUE NOT NULL,
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE login_events (
  id BIGSERIAL PRIMARY KEY,
  email VARCHAR(160) NOT NULL,
  status VARCHAR(40) NOT NULL,
  message VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE categories (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(120) UNIQUE NOT NULL,
  description TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE brands (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(120) UNIQUE NOT NULL
);

CREATE TABLE units (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(40) UNIQUE NOT NULL
);

CREATE TABLE products (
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
  brand_id BIGINT REFERENCES brands(id) ON DELETE SET NULL,
  fournisseur_principal VARCHAR(180),
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE warehouses (
  id BIGSERIAL PRIMARY KEY,
  nom VARCHAR(160) NOT NULL,
  adresse TEXT,
  capacite NUMERIC(14,2)
);

CREATE TABLE stock_movements (
  id BIGSERIAL PRIMARY KEY,
  type VARCHAR(40) NOT NULL,
  product_id BIGINT REFERENCES products(id) ON DELETE SET NULL,
  produit VARCHAR(180),
  quantite NUMERIC(14,2) NOT NULL DEFAULT 0,
  movement_date DATE NOT NULL DEFAULT CURRENT_DATE,
  utilisateur VARCHAR(160)
);

CREATE TABLE clients (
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

CREATE TABLE suppliers (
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

CREATE TABLE sales_orders (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(80) UNIQUE NOT NULL,
  client VARCHAR(180),
  statut VARCHAR(60) NOT NULL,
  total NUMERIC(14,2) NOT NULL DEFAULT 0,
  order_date DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE purchase_orders (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(80) UNIQUE NOT NULL,
  fournisseur VARCHAR(180),
  statut VARCHAR(60) NOT NULL,
  total NUMERIC(14,2) NOT NULL DEFAULT 0,
  order_date DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE payments (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(80) UNIQUE NOT NULL,
  type VARCHAR(60) NOT NULL,
  montant NUMERIC(14,2) NOT NULL DEFAULT 0,
  statut VARCHAR(60) NOT NULL
);

CREATE TABLE shipments (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(80) UNIQUE NOT NULL,
  mode VARCHAR(60) NOT NULL,
  port VARCHAR(120),
  statut VARCHAR(60) NOT NULL,
  eta DATE
);

CREATE INDEX idx_products_reference ON products(reference);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_stock_movements_product ON stock_movements(product_id);
