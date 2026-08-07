package ma.pfe.erp.catalog;

import jakarta.validation.constraints.NotBlank;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
        var category = categoryById(generatedId(keyHolder));
        audit("CREATE", "categories", category.get("id"));
        return category;
    }

    public Map<String, Object> updateCategory(long id, Map<String, Object> payload) {
        var nom = text(payload.get("nom"));
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        }
        jdbc.update("UPDATE categories SET nom = ?, description = ? WHERE id = ?",
                nom, emptyToNull(text(payload.get("description"))), id);
        audit("UPDATE", "categories", id);
        return categoryById(id);
    }

    public void deleteCategory(long id) {
        var count = jdbc.queryForObject("SELECT COUNT(*) FROM products WHERE category_id = ?", Integer.class, id);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("Impossible de supprimer une categorie utilisee par des produits");
        }
        jdbc.update("DELETE FROM categories WHERE id = ?", id);
        audit("DELETE", "categories", id);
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
        requireNonNegative(decimal(product.stockActuel()), "Le stock ne peut pas etre negatif");
        requireNonNegative(decimal(product.stockMinimum()), "Le stock minimum ne peut pas etre negatif");
        requireNonNegative(decimal(product.prixAchat()), "Le prix achat ne peut pas etre negatif");
        requireNonNegative(decimal(product.prixVente()), "Le prix vente ne peut pas etre negatif");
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
        var savedProduct = productById(generatedId(keyHolder));
        audit("CREATE", "products", savedProduct.get("id"));
        return savedProduct;
    }

    public Map<String, Object> updateProduct(long id, ProductRequest product) {
        var reference = text(product.reference());
        var designation = text(product.designation());
        if (reference.isBlank() || designation.isBlank()) {
            throw new IllegalArgumentException("Reference et designation sont obligatoires");
        }
        requireNonNegative(decimal(product.stockActuel()), "Le stock ne peut pas etre negatif");
        requireNonNegative(decimal(product.stockMinimum()), "Le stock minimum ne peut pas etre negatif");
        requireNonNegative(decimal(product.prixAchat()), "Le prix achat ne peut pas etre negatif");
        requireNonNegative(decimal(product.prixVente()), "Le prix vente ne peut pas etre negatif");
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
        audit("UPDATE", "products", id);
        return productById(id);
    }

    public void deleteProduct(long id) {
        var movements = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE product_id = ?", Integer.class, id);
        if (movements != null && movements > 0) {
            throw new IllegalArgumentException("Impossible de supprimer un produit avec des mouvements de stock");
        }
        jdbc.update("DELETE FROM products WHERE id = ?", id);
        audit("DELETE", "products", id);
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
                       sm.movement_date AS date, sm.utilisateur, sm.product_id AS "productId",
                       sm.warehouse_id AS "warehouseId", w.nom AS "warehouseName"
                FROM stock_movements sm
                LEFT JOIN products p ON p.id = sm.product_id
                LEFT JOIN warehouses w ON w.id = sm.warehouse_id
                ORDER BY sm.movement_date DESC, sm.id DESC
                """);
    }

    @Transactional
    public Map<String, Object> addStockMovement(StockMovementRequest movement) {
        var productId = movement.productId();
        var warehouseId = requiredWarehouse(movement.warehouseId());
        var quantite = decimal(movement.quantite());
        var type = textOrDefault(movement.type(), "ENTREE").toUpperCase();
        if (quantite.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La quantite doit etre superieure a zero");
        }
        if (productId != null) {
            if (type.equals("SORTIE")) {
                ensureEnoughWarehouseStock(warehouseId, productId, quantite);
            }
            var delta = type.equals("SORTIE") ? quantite.negate() : quantite;
            if (delta.signum() > 0) ensureWarehouseCapacity(warehouseId, delta);
            jdbc.update("UPDATE products SET stock_actuel = stock_actuel + ? WHERE id = ?", delta, productId);
            changeWarehouseStock(warehouseId, productId, delta);
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO stock_movements(type, product_id, produit, quantite, movement_date, utilisateur, warehouse_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            ps.setString(1, type);
            if (productId == null) ps.setObject(2, null); else ps.setLong(2, productId);
            ps.setString(3, emptyToNull(text(movement.produit())));
            ps.setBigDecimal(4, quantite);
            ps.setDate(5, Date.valueOf(LocalDate.now()));
            ps.setString(6, textOrDefault(movement.utilisateur(), "Administrateur ERP"));
            ps.setLong(7, warehouseId);
            return ps;
        }, keyHolder);
        var id = generatedId(keyHolder);
        audit("CREATE", "stock_movements", id);
        return jdbc.queryForMap("SELECT id, type, produit, quantite, movement_date AS date, warehouse_id AS \"warehouseId\" FROM stock_movements WHERE id = ?", id);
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
                SELECT w.id, w.nom, w.adresse, w.capacite, COALESCE(SUM(ws.quantity),0) AS "usedCapacity",
                       w.capacite-COALESCE(SUM(ws.quantity),0) AS "remainingCapacity", COUNT(ws.product_id) AS "productCount"
                FROM warehouses w LEFT JOIN warehouse_stocks ws ON ws.warehouse_id=w.id
                GROUP BY w.id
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
        var saved = warehouseById(generatedId(keyHolder));
        audit("CREATE", "warehouses", saved.get("id"));
        return saved;
    }

    public Map<String, Object> updateWarehouse(long id, WarehouseRequest warehouse) {
        var nom = text(warehouse.nom());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du depot est obligatoire");
        }
        jdbc.update("UPDATE warehouses SET nom = ?, adresse = ?, capacite = ? WHERE id = ?",
                nom, emptyToNull(text(warehouse.adresse())), decimal(warehouse.capacite()), id);
        audit("UPDATE", "warehouses", id);
        return warehouseById(id);
    }

    public Map<String, Object> warehouseById(long id) {
        return jdbc.queryForMap("SELECT w.id,w.nom,w.adresse,w.capacite,COALESCE(SUM(ws.quantity),0) AS \"usedCapacity\",w.capacite-COALESCE(SUM(ws.quantity),0) AS \"remainingCapacity\",COUNT(ws.product_id) AS \"productCount\" FROM warehouses w LEFT JOIN warehouse_stocks ws ON ws.warehouse_id=w.id WHERE w.id=? GROUP BY w.id", id);
    }

    public Map<String,Object> warehouseDetails(long id) {
        var detail=new java.util.LinkedHashMap<>(warehouseById(id));
        detail.put("stocks",jdbc.queryForList("SELECT ws.product_id AS \"productId\",p.reference,p.designation,ws.quantity FROM warehouse_stocks ws JOIN products p ON p.id=ws.product_id WHERE ws.warehouse_id=? AND ws.quantity>0 ORDER BY p.designation",id));
        return detail;
    }

    public List<Map<String, Object>> clients() {
        return jdbc.queryForList("""
                SELECT id, nom_societe AS "nomSociete", ice, adresse, telephone, email, pays, ville,
                       plafond_credit AS "plafondCredit", logo_path AS "logoPath"
                FROM clients
                ORDER BY nom_societe
                """);
    }

    public Map<String, Object> addClient(ClientRequest client) {
        var nom = text(client.nomSociete());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        validateEmail(client.email());
        validatePhone(client.telephone());
        requireNonNegative(decimal(client.plafondCredit()), "Le plafond credit ne peut pas etre negatif");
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
        var saved = clientById(generatedId(keyHolder));
        audit("CREATE", "clients", saved.get("id"));
        return saved;
    }

    public Map<String, Object> updateClient(long id, ClientRequest client) {
        var nom = text(client.nomSociete());
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        validateEmail(client.email());
        validatePhone(client.telephone());
        requireNonNegative(decimal(client.plafondCredit()), "Le plafond credit ne peut pas etre negatif");
        jdbc.update("""
                UPDATE clients
                SET nom_societe = ?, ice = ?, adresse = ?, telephone = ?, email = ?, pays = ?, ville = ?, plafond_credit = ?
                WHERE id = ?
                """,
                nom, emptyToNull(text(client.ice())), emptyToNull(text(client.adresse())),
                emptyToNull(text(client.telephone())), emptyToNull(text(client.email())),
                emptyToNull(text(client.pays())), emptyToNull(text(client.ville())),
                decimal(client.plafondCredit()), id);
        audit("UPDATE", "clients", id);
        return clientById(id);
    }

    public Map<String, Object> clientById(long id) {
        return jdbc.queryForMap("""
                SELECT id, nom_societe AS "nomSociete", ice, adresse, telephone, email, pays, ville,
                       plafond_credit AS "plafondCredit", logo_path AS "logoPath"
                FROM clients
                WHERE id = ?
                """, id);
    }

    public Map<String, Object> clientDetails(long id) {
        var client = new java.util.LinkedHashMap<>(clientById(id));
        var name = text(client.get("nomSociete"));
        client.put("totalVentes", jdbc.queryForObject("SELECT COALESCE(SUM(total),0) FROM sales_orders WHERE client=?", BigDecimal.class, name));
        client.put("dernieresCommandes", jdbc.queryForList("SELECT id,numero,client,statut,total,order_date AS date FROM sales_orders WHERE client=? ORDER BY order_date DESC,id DESC LIMIT 5", name));
        return client;
    }

    public List<Map<String, Object>> suppliers() {
        return jdbc.queryForList("""
                SELECT id, raison_sociale AS "raisonSociale", ice, identifiant_fiscal AS "if", rc,
                       adresse, telephone, email, pays, ville, logo_path AS "logoPath"
                FROM suppliers
                ORDER BY raison_sociale
                """);
    }

    public Map<String, Object> addSupplier(SupplierRequest supplier) {
        var raison = text(supplier.raisonSociale());
        if (raison.isBlank()) {
            throw new IllegalArgumentException("La raison sociale du fournisseur est obligatoire");
        }
        validateEmail(supplier.email());
        validatePhone(supplier.telephone());
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO suppliers(raison_sociale, ice, identifiant_fiscal, rc, adresse, telephone, email, pays, ville)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            fillSupplierStatement(ps, supplier, raison);
            return ps;
        }, keyHolder);
        var saved = supplierById(generatedId(keyHolder));
        audit("CREATE", "suppliers", saved.get("id"));
        return saved;
    }

    public Map<String, Object> updateSupplier(long id, SupplierRequest supplier) {
        var raison = text(supplier.raisonSociale());
        if (raison.isBlank()) {
            throw new IllegalArgumentException("La raison sociale du fournisseur est obligatoire");
        }
        validateEmail(supplier.email());
        validatePhone(supplier.telephone());
        jdbc.update("""
                UPDATE suppliers
                SET raison_sociale = ?, ice = ?, identifiant_fiscal = ?, rc = ?, adresse = ?, telephone = ?, email = ?, pays = ?, ville = ?
                WHERE id = ?
                """,
                raison, emptyToNull(text(supplier.ice())), emptyToNull(text(supplier.identifiantFiscal())),
                emptyToNull(text(supplier.rc())), emptyToNull(text(supplier.adresse())),
                emptyToNull(text(supplier.telephone())), emptyToNull(text(supplier.email())),
                emptyToNull(text(supplier.pays())), emptyToNull(text(supplier.ville())), id);
        audit("UPDATE", "suppliers", id);
        return supplierById(id);
    }

    public Map<String, Object> supplierById(long id) {
        return jdbc.queryForMap("""
                SELECT id, raison_sociale AS "raisonSociale", ice, identifiant_fiscal AS "if", rc,
                       adresse, telephone, email, pays, ville, logo_path AS "logoPath"
                FROM suppliers
                WHERE id = ?
                """, id);
    }

    public Map<String, Object> supplierDetails(long id) {
        var supplier = new java.util.LinkedHashMap<>(supplierById(id));
        var name = text(supplier.get("raisonSociale"));
        supplier.put("totalAchats", jdbc.queryForObject("""
                SELECT COALESCE(SUM(total), 0)
                FROM purchase_orders
                WHERE fournisseur = ?
                """, BigDecimal.class, name));
        supplier.put("dernieresCommandes", jdbc.queryForList("""
                SELECT id, numero, fournisseur, statut, total, order_date AS date
                FROM purchase_orders
                WHERE fournisseur = ?
                ORDER BY order_date DESC, id DESC
                LIMIT 5
                """, name));
        return supplier;
    }

    public List<Map<String, Object>> sales() {
        return ordersWithLines("sales_orders", "sales_order_lines", "client");
    }

    @Transactional
    public Map<String, Object> addSale(OrderRequest sale) {
        return addOrder("sales_orders", "client", sale, "VTE");
    }

    @Transactional
    public Map<String, Object> updateSale(long id, OrderRequest sale) {
        return updateOrder("sales_orders", "client", id, sale);
    }

    @Transactional
    public Map<String, Object> updateSaleStatus(long id, StatusUpdateRequest request) {
        return updateOrderStatus("sales_orders", "client", id, request.statut());
    }

    @Transactional public List<Map<String,Object>> updateSalesStatus(BulkStatusUpdateRequest request) { return request.ids().stream().map(id -> updateSaleStatus(id,new StatusUpdateRequest(request.statut()))).toList(); }

    public List<Map<String, Object>> purchases() {
        return ordersWithLines("purchase_orders", "purchase_order_lines", "fournisseur");
    }

    @Transactional
    public Map<String, Object> addPurchase(OrderRequest purchase) {
        return addOrder("purchase_orders", "fournisseur", purchase, "ACH");
    }

    @Transactional
    public Map<String, Object> updatePurchase(long id, OrderRequest purchase) {
        return updateOrder("purchase_orders", "fournisseur", id, purchase);
    }

    @Transactional
    public Map<String, Object> updatePurchaseStatus(long id, StatusUpdateRequest request) {
        return updateOrderStatus("purchase_orders", "fournisseur", id, request.statut());
    }

    @Transactional public List<Map<String,Object>> updatePurchasesStatus(BulkStatusUpdateRequest request) { return request.ids().stream().map(id -> updatePurchaseStatus(id,new StatusUpdateRequest(request.statut()))).toList(); }

    public List<Map<String, Object>> payments() {
        return jdbc.queryForList("""
                SELECT id, reference, type, montant, statut,
                       partner_type AS "partnerType", partner_name AS "partnerName",
                       order_type AS "orderType", order_id AS "orderId", payment_date AS date
                FROM payments
                ORDER BY id DESC
                """);
    }

    public Map<String, Object> addPayment(PaymentRequest payment) {
        var reference = textOrDefault(payment.reference(), "PAY-" + System.currentTimeMillis());
        var type = textOrDefault(payment.type(), "ENCAISSEMENT").toUpperCase();
        var statut = textOrDefault(payment.statut(), "EN_ATTENTE").toUpperCase();
        requireKnownStatus("payments", statut);
        var amount = decimal(payment.montant());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit etre superieur a zero");
        }
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(
                    """
                    INSERT INTO payments(reference, type, montant, statut, partner_type, partner_name, order_type, order_id, payment_date)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    new String[]{"id"});
            ps.setString(1, reference);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setString(4, statut);
            ps.setString(5, emptyToNull(text(payment.partnerType())));
            ps.setString(6, emptyToNull(text(payment.partnerName())));
            ps.setString(7, emptyToNull(text(payment.orderType())));
            if (payment.orderId() == null) ps.setObject(8, null); else ps.setLong(8, payment.orderId());
            ps.setDate(9, dateOrToday(payment.date()));
            return ps;
        }, keyHolder);
        var saved = paymentById(generatedId(keyHolder));
        audit("CREATE", "payments", saved.get("id"));
        return saved;
    }

    @Transactional
    public Map<String, Object> updatePayment(long id, PaymentRequest payment) {
        var currentStatus = lockedStatus("payments", id);
        var targetStatus = text(payment.statut()).isBlank() ? currentStatus : normalizedStatus(payment.statut());
        requireTransition("payments", currentStatus, targetStatus);
        var amount = decimal(payment.montant());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit etre superieur a zero");
        }
        jdbc.update("""
                UPDATE payments
                SET reference = ?, type = ?, montant = ?, statut = ?, partner_type = ?, partner_name = ?, order_type = ?, order_id = ?, payment_date = ?
                WHERE id = ?
                """,
                textOrDefault(payment.reference(), "PAY-" + id),
                textOrDefault(payment.type(), "ENCAISSEMENT").toUpperCase(),
                amount,
                targetStatus,
                emptyToNull(text(payment.partnerType())),
                emptyToNull(text(payment.partnerName())),
                emptyToNull(text(payment.orderType())),
                payment.orderId(), dateOrToday(payment.date()),
                id);
        audit("UPDATE", "payments", id);
        return paymentById(id);
    }

    @Transactional
    public Map<String, Object> updatePaymentStatus(long id, StatusUpdateRequest request) {
        var targetStatus = normalizedStatus(request.statut());
        var currentStatus = lockedStatus("payments", id);
        if (currentStatus.equals(targetStatus)) return paymentById(id);
        requireTransition("payments", currentStatus, targetStatus);
        jdbc.update("UPDATE payments SET statut = ? WHERE id = ?", targetStatus, id);
        audit("STATUS_UPDATE", "payments", id);
        return paymentById(id);
    }

    public Map<String, Object> paymentById(long id) {
        return jdbc.queryForMap("""
                SELECT id, reference, type, montant, statut,
                       partner_type AS "partnerType", partner_name AS "partnerName",
                       order_type AS "orderType", order_id AS "orderId", payment_date AS date
                FROM payments
                WHERE id = ?
                """, id);
    }

    public List<Map<String, Object>> shipments() {
        return jdbc.queryForList("""
                SELECT id, reference, mode, port, statut, eta
                FROM shipments
                ORDER BY eta NULLS LAST, id DESC
                """);
    }

    public Map<String, Object> addShipment(ShipmentRequest shipment) {
        var mode = textOrDefault(shipment.mode(), "MARITIME").toUpperCase();
        var reference = textOrDefault(shipment.reference(), (mode.startsWith("EXP") ? "EXP-" : "IMP-") + System.currentTimeMillis());
        var statut = textOrDefault(shipment.statut(), "EN_PREPARATION").toUpperCase();
        requireKnownStatus("shipments", statut);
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
        var saved = shipmentById(generatedId(keyHolder));
        audit("CREATE", "shipments", saved.get("id"));
        return saved;
    }

    @Transactional
    public Map<String, Object> updateShipment(long id, ShipmentRequest shipment) {
        var currentStatus = lockedStatus("shipments", id);
        var targetStatus = text(shipment.statut()).isBlank() ? currentStatus : normalizedStatus(shipment.statut());
        requireTransition("shipments", currentStatus, targetStatus);
        jdbc.update("""
                UPDATE shipments
                SET reference = ?, mode = ?, port = ?, statut = ?, eta = ?
                WHERE id = ?
                """,
                textOrDefault(shipment.reference(), "IMP-" + id),
                textOrDefault(shipment.mode(), "MARITIME").toUpperCase(),
                emptyToNull(text(shipment.port())),
                targetStatus,
                dateOrNull(shipment.eta()),
                id);
        audit("UPDATE", "shipments", id);
        return shipmentById(id);
    }

    @Transactional
    public Map<String, Object> updateShipmentStatus(long id, StatusUpdateRequest request) {
        var targetStatus = normalizedStatus(request.statut());
        var currentStatus = lockedStatus("shipments", id);
        if (currentStatus.equals(targetStatus)) return shipmentById(id);
        requireTransition("shipments", currentStatus, targetStatus);
        jdbc.update("UPDATE shipments SET statut = ? WHERE id = ?", targetStatus, id);
        audit("STATUS_UPDATE", "shipments", id);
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

    public List<Map<String, Object>> auditEvents() {
        return jdbc.queryForList("""
                SELECT id, actor, action, entity_name AS "entityName", entity_id AS "entityId", created_at AS "createdAt"
                FROM audit_events
                ORDER BY created_at DESC, id DESC
                LIMIT 200
                """);
    }

    private List<Map<String, Object>> ordersWithLines(String table, String lineTable, String partnerColumn) {
        var orders = jdbc.queryForList("""
                SELECT id, numero, %s, statut, total, order_date AS date, stock_applied AS "stockApplied", warehouse_id AS "warehouseId"
                FROM %s
                ORDER BY order_date DESC, id DESC
                """.formatted(partnerColumn, table));
        orders.forEach(order -> order.put("lignes", orderLines(lineTable, ((Number) order.get("id")).longValue())));
        return orders;
    }

    private Map<String, Object> addOrder(String table, String partnerColumn, OrderRequest payload, String prefix) {
        var numero = textOrDefault(payload.numero(), prefix + "-" + System.currentTimeMillis());
        var statut = textOrDefault(payload.statut(), initialStatus(table)).toUpperCase();
        requireKnownStatus(table, statut);
        var partner = text(partnerColumn.equals("client") ? payload.client() : payload.fournisseur());
        var total = orderTotal(payload);
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO %s(numero, %s, statut, total, order_date, stock_applied, warehouse_id)
                    VALUES (?, ?, ?, ?, ?, FALSE, ?)
                    """.formatted(table, partnerColumn), new String[]{"id"});
            ps.setString(1, numero);
            ps.setString(2, emptyToNull(partner));
            ps.setString(3, statut);
            ps.setBigDecimal(4, total);
            ps.setDate(5, dateOrToday(payload.date()));
            ps.setLong(6, requiredWarehouse(payload.warehouseId()));
            return ps;
        }, keyHolder);
        var id = generatedId(keyHolder);
        replaceOrderLines(lineTable(table), id, payload.lignes());
        applyOrderStockIfNeeded(table, partnerColumn, id, statut);
        audit("CREATE", table, id);
        return orderById(table, partnerColumn, id);
    }

    private Map<String, Object> updateOrder(String table, String partnerColumn, long id, OrderRequest payload) {
        var currentStatus = lockedStatus(table, id);
        var alreadyApplied = Boolean.TRUE.equals(jdbc.queryForObject("SELECT stock_applied FROM %s WHERE id = ?".formatted(table), Boolean.class, id));
        if (alreadyApplied && payload.lignes() != null && !payload.lignes().isEmpty()) {
            throw new IllegalArgumentException("Impossible de modifier les lignes apres application du stock");
        }
        var statut = text(payload.statut()).isBlank() ? currentStatus : normalizedStatus(payload.statut());
        requireTransition(table, currentStatus, statut);
        jdbc.update("""
                UPDATE %s
                SET numero = ?, %s = ?, statut = ?, total = ?, order_date = ?, warehouse_id = ?
                WHERE id = ?
                """.formatted(table, partnerColumn),
                textOrDefault(payload.numero(), (partnerColumn.equals("client") ? "VTE-" : "ACH-") + id),
                emptyToNull(text(partnerColumn.equals("client") ? payload.client() : payload.fournisseur())),
                statut,
                orderTotal(payload),
                dateOrToday(payload.date()), requiredWarehouse(payload.warehouseId()),
                id);
        if (!alreadyApplied && payload.lignes() != null) {
            replaceOrderLines(lineTable(table), id, payload.lignes());
        }
        applyOrderStockIfNeeded(table, partnerColumn, id, statut);
        audit("UPDATE", table, id);
        return orderById(table, partnerColumn, id);
    }

    private Map<String, Object> updateOrderStatus(String table, String partnerColumn, long id, String requestedStatus) {
        var targetStatus = normalizedStatus(requestedStatus);
        var currentStatus = lockedStatus(table, id);
        if (currentStatus.equals(targetStatus)) return orderById(table, partnerColumn, id);
        requireTransition(table, currentStatus, targetStatus);
        jdbc.update("UPDATE %s SET statut = ? WHERE id = ?".formatted(table), targetStatus, id);
        applyOrderStockIfNeeded(table, partnerColumn, id, targetStatus);
        audit("STATUS_UPDATE", table, id);
        return orderById(table, partnerColumn, id);
    }

    private String lockedStatus(String table, long id) {
        var rows = jdbc.queryForList("SELECT statut FROM %s WHERE id = ? FOR UPDATE".formatted(table), id);
        if (rows.isEmpty()) throw new IllegalArgumentException("Operation introuvable");
        return normalizedStatus(rows.getFirst().get("statut"));
    }

    private void requireTransition(String workflow, String currentStatus, String targetStatus) {
        requireKnownStatus(workflow, currentStatus);
        requireKnownStatus(workflow, targetStatus);
        if (currentStatus.equals(targetStatus)) return;
        var allowed = switch (workflow) { // enum controle, retours correctifs autorises
            case "sales_orders" -> List.of("EN_PREPARATION", "FACTUREE", "LIVREE");
            case "purchase_orders" -> List.of("COMMANDEE", "RECEPTIONNEE", "PAYEE");
            case "payments" -> List.of("EN_ATTENTE", "VALIDE", "REJETE");
            case "shipments" -> List.of("EN_PREPARATION", "EN_TRANSIT", "DOCUMENTS_OK", "LIVRE");
            default -> List.<String>of(); };
        if (!allowed.contains(targetStatus)) {
            throw new IllegalArgumentException("Transition interdite de " + currentStatus + " vers " + targetStatus);
        }
    }

    private void requireKnownStatus(String workflow, String status) {
        var known = switch (workflow) {
            case "sales_orders" -> List.of("EN_PREPARATION", "FACTUREE", "LIVREE");
            case "purchase_orders" -> List.of("COMMANDEE", "RECEPTIONNEE", "PAYEE");
            case "payments" -> List.of("EN_ATTENTE", "VALIDE", "REJETE");
            case "shipments" -> List.of("EN_PREPARATION", "EN_TRANSIT", "DOCUMENTS_OK", "LIVRE");
            default -> List.<String>of();
        };
        if (!known.contains(status)) throw new IllegalArgumentException("Statut inconnu: " + status);
    }

    private static String initialStatus(String workflow) {
        return switch (workflow) {
            case "sales_orders" -> "EN_PREPARATION";
            case "purchase_orders" -> "COMMANDEE";
            case "payments" -> "EN_ATTENTE";
            case "shipments" -> "EN_PREPARATION";
            default -> throw new IllegalArgumentException("Workflow inconnu: " + workflow);
        };
    }

    private static String normalizedStatus(Object value) {
        var status = text(value).toUpperCase();
        if (status.isBlank()) throw new IllegalArgumentException("Le statut est obligatoire");
        return status;
    }

    private Map<String, Object> orderById(String table, String partnerColumn, long id) {
        var order = jdbc.queryForMap("""
                SELECT id, numero, %s, statut, total, order_date AS date, stock_applied AS "stockApplied", warehouse_id AS "warehouseId"
                FROM %s
                WHERE id = ?
                """.formatted(partnerColumn, table), id);
        order.put("lignes", orderLines(lineTable(table), id));
        return order;
    }

    private String lineTable(String orderTable) {
        return orderTable.equals("sales_orders") ? "sales_order_lines" : "purchase_order_lines";
    }

    private List<Map<String, Object>> orderLines(String lineTable, long orderId) {
        return jdbc.queryForList("""
                SELECT l.id, l.product_id AS "productId", COALESCE(p.reference, '') AS reference,
                       COALESCE(p.designation, l.designation) AS designation,
                       l.quantite, l.prix_unitaire AS "prixUnitaire", l.remise, l.tva,
                       l.total_ligne AS "totalLigne"
                FROM %s l
                LEFT JOIN products p ON p.id = l.product_id
                WHERE l.order_id = ?
                ORDER BY l.id
                """.formatted(lineTable), orderId);
    }

    private void replaceOrderLines(String lineTable, long orderId, List<OrderLineRequest> lines) {
        jdbc.update("DELETE FROM %s WHERE order_id = ?".formatted(lineTable), orderId);
        if (lines == null || lines.isEmpty()) return;
        for (var line : lines) {
            var productId = line.productId();
            var designation = text(line.designation());
            if (productId != null && designation.isBlank()) {
                designation = jdbc.queryForObject("SELECT designation FROM products WHERE id = ?", String.class, productId);
            }
            var quantity = decimal(line.quantite());
            if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("La quantite de ligne doit etre superieure a zero");
            }
            jdbc.update("""
                    INSERT INTO %s(order_id, product_id, designation, quantite, prix_unitaire, remise, tva, total_ligne)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """.formatted(lineTable),
                    orderId,
                    productId,
                    emptyToNull(designation),
                    quantity,
                    decimal(line.prixUnitaire()),
                    decimal(line.remise()),
                    decimal(line.tva()),
                    lineTotal(line));
        }
    }

    private BigDecimal orderTotal(OrderRequest payload) {
        if (payload.lignes() == null || payload.lignes().isEmpty()) {
            return decimal(payload.total());
        }
        return payload.lignes().stream()
                .map(this::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal lineTotal(OrderLineRequest line) {
        var base = decimal(line.quantite()).multiply(decimal(line.prixUnitaire()));
        var afterDiscount = base.subtract(decimal(line.remise()));
        var vat = afterDiscount.multiply(decimal(line.tva())).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return afterDiscount.add(vat).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private void applyOrderStockIfNeeded(String table, String partnerColumn, long orderId, String status) {
        var isSale = table.equals("sales_orders");
        var shouldApply = isSale ? List.of("FACTUREE", "LIVREE").contains(status) : List.of("RECEPTIONNEE", "PAYEE").contains(status);
        var stockApplied = Boolean.TRUE.equals(jdbc.queryForObject("SELECT stock_applied FROM %s WHERE id = ?".formatted(table), Boolean.class, orderId));
        if (stockApplied == shouldApply) return;
        var warehouseId = jdbc.queryForObject("SELECT warehouse_id FROM %s WHERE id=?".formatted(table), Long.class, orderId);
        warehouseId = requiredWarehouse(warehouseId);
        var lineTable = lineTable(table);
        var lines = jdbc.queryForList("""
                SELECT product_id AS "productId", designation, quantite
                FROM %s
                WHERE order_id = ? AND product_id IS NOT NULL
                """.formatted(lineTable), orderId);
        if (isSale && shouldApply) {
            for (var line : lines) {
                ensureEnoughWarehouseStock(warehouseId, ((Number) line.get("productId")).longValue(), decimal(line.get("quantite")));
            }
        }
        if (!isSale && shouldApply) for (var line:lines) ensureWarehouseCapacity(warehouseId, decimal(line.get("quantite")));
        for (var line : lines) {
            var productId = ((Number) line.get("productId")).longValue();
            var quantity = decimal(line.get("quantite"));
            var delta = (isSale == shouldApply) ? quantity.negate() : quantity;
            jdbc.update("UPDATE products SET stock_actuel = stock_actuel + ? WHERE id = ?", delta, productId);
            changeWarehouseStock(warehouseId, productId, delta);
            jdbc.update("""
                    INSERT INTO stock_movements(type, product_id, produit, quantite, movement_date, utilisateur, warehouse_id)
                    VALUES (?, ?, ?, ?, CURRENT_DATE, ?, ?)
                    """, (isSale == shouldApply) ? "SORTIE" : "ENTREE", productId, text(line.get("designation")), quantity, currentActor(), warehouseId);
        }
        jdbc.update("UPDATE %s SET stock_applied = ? WHERE id = ?".formatted(table), shouldApply, orderId);
        audit(shouldApply ? (isSale ? "SALE_STOCK_APPLIED" : "PURCHASE_STOCK_APPLIED") : "STOCK_REVERSED", table, orderId);
    }

    private void ensureEnoughStock(long productId, BigDecimal quantity) {
        var available = jdbc.queryForObject("SELECT stock_actuel FROM products WHERE id = ?", BigDecimal.class, productId);
        if (available == null || available.compareTo(quantity) < 0) {
            var designation = jdbc.queryForObject("SELECT designation FROM products WHERE id = ?", String.class, productId);
            throw new IllegalArgumentException("Stock insuffisant pour " + designation + " (disponible: " + (available == null ? BigDecimal.ZERO : available) + ")");
        }
    }

    private long requiredWarehouse(Long warehouseId) {
        Long id=warehouseId;
        if(id==null) id=jdbc.queryForObject("SELECT id FROM warehouses ORDER BY CASE WHEN nom='Depot principal' THEN 0 ELSE 1 END, id LIMIT 1",Long.class);
        if(id==null || jdbc.queryForObject("SELECT COUNT(*) FROM warehouses WHERE id=?",Integer.class,id)==0) throw new IllegalArgumentException("Un depot valide est obligatoire");
        return id;
    }
    private void ensureWarehouseCapacity(long warehouseId, BigDecimal incoming) {
        var row=jdbc.queryForMap("SELECT capacite,COALESCE((SELECT SUM(quantity) FROM warehouse_stocks WHERE warehouse_id=?),0) AS used FROM warehouses WHERE id=? FOR UPDATE",warehouseId,warehouseId);
        var capacity=decimal(row.get("capacite")); var used=decimal(row.get("used"));
        if(capacity.compareTo(BigDecimal.ZERO)>0 && used.add(incoming).compareTo(capacity)>0) throw new IllegalArgumentException("Capacite insuffisante dans ce depot");
    }
    private void ensureEnoughWarehouseStock(long warehouseId,long productId,BigDecimal quantity) {
        var available=jdbc.queryForObject("SELECT COALESCE(quantity,0) FROM warehouse_stocks WHERE warehouse_id=? AND product_id=?",BigDecimal.class,warehouseId,productId);
        if(available==null||available.compareTo(quantity)<0) throw new IllegalArgumentException("Stock insuffisant dans le depot selectionne");
    }
    private void changeWarehouseStock(long warehouseId,long productId,BigDecimal delta) {
        if(jdbc.update("UPDATE warehouse_stocks SET quantity=quantity+? WHERE warehouse_id=? AND product_id=?",delta,warehouseId,productId)==0){
            try { jdbc.update("INSERT INTO warehouse_stocks(warehouse_id,product_id,quantity) VALUES (?,?,?)",warehouseId,productId,delta); }
            catch(DataIntegrityViolationException ignored){ jdbc.update("UPDATE warehouse_stocks SET quantity=quantity+? WHERE warehouse_id=? AND product_id=?",delta,warehouseId,productId); }
        }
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

    private static void requireNonNegative(BigDecimal value, String message) {
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(message);
        }
    }

    private static void validateEmail(String value) {
        var email = text(value);
        if (!email.isBlank() && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Format email invalide");
        }
    }

    private static void validatePhone(String value) {
        var phone = text(value);
        if (!phone.isBlank() && !phone.matches("^[+0-9 .-]{6,20}$")) {
            throw new IllegalArgumentException("Format telephone invalide");
        }
    }

    public void audit(String action, String entityName, Object entityId) {
        jdbc.update("""
                INSERT INTO audit_events(actor, action, entity_name, entity_id)
                VALUES (?, ?, ?, ?)
                """, currentActor(), action, entityName, entityId == null ? null : String.valueOf(entityId));
    }

    private static String currentActor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return "system";
        }
        return authentication.getName();
    }

    public record ProductRequest(String reference, String designation, String description, Long categoryId,
                                 String categorie, String marque, String unite, BigDecimal stockActuel,
                                 BigDecimal stockMinimum, BigDecimal stockMaximum, BigDecimal prixAchat,
                                 BigDecimal prixVente, String fournisseurPrincipal) {}

    public record StockMovementRequest(String type, Long productId, String produit, BigDecimal quantite,
                                       String utilisateur, Long warehouseId) {}

    public record WarehouseRequest(String nom, String adresse, BigDecimal capacite) {}

    public record ClientRequest(String nomSociete, String ice, String adresse, String telephone, String email,
                                String pays, String ville, BigDecimal plafondCredit) {}

    public record SupplierRequest(String raisonSociale, String ice, String identifiantFiscal, String rc,
                                  String adresse, String telephone, String email, String pays, String ville) {}

    public record OrderRequest(String numero, String client, String fournisseur, String statut, BigDecimal total,
                               String date, List<OrderLineRequest> lignes, Long warehouseId) {
        public OrderRequest(String numero,String client,String fournisseur,String statut,BigDecimal total,String date,List<OrderLineRequest> lignes){this(numero,client,fournisseur,statut,total,date,lignes,null);}
    }

    public record OrderLineRequest(Long productId, String designation, BigDecimal quantite, BigDecimal prixUnitaire,
                                   BigDecimal remise, BigDecimal tva) {}

    public record PaymentRequest(String reference, String type, BigDecimal montant, String statut,
                                 String partnerType, String partnerName, String orderType, Long orderId, String date) {}

    public record ShipmentRequest(String reference, String mode, String port, String statut, String eta) {}

    public record StatusUpdateRequest(@NotBlank String statut) {}
    public record BulkStatusUpdateRequest(List<Long> ids, @NotBlank String statut) { public BulkStatusUpdateRequest { if(ids==null||ids.isEmpty()) throw new IllegalArgumentException("Selection vide"); if(ids.size()>100) throw new IllegalArgumentException("Maximum 100 operations"); } }
}
