package ma.pfe.erp.catalog;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class PersistentErpService {
    private final JdbcTemplate jdbc;

    public PersistentErpService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> categories() {
        return jdbc.queryForList("""
                SELECT id, nom, description, created_at AS "createdAt"
                FROM categories
                ORDER BY nom
                """);
    }

    public Map<String, Object> addCategory(Map<String, Object> payload) {
        var nom = text(payload.get("nom"));
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        }
        var description = text(payload.get("description"));
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO categories(nom, description) VALUES (?, ?)",
                    new String[]{"id"});
            ps.setString(1, nom);
            ps.setString(2, description.isBlank() ? null : description);
            return ps;
        }, keyHolder);
        return categoryById(generatedId(keyHolder));
    }

    public Map<String, Object> updateCategory(long id, Map<String, Object> payload) {
        var nom = text(payload.get("nom"));
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        }
        jdbc.update("UPDATE categories SET nom = ?, description = ? WHERE id = ?",
                nom, emptyToNull(text(payload.get("description"))), id);
        return categoryById(id);
    }

    public void deleteCategory(long id) {
        var count = jdbc.queryForObject("SELECT COUNT(*) FROM products WHERE category_id = ?", Integer.class, id);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("Impossible de supprimer une categorie utilisee par des produits");
        }
        jdbc.update("DELETE FROM categories WHERE id = ?", id);
    }

    public Map<String, Object> categoryById(long id) {
        return jdbc.queryForMap("""
                SELECT id, nom, description, created_at AS "createdAt"
                FROM categories
                WHERE id = ?
                """, id);
    }

    public List<Map<String, Object>> products() {
        return products(null, null, null);
    }

    public List<Map<String, Object>> products(String search, Long categoryId, Boolean lowStock) {
        var sql = new StringBuilder("""
                SELECT p.id,
                       p.reference,
                       p.code_barre AS "codeBarre",
                       p.designation,
                       p.description,
                       p.image,
                       p.prix_achat AS "prixAchat",
                       p.prix_vente AS "prixVente",
                       p.stock_actuel AS "stockActuel",
                       p.stock_minimum AS "stockMinimum",
                       p.stock_maximum AS "stockMaximum",
                       p.category_id AS "categoryId",
                       c.nom AS categorie,
                       p.brand_id AS "brandId",
                       b.nom AS marque,
                       p.unit_id AS "unitId",
                       u.nom AS unite,
                       p.fournisseur_principal AS "fournisseurPrincipal",
                       p.created_at AS "createdAt"
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id
                LEFT JOIN brands b ON b.id = p.brand_id
                LEFT JOIN units u ON u.id = p.unit_id
                """);
        var params = new java.util.ArrayList<Object>();
        var filters = new java.util.ArrayList<String>();
        if (search != null && !search.isBlank()) {
            filters.add("(lower(p.reference) LIKE ? OR lower(p.designation) LIKE ? OR lower(COALESCE(c.nom, '')) LIKE ?)");
            var value = "%" + search.toLowerCase().trim() + "%";
            params.add(value);
            params.add(value);
            params.add(value);
        }
        if (categoryId != null) {
            filters.add("p.category_id = ?");
            params.add(categoryId);
        }
        if (Boolean.TRUE.equals(lowStock)) {
            filters.add("p.stock_actuel <= p.stock_minimum");
        }
        if (!filters.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", filters));
        }
        sql.append(" ORDER BY p.created_at DESC, p.id DESC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    public Map<String, Object> addProduct(ProductRequest product) {
        var reference = text(product.reference());
        var designation = text(product.designation());
        if (reference.isBlank() || designation.isBlank()) {
            throw new IllegalArgumentException("Reference et designation sont obligatoires");
        }
        var categoryId = product.categoryId();
        if (categoryId == null && product.categorie() != null) {
            categoryId = findOrCreateCategory(text(product.categorie()));
        }
        var brandId = findOrCreateBrand(textOrDefault(product.marque(), "Demo"));
        var unitId = findOrCreateUnit(textOrDefault(product.unite(), "Piece"));
        var keyHolder = new GeneratedKeyHolder();
        Long finalCategoryId = categoryId;
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO products(reference, designation, description, prix_achat, prix_vente,
                                         stock_actuel, stock_minimum, stock_maximum, category_id, brand_id, unit_id,
                                         fournisseur_principal)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            ps.setString(1, reference);
            ps.setString(2, designation);
            ps.setString(3, emptyToNull(text(product.description())));
            ps.setBigDecimal(4, decimal(product.prixAchat()));
            ps.setBigDecimal(5, decimal(product.prixVente()));
            ps.setBigDecimal(6, decimal(product.stockActuel()));
            ps.setBigDecimal(7, decimal(product.stockMinimum()));
            ps.setBigDecimal(8, decimal(product.stockMaximum()));
            if (finalCategoryId == null) ps.setObject(9, null); else ps.setLong(9, finalCategoryId);
            ps.setLong(10, brandId);
            ps.setLong(11, unitId);
            ps.setString(12, emptyToNull(text(product.fournisseurPrincipal())));
            return ps;
        }, keyHolder);
        return productById(generatedId(keyHolder));
    }

    public Map<String, Object> updateProduct(long id, ProductRequest product) {
        var reference = text(product.reference());
        var designation = text(product.designation());
        if (reference.isBlank() || designation.isBlank()) {
            throw new IllegalArgumentException("Reference et designation sont obligatoires");
        }
        var categoryId = product.categoryId();
        var brandId = findOrCreateBrand(textOrDefault(product.marque(), "Demo"));
        var unitId = findOrCreateUnit(textOrDefault(product.unite(), "Piece"));
        jdbc.update("""
                UPDATE products
                SET reference = ?, designation = ?, description = ?, prix_achat = ?, prix_vente = ?,
                    stock_actuel = ?, stock_minimum = ?, stock_maximum = ?, category_id = ?,
                    brand_id = ?, unit_id = ?, fournisseur_principal = ?
                WHERE id = ?
                """,
                reference,
                designation,
                emptyToNull(text(product.description())),
                decimal(product.prixAchat()),
                decimal(product.prixVente()),
                decimal(product.stockActuel()),
                decimal(product.stockMinimum()),
                decimal(product.stockMaximum()),
                categoryId,
                brandId,
                unitId,
                emptyToNull(text(product.fournisseurPrincipal())),
                id);
        return productById(id);
    }

    public void deleteProduct(long id) {
        var movements = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE product_id = ?", Integer.class, id);
        if (movements != null && movements > 0) {
            throw new IllegalArgumentException("Impossible de supprimer un produit avec des mouvements de stock");
        }
        jdbc.update("DELETE FROM products WHERE id = ?", id);
    }

    public Map<String, Object> productById(long id) {
        return jdbc.queryForMap("""
                SELECT p.id, p.reference, p.code_barre AS "codeBarre", p.designation, p.description,
                       p.prix_achat AS "prixAchat", p.prix_vente AS "prixVente",
                       p.stock_actuel AS "stockActuel", p.stock_minimum AS "stockMinimum",
                       p.stock_maximum AS "stockMaximum", p.category_id AS "categoryId",
                       c.nom AS categorie, p.brand_id AS "brandId", b.nom AS marque,
                       p.unit_id AS "unitId", u.nom AS unite, p.fournisseur_principal AS "fournisseurPrincipal"
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id
                LEFT JOIN brands b ON b.id = p.brand_id
                LEFT JOIN units u ON u.id = p.unit_id
                WHERE p.id = ?
                """, id);
    }

    public List<Map<String, Object>> stockMovements() {
        return jdbc.queryForList("""
                SELECT sm.id, sm.type, COALESCE(p.designation, sm.produit) AS produit, sm.quantite,
                       sm.movement_date AS date, sm.utilisateur, sm.product_id AS "productId"
                FROM stock_movements sm
                LEFT JOIN products p ON p.id = sm.product_id
                ORDER BY sm.movement_date DESC, sm.id DESC
                """);
    }

    public Map<String, Object> addStockMovement(StockMovementRequest movement) {
        var productId = movement.productId();
        var quantite = decimal(movement.quantite());
        var type = textOrDefault(movement.type(), "ENTREE").toUpperCase();
        if (productId != null) {
            var delta = type.equals("SORTIE") ? quantite.negate() : quantite;
            jdbc.update("UPDATE products SET stock_actuel = stock_actuel + ? WHERE id = ?", delta, productId);
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO stock_movements(type, product_id, produit, quantite, movement_date, utilisateur)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            ps.setString(1, type);
            if (productId == null) ps.setObject(2, null); else ps.setLong(2, productId);
            ps.setString(3, emptyToNull(text(movement.produit())));
            ps.setBigDecimal(4, quantite);
            ps.setDate(5, Date.valueOf(LocalDate.now()));
            ps.setString(6, textOrDefault(movement.utilisateur(), "Administrateur ERP"));
            return ps;
        }, keyHolder);
        return jdbc.queryForMap("SELECT id, type, produit, quantite, movement_date AS date FROM stock_movements WHERE id = ?",
                generatedId(keyHolder));
    }

    public List<Map<String, Object>> alerts() {
        return jdbc.queryForList("""
                SELECT p.id, p.reference, p.designation, p.stock_actuel AS "stockActuel",
                       p.stock_minimum AS "stockMinimum", c.nom AS categorie
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id
                WHERE p.stock_actuel <= p.stock_minimum
                ORDER BY p.stock_actuel ASC
                """);
    }

    public List<Map<String, Object>> warehouses() {
        return jdbc.queryForList("""
                SELECT id, nom, adresse, capacite
                FROM warehouses
                ORDER BY nom
                """);
    }

    public Map<String, Object> addWarehouse(WarehouseRequest warehouse) {
        var nom = text(warehouse.nom());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du depot est obligatoire");
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO warehouses(nom, adresse, capacite) VALUES (?, ?, ?)",
                    new String[]{"id"});
            ps.setString(1, nom);
            ps.setString(2, emptyToNull(text(warehouse.adresse())));
            ps.setBigDecimal(3, decimal(warehouse.capacite()));
            return ps;
        }, keyHolder);
        return warehouseById(generatedId(keyHolder));
    }

    public Map<String, Object> updateWarehouse(long id, WarehouseRequest warehouse) {
        var nom = text(warehouse.nom());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du depot est obligatoire");
        }
        jdbc.update("UPDATE warehouses SET nom = ?, adresse = ?, capacite = ? WHERE id = ?",
                nom, emptyToNull(text(warehouse.adresse())), decimal(warehouse.capacite()), id);
        return warehouseById(id);
    }

    public Map<String, Object> warehouseById(long id) {
        return jdbc.queryForMap("SELECT id, nom, adresse, capacite FROM warehouses WHERE id = ?", id);
    }

    public List<Map<String, Object>> clients() {
        return jdbc.queryForList("""
                SELECT id, nom_societe AS "nomSociete", ice, adresse, telephone, email, pays, ville,
                       plafond_credit AS "plafondCredit"
                FROM clients
                ORDER BY nom_societe
                """);
    }

    public Map<String, Object> addClient(ClientRequest client) {
        var nom = text(client.nomSociete());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO clients(nom_societe, ice, adresse, telephone, email, pays, ville, plafond_credit)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            ps.setString(1, nom);
            ps.setString(2, emptyToNull(text(client.ice())));
            ps.setString(3, emptyToNull(text(client.adresse())));
            ps.setString(4, emptyToNull(text(client.telephone())));
            ps.setString(5, emptyToNull(text(client.email())));
            ps.setString(6, emptyToNull(text(client.pays())));
            ps.setString(7, emptyToNull(text(client.ville())));
            ps.setBigDecimal(8, decimal(client.plafondCredit()));
            return ps;
        }, keyHolder);
        return clientById(generatedId(keyHolder));
    }

    public Map<String, Object> updateClient(long id, ClientRequest client) {
        var nom = text(client.nomSociete());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        jdbc.update("""
                UPDATE clients
                SET nom_societe = ?, ice = ?, adresse = ?, telephone = ?, email = ?, pays = ?, ville = ?, plafond_credit = ?
                WHERE id = ?
                """,
                nom, emptyToNull(text(client.ice())), emptyToNull(text(client.adresse())),
                emptyToNull(text(client.telephone())), emptyToNull(text(client.email())),
                emptyToNull(text(client.pays())), emptyToNull(text(client.ville())),
                decimal(client.plafondCredit()), id);
        return clientById(id);
    }

    public Map<String, Object> clientById(long id) {
        return jdbc.queryForMap("""
                SELECT id, nom_societe AS "nomSociete", ice, adresse, telephone, email, pays, ville,
                       plafond_credit AS "plafondCredit"
                FROM clients
                WHERE id = ?
                """, id);
    }

    public List<Map<String, Object>> suppliers() {
        return jdbc.queryForList("""
                SELECT id, raison_sociale AS "raisonSociale", ice, identifiant_fiscal AS "if", rc,
                       adresse, telephone, email, pays, ville
                FROM suppliers
                ORDER BY raison_sociale
                """);
    }

    public Map<String, Object> addSupplier(SupplierRequest supplier) {
        var raison = text(supplier.raisonSociale());
        if (raison.isBlank()) {
            throw new IllegalArgumentException("La raison sociale du fournisseur est obligatoire");
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO suppliers(raison_sociale, ice, identifiant_fiscal, rc, adresse, telephone, email, pays, ville)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            fillSupplierStatement(ps, supplier, raison);
            return ps;
        }, keyHolder);
        return supplierById(generatedId(keyHolder));
    }

    public Map<String, Object> updateSupplier(long id, SupplierRequest supplier) {
        var raison = text(supplier.raisonSociale());
        if (raison.isBlank()) {
            throw new IllegalArgumentException("La raison sociale du fournisseur est obligatoire");
        }
        jdbc.update("""
                UPDATE suppliers
                SET raison_sociale = ?, ice = ?, identifiant_fiscal = ?, rc = ?, adresse = ?, telephone = ?, email = ?, pays = ?, ville = ?
                WHERE id = ?
                """,
                raison, emptyToNull(text(supplier.ice())), emptyToNull(text(supplier.identifiantFiscal())),
                emptyToNull(text(supplier.rc())), emptyToNull(text(supplier.adresse())),
                emptyToNull(text(supplier.telephone())), emptyToNull(text(supplier.email())),
                emptyToNull(text(supplier.pays())), emptyToNull(text(supplier.ville())), id);
        return supplierById(id);
    }

    public Map<String, Object> supplierById(long id) {
        return jdbc.queryForMap("""
                SELECT id, raison_sociale AS "raisonSociale", ice, identifiant_fiscal AS "if", rc,
                       adresse, telephone, email, pays, ville
                FROM suppliers
                WHERE id = ?
                """, id);
    }

    public List<Map<String, Object>> sales() {
        return jdbc.queryForList("""
                SELECT id, numero, client, statut, total, order_date AS date
                FROM sales_orders
                ORDER BY order_date DESC
                """);
    }

    public Map<String, Object> addSale(OrderRequest sale) {
        return addOrder("sales_orders", "client", sale, "VTE");
    }

    public Map<String, Object> updateSale(long id, OrderRequest sale) {
        return updateOrder("sales_orders", "client", id, sale);
    }

    public List<Map<String, Object>> purchases() {
        return jdbc.queryForList("""
                SELECT id, numero, fournisseur, statut, total, order_date AS date
                FROM purchase_orders
                ORDER BY order_date DESC
                """);
    }

    public Map<String, Object> addPurchase(OrderRequest purchase) {
        return addOrder("purchase_orders", "fournisseur", purchase, "ACH");
    }

    public Map<String, Object> updatePurchase(long id, OrderRequest purchase) {
        return updateOrder("purchase_orders", "fournisseur", id, purchase);
    }

    public List<Map<String, Object>> payments() {
        return jdbc.queryForList("""
                SELECT id, reference, type, montant, statut
                FROM payments
                ORDER BY id DESC
                """);
    }

    public Map<String, Object> addPayment(PaymentRequest payment) {
        var reference = textOrDefault(payment.reference(), "PAY-" + System.currentTimeMillis());
        var type = textOrDefault(payment.type(), "ENCAISSEMENT").toUpperCase();
        var statut = textOrDefault(payment.statut(), "EN_ATTENTE").toUpperCase();
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO payments(reference, type, montant, statut) VALUES (?, ?, ?, ?)",
                    new String[]{"id"});
            ps.setString(1, reference);
            ps.setString(2, type);
            ps.setBigDecimal(3, decimal(payment.montant()));
            ps.setString(4, statut);
            return ps;
        }, keyHolder);
        return paymentById(generatedId(keyHolder));
    }

    public Map<String, Object> updatePayment(long id, PaymentRequest payment) {
        jdbc.update("UPDATE payments SET reference = ?, type = ?, montant = ?, statut = ? WHERE id = ?",
                textOrDefault(payment.reference(), "PAY-" + id),
                textOrDefault(payment.type(), "ENCAISSEMENT").toUpperCase(),
                decimal(payment.montant()),
                textOrDefault(payment.statut(), "EN_ATTENTE").toUpperCase(),
                id);
        return paymentById(id);
    }

    public Map<String, Object> paymentById(long id) {
        return jdbc.queryForMap("SELECT id, reference, type, montant, statut FROM payments WHERE id = ?", id);
    }

    public List<Map<String, Object>> shipments() {
        return jdbc.queryForList("""
                SELECT id, reference, mode, port, statut, eta
                FROM shipments
                ORDER BY eta NULLS LAST, id DESC
                """);
    }

    public Map<String, Object> addShipment(ShipmentRequest shipment) {
        var reference = textOrDefault(shipment.reference(), "IMP-" + System.currentTimeMillis());
        var mode = textOrDefault(shipment.mode(), "MARITIME").toUpperCase();
        var statut = textOrDefault(shipment.statut(), "EN_PREPARATION").toUpperCase();
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO shipments(reference, mode, port, statut, eta) VALUES (?, ?, ?, ?, ?)",
                    new String[]{"id"});
            ps.setString(1, reference);
            ps.setString(2, mode);
            ps.setString(3, emptyToNull(text(shipment.port())));
            ps.setString(4, statut);
            ps.setDate(5, dateOrNull(shipment.eta()));
            return ps;
        }, keyHolder);
        return shipmentById(generatedId(keyHolder));
    }

    public Map<String, Object> updateShipment(long id, ShipmentRequest shipment) {
        jdbc.update("""
                UPDATE shipments
                SET reference = ?, mode = ?, port = ?, statut = ?, eta = ?
                WHERE id = ?
                """,
                textOrDefault(shipment.reference(), "IMP-" + id),
                textOrDefault(shipment.mode(), "MARITIME").toUpperCase(),
                emptyToNull(text(shipment.port())),
                textOrDefault(shipment.statut(), "EN_PREPARATION").toUpperCase(),
                dateOrNull(shipment.eta()),
                id);
        return shipmentById(id);
    }

    public Map<String, Object> shipmentById(long id) {
        return jdbc.queryForMap("""
                SELECT id, reference, mode, port, statut, eta
                FROM shipments
                WHERE id = ?
                """, id);
    }

    public Map<String, Object> dashboard() {
        var stockValue = jdbc.queryForObject("SELECT COALESCE(SUM(stock_actuel * prix_achat), 0) FROM products", BigDecimal.class);
        var revenue = jdbc.queryForObject("SELECT COALESCE(SUM(total), 0) FROM sales_orders", BigDecimal.class);
        var purchaseTotal = jdbc.queryForObject("SELECT COALESCE(SUM(total), 0) FROM purchase_orders", BigDecimal.class);
        var pendingPayments = jdbc.queryForObject("SELECT COUNT(*) FROM payments WHERE statut = 'EN_ATTENTE'", Integer.class);
        var pendingPaymentsAmount = jdbc.queryForObject("SELECT COALESCE(SUM(montant), 0) FROM payments WHERE statut = 'EN_ATTENTE'", BigDecimal.class);
        var totalProducts = jdbc.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        var movementCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
        var lowStockCount = jdbc.queryForObject("SELECT COUNT(*) FROM products WHERE stock_actuel <= stock_minimum", Integer.class);
        var dashboard = new java.util.LinkedHashMap<String, Object>();
        dashboard.put("valeurStock", stockValue == null ? BigDecimal.ZERO : stockValue);
        dashboard.put("chiffreAffaires", revenue == null ? BigDecimal.ZERO : revenue);
        dashboard.put("achatsMensuels", purchaseTotal == null ? BigDecimal.ZERO : purchaseTotal);
        dashboard.put("totalProduits", totalProducts == null ? 0 : totalProducts);
        dashboard.put("mouvementsStock", movementCount == null ? 0 : movementCount);
        dashboard.put("produitsSousSeuil", lowStockCount == null ? 0 : lowStockCount);
        dashboard.put("produitsRupture", alerts());
        dashboard.put("commandesEnAttente", 3);
        dashboard.put("paiementsEnAttente", pendingPayments == null ? 0 : pendingPayments);
        dashboard.put("montantPaiementsEnAttente", pendingPaymentsAmount == null ? BigDecimal.ZERO : pendingPaymentsAmount);
        dashboard.put("ventesParMois", jdbc.queryForList("""
                        SELECT to_char(order_date, 'Mon') AS mois, COALESCE(SUM(total), 0) AS total
                        FROM sales_orders
                        GROUP BY date_trunc('month', order_date), to_char(order_date, 'Mon')
                        ORDER BY date_trunc('month', order_date)
                        """));
        dashboard.put("achatsParMois", jdbc.queryForList("""
                        SELECT to_char(order_date, 'Mon') AS mois, COALESCE(SUM(total), 0) AS total
                        FROM purchase_orders
                        GROUP BY date_trunc('month', order_date), to_char(order_date, 'Mon')
                        ORDER BY date_trunc('month', order_date)
                        """));
        dashboard.put("produitsPlusVendus", jdbc.queryForList("SELECT designation FROM products ORDER BY stock_actuel ASC LIMIT 3", String.class));
        dashboard.put("activiteRecente", jdbc.queryForList("""
                        SELECT type AS action, COALESCE(produit, 'Mouvement stock') AS libelle, movement_date AS date
                        FROM stock_movements
                        ORDER BY movement_date DESC, id DESC
                        LIMIT 5
                        """));
        return dashboard;
    }

    public Map<String, Object> referentials() {
        return Map.of(
                "categories", categories(),
                "sousCategories", jdbc.queryForList("SELECT id, nom, category_id AS \"categoryId\" FROM sub_categories ORDER BY nom"),
                "marques", jdbc.queryForList("SELECT id, nom FROM brands ORDER BY nom"),
                "unites", jdbc.queryForList("SELECT id, nom FROM units ORDER BY nom")
        );
    }

    private Map<String, Object> addOrder(String table, String partnerColumn, OrderRequest payload, String prefix) {
        var numero = textOrDefault(payload.numero(), prefix + "-" + System.currentTimeMillis());
        var statut = textOrDefault(payload.statut(), "BROUILLON").toUpperCase();
        var partner = text(partnerColumn.equals("client") ? payload.client() : payload.fournisseur());
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO %s(numero, %s, statut, total, order_date)
                    VALUES (?, ?, ?, ?, ?)
                    """.formatted(table, partnerColumn), new String[]{"id"});
            ps.setString(1, numero);
            ps.setString(2, emptyToNull(partner));
            ps.setString(3, statut);
            ps.setBigDecimal(4, decimal(payload.total()));
            ps.setDate(5, dateOrToday(payload.date()));
            return ps;
        }, keyHolder);
        return orderById(table, partnerColumn, generatedId(keyHolder));
    }

    private Map<String, Object> updateOrder(String table, String partnerColumn, long id, OrderRequest payload) {
        jdbc.update("""
                UPDATE %s
                SET numero = ?, %s = ?, statut = ?, total = ?, order_date = ?
                WHERE id = ?
                """.formatted(table, partnerColumn),
                textOrDefault(payload.numero(), (partnerColumn.equals("client") ? "VTE-" : "ACH-") + id),
                emptyToNull(text(partnerColumn.equals("client") ? payload.client() : payload.fournisseur())),
                textOrDefault(payload.statut(), "BROUILLON").toUpperCase(),
                decimal(payload.total()),
                dateOrToday(payload.date()),
                id);
        return orderById(table, partnerColumn, id);
    }

    private Map<String, Object> orderById(String table, String partnerColumn, long id) {
        return jdbc.queryForMap("""
                SELECT id, numero, %s, statut, total, order_date AS date
                FROM %s
                WHERE id = ?
                """.formatted(partnerColumn, table), id);
    }

    private long findOrCreateCategory(String nom) {
        if (nom.isBlank()) {
            throw new IllegalArgumentException("La categorie est obligatoire");
        }
        var found = jdbc.queryForList("SELECT id FROM categories WHERE lower(nom) = lower(?)", Long.class, nom);
        if (!found.isEmpty()) return found.get(0);
        try {
            var category = addCategory(Map.of("nom", nom));
            return category.get("id") instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(category.get("id")));
        } catch (DataIntegrityViolationException ex) {
            return jdbc.queryForObject("SELECT id FROM categories WHERE lower(nom) = lower(?)", Long.class, nom);
        }
    }

    private long findOrCreateBrand(String nom) {
        var found = jdbc.queryForList("SELECT id FROM brands WHERE lower(nom) = lower(?)", Long.class, nom);
        if (!found.isEmpty()) return found.get(0);
        return jdbc.queryForObject("INSERT INTO brands(nom) VALUES (?) RETURNING id", Long.class, nom);
    }

    private long findOrCreateUnit(String nom) {
        var found = jdbc.queryForList("SELECT id FROM units WHERE lower(nom) = lower(?)", Long.class, nom);
        if (!found.isEmpty()) return found.get(0);
        return jdbc.queryForObject("INSERT INTO units(nom) VALUES (?) RETURNING id", Long.class, nom);
    }

    private static void fillSupplierStatement(PreparedStatement ps, SupplierRequest supplier, String raison) throws java.sql.SQLException {
        ps.setString(1, raison);
        ps.setString(2, emptyToNull(text(supplier.ice())));
        ps.setString(3, emptyToNull(text(supplier.identifiantFiscal())));
        ps.setString(4, emptyToNull(text(supplier.rc())));
        ps.setString(5, emptyToNull(text(supplier.adresse())));
        ps.setString(6, emptyToNull(text(supplier.telephone())));
        ps.setString(7, emptyToNull(text(supplier.email())));
        ps.setString(8, emptyToNull(text(supplier.pays())));
        ps.setString(9, emptyToNull(text(supplier.ville())));
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String textOrDefault(Object value, String fallback) {
        var text = text(value);
        return text.isBlank() ? fallback : text;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static BigDecimal decimal(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(String.valueOf(value));
    }

    private static Date dateOrToday(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return Date.valueOf(LocalDate.now());
        return Date.valueOf(String.valueOf(value).substring(0, 10));
    }

    private static Date dateOrNull(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return null;
        return Date.valueOf(String.valueOf(value).substring(0, 10));
    }

    private static long generatedId(GeneratedKeyHolder keyHolder) {
        var key = keyHolder.getKeys() == null ? null : keyHolder.getKeys().get("id");
        if (key instanceof Number n) return n.longValue();
        if (key != null) return Long.parseLong(String.valueOf(key));
        throw new IllegalStateException("Impossible de recuperer l identifiant genere");
    }

    private static Long longValue(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return null;
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(String.valueOf(value));
    }

    public record ProductRequest(String reference, String designation, String description, Long categoryId,
                                 String categorie, String marque, String unite, BigDecimal stockActuel,
                                 BigDecimal stockMinimum, BigDecimal stockMaximum, BigDecimal prixAchat,
                                 BigDecimal prixVente, String fournisseurPrincipal) {}

    public record StockMovementRequest(String type, Long productId, String produit, BigDecimal quantite,
                                       String utilisateur) {}

    public record WarehouseRequest(String nom, String adresse, BigDecimal capacite) {}

    public record ClientRequest(String nomSociete, String ice, String adresse, String telephone, String email,
                                String pays, String ville, BigDecimal plafondCredit) {}

    public record SupplierRequest(String raisonSociale, String ice, String identifiantFiscal, String rc,
                                  String adresse, String telephone, String email, String pays, String ville) {}

    public record OrderRequest(String numero, String client, String fournisseur, String statut, BigDecimal total,
                               String date) {}

    public record PaymentRequest(String reference, String type, BigDecimal montant, String statut) {}

    public record ShipmentRequest(String reference, String mode, String port, String statut, String eta) {}
}
