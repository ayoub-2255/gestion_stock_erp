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
        String answer;
        if (question.contains("rupture") || question.contains("stock")) {
            answer = "Les produits a surveiller sont: " + dashboard.get("produitsRupture") + ". Valeur du stock: " + dashboard.get("valeurStock") + " MAD.";
        } else if (question.contains("chiffre") || question.contains("vente")) {
            answer = "Le chiffre d'affaires demo du mois est de " + dashboard.get("chiffreAffaires") + " MAD. Les produits les plus vendus: " + dashboard.get("produitsPlusVendus") + ".";
        } else if (question.contains("fournisseur")) {
            answer = "Fournisseur performant demo: Maroc Polymere, grace a une reception recente et un volume d'achat de " + dashboard.get("achatsMensuels") + " MAD.";
        } else {
            answer = "Synthese IA locale: surveiller les ruptures, prioriser le reassort PVC/Sanitaire et relancer les paiements en attente.";
        }
        return Map.of("provider", groqApiKey == null || groqApiKey.isBlank() ? "fallback-local" : "groq-ready",
                "answer", answer);
    }
}
