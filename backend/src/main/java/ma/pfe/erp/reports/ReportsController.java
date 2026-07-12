package ma.pfe.erp.reports;

import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {
    private final JdbcTemplate jdbc;

    public ReportsController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/{type}.csv")
    public ResponseEntity<byte[]> csv(@PathVariable String type) {
        var data = rows(type);
        var headers = columns(type);
        var out = new StringBuilder("\uFEFF");
        out.append(headers.stream().map(Column::label).reduce((a, b) -> a + ";" + b).orElse("")).append("\r\n");
        for (var row : data) out.append(headers.stream().map(c -> csvCell(row.get(c.key()))).reduce((a,b) -> a + ";" + b).orElse("")).append("\r\n");
        return download(out.toString().getBytes(StandardCharsets.UTF_8), "rapport-" + type + ".csv", "text/csv; charset=UTF-8");
    }

    @GetMapping("/{type}.xlsx")
    public ResponseEntity<byte[]> xlsx(@PathVariable String type) throws Exception {
        var data = rows(type); var columns = columns(type);
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Rapport");
            var headerStyle = workbook.createCellStyle();
            var font = workbook.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font); headerStyle.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex()); headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var header = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) { var cell = header.createCell(i); cell.setCellValue(columns.get(i).label()); cell.setCellStyle(headerStyle); }
            for (int r = 0; r < data.size(); r++) {
                var excelRow = sheet.createRow(r + 1);
                for (int c = 0; c < columns.size(); c++) excelRow.createCell(c).setCellValue(display(data.get(r).get(columns.get(c).key())));
            }
            sheet.createFreezePane(0, 1); sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(0, data.size()), 0, columns.size() - 1));
            for (int i = 0; i < columns.size(); i++) { sheet.autoSizeColumn(i); sheet.setColumnWidth(i, Math.min(16000, sheet.getColumnWidth(i) + 700)); }
            workbook.write(output);
            return download(output.toByteArray(), "rapport-" + type + ".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }
    }

    @GetMapping("/{type}.pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable String type) throws Exception {
        var data = rows(type);
        var body = type.equals("stock") ? stockPdf(data) : tablePdf("Rapport " + label(type), data, columns(type));
        return download(body, "rapport-" + type + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/documents/{kind}/{id}.pdf")
    public ResponseEntity<byte[]> document(@PathVariable String kind, @PathVariable long id) throws Exception {
        var document = individualDocument(kind, id);
        return download(tablePdf(document.title(), document.rows(), document.columns()), kind + "-" + id + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    private DocumentData individualDocument(String kind, long id) {
        return switch (kind) {
            case "sale" -> orderDocument("Bon de livraison", "sales_orders", "sales_order_lines", "client", id);
            case "purchase" -> orderDocument("Bon de commande", "purchase_orders", "purchase_order_lines", "fournisseur", id);
            case "client" -> partnerDocument("Fiche client", "clients", "nom_societe", id);
            case "supplier" -> partnerDocument("Fiche fournisseur", "suppliers", "raison_sociale", id);
            default -> throw new IllegalArgumentException("Document inconnu: " + kind);
        };
    }

    private DocumentData orderDocument(String title, String orderTable, String linesTable, String partner, long id) {
        var order = jdbc.queryForMap("SELECT numero, " + partner + ", statut, total, order_date FROM " + orderTable + " WHERE id = ?", id);
        var lines = jdbc.queryForList("SELECT designation, quantite, prix_unitaire, remise, tva, total_ligne FROM " + linesTable + " WHERE order_id = ? ORDER BY id", id);
        return new DocumentData(title + " " + order.get("numero") + " - " + order.get(partner), lines,
                List.of(new Column("designation","Article",34), new Column("quantite","Quantite",12), new Column("prix_unitaire","Prix",14), new Column("remise","Remise %",12), new Column("tva","TVA %",10), new Column("total_ligne","Total",14)));
    }

    private DocumentData partnerDocument(String title, String table, String nameColumn, long id) {
        var rows = jdbc.queryForList("SELECT " + nameColumn + " AS nom, ice, telephone, email, ville, pays FROM " + table + " WHERE id = ?", id);
        if (rows.isEmpty()) throw new IllegalArgumentException("Partenaire introuvable");
        return new DocumentData(title, rows, List.of(new Column("nom","Nom",28), new Column("ice","ICE",18), new Column("telephone","Telephone",18), new Column("email","Email",28), new Column("ville","Ville",16), new Column("pays","Pays",14)));
    }

    private byte[] stockPdf(List<Map<String,Object>> rows) throws Exception {
        long alerts = rows.stream().filter(this::belowThreshold).count();
        var stockValue = rows.stream().map(row -> decimal(row.get("stock_actuel")).multiply(decimal(row.get("prix_achat"))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var summaries = List.of(
                new PdfTableRenderer.Summary("References", String.valueOf(rows.size())),
                new PdfTableRenderer.Summary("Produits sous seuil", String.valueOf(alerts)),
                new PdfTableRenderer.Summary("Valeur du stock", money(stockValue))
        );
        var pdfColumns = List.of(
                pdfColumn("reference", "Reference", 105, false, this::display),
                pdfColumn("designation", "Designation", 210, false, this::display),
                pdfColumn("categorie", "Categorie", 95, false, this::display),
                pdfColumn("stock_actuel", "Stock", 75, true, this::quantity),
                pdfColumn("stock_minimum", "Minimum", 75, true, this::quantity),
                pdfColumn("prix_achat", "Prix achat", 105, true, this::money),
                pdfColumn("prix_vente", "Prix vente", 105, true, this::money)
        );
        return new PdfTableRenderer().render(new PdfTableRenderer.Report(
                "Rapport de stock", "Etat valorise du catalogue et suivi des seuils", LocalDateTime.now(), summaries,
                rows, pdfColumns, this::belowThreshold));
    }

    private byte[] tablePdf(String title, List<Map<String,Object>> rows, List<Column> columns) throws Exception {
        float total = columns.stream().mapToInt(Column::width).sum();
        var pdfColumns = columns.stream().map(column -> {
            float width = 770f * column.width() / total;
            boolean numeric = Set.of("total", "montant", "quantite", "prix_unitaire", "remise", "tva", "total_ligne", "lignes", "order_id").contains(column.key());
            return pdfColumn(column.key(), column.label(), width, numeric, numeric ? this::number : this::display);
        }).toList();
        return new PdfTableRenderer().render(new PdfTableRenderer.Report(title, "Document genere par AMP Stock", LocalDateTime.now(),
                List.of(), rows, pdfColumns, row -> false));
    }

    private PdfTableRenderer.Column pdfColumn(String key, String label, float width, boolean right, java.util.function.Function<Object,String> formatter) {
        return new PdfTableRenderer.Column(key, label, width, right ? PdfTableRenderer.Alignment.RIGHT : PdfTableRenderer.Alignment.LEFT, formatter);
    }
    private boolean belowThreshold(Map<String,Object> row) { return decimal(row.get("stock_actuel")).compareTo(decimal(row.get("stock_minimum"))) <= 0; }
    private BigDecimal decimal(Object value) { if (value == null) return BigDecimal.ZERO; if (value instanceof BigDecimal b) return b; if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue()); try { return new BigDecimal(String.valueOf(value)); } catch (NumberFormatException ignored) { return BigDecimal.ZERO; } }
    private String quantity(Object value) { return new DecimalFormat("#,##0.00").format(decimal(value)); }
    private String number(Object value) { return value instanceof Number ? new DecimalFormat("#,##0.##").format(value) : display(value); }
    private String money(Object value) { return new DecimalFormat("#,##0.00 'MAD'").format(decimal(value)); }
    private String csvCell(Object value) { return "\"" + display(value).replace("\"", "\"\"") + "\""; }
    private String display(Object value) { return value == null ? "-" : value instanceof Boolean b ? (b ? "Oui" : "Non") : String.valueOf(value); }
    private ResponseEntity<byte[]> download(byte[] bytes, String filename, String contentType) { return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\""+filename+"\"").contentType(MediaType.parseMediaType(contentType)).contentLength(bytes.length).body(bytes); }
    private String label(String type) { return switch(type){case "stock"->"du stock";case "sales"->"des ventes";case "purchases"->"des achats";case "payments"->"des paiements";default->type;}; }

    private List<Map<String,Object>> rows(String type) { return switch(type) {
        case "stock" -> jdbc.queryForList("SELECT p.reference, p.designation, c.nom AS categorie, p.stock_actuel, p.stock_minimum, p.prix_achat, p.prix_vente FROM products p LEFT JOIN categories c ON c.id=p.category_id ORDER BY p.designation");
        case "sales" -> jdbc.queryForList("SELECT so.numero, so.client, so.statut, so.total, so.order_date, COUNT(sol.id) AS lignes FROM sales_orders so LEFT JOIN sales_order_lines sol ON sol.order_id=so.id GROUP BY so.id ORDER BY so.order_date DESC,so.id DESC");
        case "purchases" -> jdbc.queryForList("SELECT po.numero, po.fournisseur, po.statut, po.total, po.order_date, COUNT(pol.id) AS lignes FROM purchase_orders po LEFT JOIN purchase_order_lines pol ON pol.order_id=po.id GROUP BY po.id ORDER BY po.order_date DESC,po.id DESC");
        case "payments" -> jdbc.queryForList("SELECT reference,type,partner_name,order_type,order_id,montant,statut FROM payments ORDER BY id DESC");
        default -> throw new IllegalArgumentException("Rapport inconnu: " + type);
    }; }
    private List<Column> columns(String type) { return switch(type) {
        case "stock" -> List.of(new Column("reference","Reference",16),new Column("designation","Designation",30),new Column("categorie","Categorie",16),new Column("stock_actuel","Stock",10),new Column("stock_minimum","Minimum",10),new Column("prix_achat","Achat",12),new Column("prix_vente","Vente",12));
        case "sales" -> List.of(new Column("numero","Numero",18),new Column("client","Client",28),new Column("statut","Statut",18),new Column("total","Total",14),new Column("order_date","Date",14),new Column("lignes","Lignes",8));
        case "purchases" -> List.of(new Column("numero","Numero",18),new Column("fournisseur","Fournisseur",28),new Column("statut","Statut",18),new Column("total","Total",14),new Column("order_date","Date",14),new Column("lignes","Lignes",8));
        case "payments" -> List.of(new Column("reference","Reference",18),new Column("type","Type",18),new Column("partner_name","Partenaire",26),new Column("order_type","Commande",12),new Column("order_id","ID",8),new Column("montant","Montant",14),new Column("statut","Statut",18));
        default -> throw new IllegalArgumentException("Rapport inconnu: " + type);
    }; }
    private record Column(String key,String label,int width) {}
    private record DocumentData(String title,List<Map<String,Object>> rows,List<Column> columns) {}
}
