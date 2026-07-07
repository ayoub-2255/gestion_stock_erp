package ma.pfe.erp.ai;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final PersistentErpService data;

    @Value("${app.groq-api-key:}")
    private String groqApiKey;

    public AiController(PersistentErpService data) {
        this.data = data;
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> request) {
        var question = request.getOrDefault("question", "").toLowerCase(Locale.ROOT);
        var dashboard = data.dashboard();
        var alerts = data.alerts();
        var sales = data.sales();
        var payments = data.payments();
        String answer;
        if (question.contains("rupture") || question.contains("stock") || question.contains("reassort")) {
            answer = "Priorite stock: " + alerts.size() + " produit(s) sous seuil. Produits a traiter: " + alerts.stream().limit(5).toList()
                    + ". Action recommandee: verifier les achats en cours, creer un reassort pour les references critiques et bloquer les ventes si le stock disponible est insuffisant. Valeur stock: "
                    + dashboard.get("valeurStock") + " MAD.";
        } else if (question.contains("chiffre") || question.contains("vente")) {
            answer = "Synthese ventes: chiffre d'affaires cumule " + dashboard.get("chiffreAffaires") + " MAD pour " + sales.size()
                    + " commande(s). Ventes recentes: " + sales.stream().limit(3).toList()
                    + ". Point de controle: valider le stock avant passage en facturee/livree.";
        } else if (question.contains("paiement") || question.contains("finance")) {
            answer = "Synthese finance: " + dashboard.get("paiementsEnAttente") + " paiement(s) en attente pour "
                    + dashboard.get("montantPaiementsEnAttente") + " MAD. Paiements recents: " + payments.stream().limit(4).toList()
                    + ". Action recommandee: relancer les encaissements en attente et verifier les decaissements valides.";
        } else if (question.contains("fournisseur")) {
            answer = "Fournisseur performant demo: Maroc Polymere, grace a une reception recente et un volume d'achat de " + dashboard.get("achatsMensuels") + " MAD.";
        } else {
            answer = "Synthese IA locale: " + alerts.size() + " alerte(s) stock, chiffre d'affaires " + dashboard.get("chiffreAffaires")
                    + " MAD, paiements en attente " + dashboard.get("paiementsEnAttente")
                    + ". Priorites: reassort, validation stock avant ventes, relance paiements.";
        }
        return Map.of("provider", groqApiKey == null || groqApiKey.isBlank() ? "fallback-local" : "groq-ready",
                "answer", answer);
    }
}
