package ma.pfe.erp.security;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class Permissions {
    private Permissions() {}

    public record Definition(String code, String module, String label, String level) {}

    public static final List<Definition> DEFINITIONS = List.of(
            d("DASHBOARD_VIEW","Pilotage","Tableau de bord","VIEW"), d("DASHBOARD_EXPORT","Pilotage","Tableau de bord","EXPORT"), d("AI_USE","Pilotage","Assistant IA","MANAGE"),
            d("AUDIT_VIEW","Administration","Audit","VIEW"), d("AUDIT_EXPORT","Administration","Audit","EXPORT"), d("USERS_VIEW","Administration","Utilisateurs et rôles","VIEW"), d("USERS_MANAGE","Administration","Utilisateurs et rôles","MANAGE"),
            d("PRODUCTS_VIEW","Catalogue","Produits","VIEW"), d("PRODUCTS_MANAGE","Catalogue","Produits","MANAGE"), d("CATEGORIES_VIEW","Catalogue","Catégories","VIEW"), d("CATEGORIES_MANAGE","Catalogue","Catégories","MANAGE"),
            d("SUPPLIERS_VIEW","Catalogue","Fournisseurs","VIEW"), d("SUPPLIERS_MANAGE","Catalogue","Fournisseurs","MANAGE"), d("CLIENTS_VIEW","Catalogue","Clients","VIEW"), d("CLIENTS_MANAGE","Catalogue","Clients","MANAGE"),
            d("STOCK_VIEW","Stock","Vue stock","VIEW"), d("STOCK_EXPORT","Stock","Vue stock","EXPORT"), d("MOVEMENTS_VIEW","Stock","Mouvements","VIEW"), d("MOVEMENTS_MANAGE","Stock","Mouvements","MANAGE"),
            d("WAREHOUSES_VIEW","Stock","Dépôts","VIEW"), d("WAREHOUSES_MANAGE","Stock","Dépôts","MANAGE"),
            d("SALES_VIEW","Opérations","Ventes","VIEW"), d("SALES_MANAGE","Opérations","Ventes","MANAGE"), d("SALES_EXPORT","Opérations","Ventes","EXPORT"),
            d("PURCHASES_VIEW","Opérations","Achats","VIEW"), d("PURCHASES_MANAGE","Opérations","Achats","MANAGE"), d("PURCHASES_EXPORT","Opérations","Achats","EXPORT"),
            d("FINANCE_VIEW","Opérations","Finance","VIEW"), d("FINANCE_MANAGE","Opérations","Finance","MANAGE"), d("FINANCE_EXPORT","Opérations","Finance","EXPORT"),
            d("SHIPMENTS_VIEW","Opérations","Import / Export","VIEW"), d("SHIPMENTS_MANAGE","Opérations","Import / Export","MANAGE")
    );
    public static final Set<String> ALL = DEFINITIONS.stream().map(Definition::code).collect(Collectors.toUnmodifiableSet());
    private static Definition d(String code,String module,String label,String level){return new Definition(code,module,label,level);}
}
