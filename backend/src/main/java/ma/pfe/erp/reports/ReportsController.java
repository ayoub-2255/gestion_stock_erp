package ma.pfe.erp.reports;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {
    private final JdbcTemplate jdbc;

    public ReportsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/{type}.csv")
    public ResponseEntity<String> csv(@PathVariable String type) {
        var rows = rows(type);
        var body = toCsv(rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rapport-" + type + ".csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(body);
    }

    @GetMapping("/{type}.pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable String type) {
        var title = "Rapport " + type + " - " + LocalDate.now();
        var body = tablePdf(title, rows(type), columns(type));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rapport-" + type + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(body);
    }

    private List<Map<String, Object>> rows(String type) {
        return switch (type) {
            case "stock" -> jdbc.queryForList("""
                    SELECT p.reference, p.designation, c.nom AS categorie, p.stock_actuel, p.stock_minimum, p.prix_achat, p.prix_vente
                    FROM products p
                    LEFT JOIN categories c ON c.id = p.category_id
                    ORDER BY p.designation
                    """);
            case "sales" -> jdbc.queryForList("""
                    SELECT so.numero, so.client, so.statut, so.total, so.order_date, so.stock_applied,
                           COUNT(sol.id) AS lignes
                    FROM sales_orders so
                    LEFT JOIN sales_order_lines sol ON sol.order_id = so.id
                    GROUP BY so.id
                    ORDER BY so.order_date DESC, so.id DESC
                    """);
            case "purchases" -> jdbc.queryForList("""
                    SELECT po.numero, po.fournisseur, po.statut, po.total, po.order_date, po.stock_applied,
                           COUNT(pol.id) AS lignes
                    FROM purchase_orders po
                    LEFT JOIN purchase_order_lines pol ON pol.order_id = po.id
                    GROUP BY po.id
                    ORDER BY po.order_date DESC, po.id DESC
                    """);
            case "payments" -> jdbc.queryForList("""
                    SELECT reference, type, partner_name, order_type, order_id, montant, statut
                    FROM payments
                    ORDER BY id DESC
                    """);
            default -> throw new IllegalArgumentException("Rapport inconnu: " + type);
        };
    }

    private String toCsv(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "message\nAucune donnee\n";
        var headers = rows.get(0).keySet().stream().toList();
        var csv = new StringBuilder(String.join(",", headers)).append("\n");
        for (var row : rows) {
            csv.append(headers.stream().map(header -> csvCell(row.get(header))).reduce((a, b) -> a + "," + b).orElse("")).append("\n");
        }
        return csv.toString();
    }

    private String csvCell(Object value) {
        var text = value == null ? "" : String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private List<Column> columns(String type) {
        return switch (type) {
            case "stock" -> List.of(
                    new Column("reference", "Reference", 14),
                    new Column("designation", "Designation", 28),
                    new Column("categorie", "Categorie", 12),
                    new Column("stock_actuel", "Stock", 10),
                    new Column("stock_minimum", "Min", 10),
                    new Column("prix_achat", "Achat", 10),
                    new Column("prix_vente", "Vente", 10)
            );
            case "sales" -> List.of(
                    new Column("numero", "Numero", 16),
                    new Column("client", "Client", 22),
                    new Column("statut", "Statut", 16),
                    new Column("total", "Total", 12),
                    new Column("order_date", "Date", 12),
                    new Column("stock_applied", "Stock", 8),
                    new Column("lignes", "Lignes", 8)
            );
            case "purchases" -> List.of(
                    new Column("numero", "Numero", 16),
                    new Column("fournisseur", "Fournisseur", 22),
                    new Column("statut", "Statut", 16),
                    new Column("total", "Total", 12),
                    new Column("order_date", "Date", 12),
                    new Column("stock_applied", "Stock", 8),
                    new Column("lignes", "Lignes", 8)
            );
            case "payments" -> List.of(
                    new Column("reference", "Reference", 18),
                    new Column("type", "Type", 18),
                    new Column("partner_name", "Partenaire", 22),
                    new Column("order_type", "Commande", 10),
                    new Column("montant", "Montant", 14),
                    new Column("statut", "Statut", 18)
            );
            default -> throw new IllegalArgumentException("Rapport inconnu: " + type);
        };
    }

    private byte[] tablePdf(String title, List<Map<String, Object>> rows, List<Column> columns) {
        var content = new StringBuilder();
        content.append("BT /F1 16 Tf 36 806 Td (").append(pdfText(title)).append(") Tj ET\n");
        content.append("BT /F2 9 Tf 36 786 Td (")
                .append(pdfText(rows.size() + " ligne(s) - genere le " + LocalDate.now()))
                .append(") Tj ET\n");
        content.append("BT /F2 8 Tf 36 760 Td (").append(pdfText(formatHeader(columns))).append(") Tj ET\n");
        content.append("BT /F2 8 Tf 36 748 Td (").append(pdfText("-".repeat(Math.min(118, formatHeader(columns).length())))).append(") Tj ET\n");

        var y = 732;
        var count = 0;
        for (var row : rows) {
            if (count >= 34) {
                content.append("BT /F2 8 Tf 36 ").append(y).append(" Td (")
                        .append(pdfText("... rapport tronque a 34 lignes dans l apercu PDF"))
                        .append(") Tj ET\n");
                break;
            }
            content.append("BT /F2 8 Tf 36 ").append(y).append(" Td (")
                    .append(pdfText(formatRow(row, columns)))
                    .append(") Tj ET\n");
            y -= 18;
            count++;
        }
        var stream = content.toString();
        var objects = new String[]{
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 842 595] /Resources << /Font << /F1 4 0 R /F2 6 0 R >> >> /Contents 5 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
                "<< /Length " + stream.getBytes(StandardCharsets.UTF_8).length + " >>\nstream\n" + stream + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>"
        };
        var pdf = new StringBuilder("%PDF-1.4\n");
        var offsets = new java.util.ArrayList<Integer>();
        for (var i = 0; i < objects.length; i++) {
            offsets.add(pdf.length());
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        var xref = pdf.length();
        pdf.append("xref\n0 ").append(objects.length + 1).append("\n0000000000 65535 f \n");
        for (var offset : offsets) {
            pdf.append(String.format("%010d 00000 n \n", offset));
        }
        pdf.append("trailer << /Size ").append(objects.length + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF");
        return pdf.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String pdfText(String value) {
        return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private String formatHeader(List<Column> columns) {
        return columns.stream()
                .map(column -> pad(column.label(), column.width()))
                .reduce((left, right) -> left + "  " + right)
                .orElse("");
    }

    private String formatRow(Map<String, Object> row, List<Column> columns) {
        return columns.stream()
                .map(column -> pad(displayValue(row.get(column.key())), column.width()))
                .reduce((left, right) -> left + "  " + right)
                .orElse("");
    }

    private String displayValue(Object value) {
        if (value == null) return "-";
        if (value instanceof Boolean bool) return bool ? "Oui" : "Non";
        return String.valueOf(value).replace('\n', ' ').replace('\r', ' ');
    }

    private String pad(String value, int width) {
        var normalized = value == null ? "-" : value.trim();
        if (normalized.length() > width) {
            normalized = normalized.substring(0, Math.max(0, width - 1)) + ".";
        }
        return String.format("%-" + width + "s", normalized);
    }

    private record Column(String key, String label, int width) {}
}
