package ma.pfe.erp.demo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory demo fixture used by legacy tests only. Runtime controllers use PersistentErpService.
 */
@Deprecated(forRemoval = false)
public class ErpDataService {
    private final AtomicLong ids = new AtomicLong(100);
    private final List<Map<String, Object>> products = new ArrayList<>();
    private final List<Map<String, Object>> stockMovements = new ArrayList<>();
    private final List<Map<String, Object>> clients = new ArrayList<>();
    private final List<Map<String, Object>> suppliers = new ArrayList<>();
    private final List<Map<String, Object>> sales = new ArrayList<>();
    private final List<Map<String, Object>> purchases = new ArrayList<>();
    private final List<Map<String, Object>> payments = new ArrayList<>();

    public ErpDataService() {
        seed();
    }

    private void seed() {
        products.add(item("id", 1, "reference", "PVC-TUBE-110", "designation", "Tube PVC evacuation 110mm", "categorie", "PVC",
                "marque", "Atlas Plast", "unite", "Piece", "stockActuel", 42, "stockMinimum", 20, "prixAchat", 35, "prixVente", 58));
        products.add(item("id", 2, "reference", "SAN-MIT-001", "designation", "Mitigeur lavabo chromee", "categorie", "Sanitaire",
                "marque", "AquaPro", "unite", "Piece", "stockActuel", 8, "stockMinimum", 15, "prixAchat", 180, "prixVente", 265));
        products.add(item("id", 3, "reference", "PVC-RAC-050", "designation", "Raccord PVC pression 50mm", "categorie", "PVC",
                "marque", "Atlas Plast", "unite", "Piece", "stockActuel", 120, "stockMinimum", 40, "prixAchat", 7, "prixVente", 13));

        clients.add(item("id", 1, "nomSociete", "Bati Nord SARL", "ice", "001458879000012", "ville", "Tanger", "plafondCredit", 80000));
        suppliers.add(item("id", 1, "raisonSociale", "Maroc Polymere", "ice", "002245619000044", "pays", "Maroc", "ville", "Casablanca"));

        stockMovements.add(item("id", 1, "type", "ENTREE", "produit", "Tube PVC evacuation 110mm", "quantite", 50, "date", LocalDate.now().minusDays(4)));
        stockMovements.add(item("id", 2, "type", "SORTIE", "produit", "Mitigeur lavabo chromee", "quantite", 12, "date", LocalDate.now().minusDays(2)));

        sales.add(item("id", 1, "numero", "VTE-2026-001", "client", "Bati Nord SARL", "statut", "FACTUREE", "total", 18750, "date", LocalDate.now()));
        purchases.add(item("id", 1, "numero", "ACH-2026-001", "fournisseur", "Maroc Polymere", "statut", "RECEPTIONNEE", "total", 12300, "date", LocalDate.now().minusDays(5)));
        payments.add(item("id", 1, "reference", "PAY-001", "type", "ENCAISSEMENT", "montant", 9000, "statut", "EN_ATTENTE"));
    }

    public List<Map<String, Object>> products() {
        return products;
    }

    public Map<String, Object> addProduct(Map<String, Object> product) {
        product.put("id", ids.incrementAndGet());
        product.putIfAbsent("stockActuel", 0);
        product.putIfAbsent("stockMinimum", 0);
        products.add(product);
        return product;
    }

    public List<Map<String, Object>> stockMovements() {
        return stockMovements;
    }

    public Map<String, Object> addStockMovement(Map<String, Object> movement) {
        movement.put("id", ids.incrementAndGet());
        movement.putIfAbsent("date", LocalDate.now());
        stockMovements.add(movement);
        return movement;
    }

    public List<Map<String, Object>> clients() { return clients; }
    public List<Map<String, Object>> suppliers() { return suppliers; }
    public List<Map<String, Object>> sales() { return sales; }
    public List<Map<String, Object>> purchases() { return purchases; }
    public List<Map<String, Object>> payments() { return payments; }

    public Map<String, Object> dashboard() {
        var stockValue = products.stream()
                .map(p -> BigDecimal.valueOf(number(p.get("stockActuel")) * number(p.get("prixAchat"))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var revenue = sales.stream().mapToDouble(s -> number(s.get("total"))).sum();
        var purchaseTotal = purchases.stream().mapToDouble(p -> number(p.get("total"))).sum();
        var lowStock = products.stream()
                .filter(p -> number(p.get("stockActuel")) <= number(p.get("stockMinimum")))
                .toList();
        return item(
                "valeurStock", stockValue,
                "chiffreAffaires", revenue,
                "achatsMensuels", purchaseTotal,
                "produitsRupture", lowStock,
                "commandesEnAttente", 3,
                "paiementsEnAttente", payments.size(),
                "ventesParMois", List.of(9200, 12800, 15600, 18750),
                "achatsParMois", List.of(5100, 7600, 9400, 12300),
                "produitsPlusVendus", List.of("Tube PVC 110mm", "Raccord PVC 50mm", "Mitigeur lavabo")
        );
    }

    private static double number(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        return Double.parseDouble(String.valueOf(value));
    }

    public static Map<String, Object> item(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
