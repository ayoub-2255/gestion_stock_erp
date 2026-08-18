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
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {
    private final JdbcTemplate jdbc;

    public ReportsController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/{type}.csv")
    public ResponseEntity<byte[]> csvEndpoint(@PathVariable String type,
            @RequestParam(required=false) String dateFrom,@RequestParam(required=false) String dateTo,
            @RequestParam(required=false) String partner,@RequestParam(required=false) Long categoryId,
            @RequestParam(required=false) String status,@RequestParam(required=false) String paymentType,
            @RequestParam(defaultValue="false") boolean lowStock,@RequestParam(required=false) String title) {
        return csv(type,new ReportFilter(dateFrom,dateTo,partner,categoryId,status,paymentType,lowStock,title,null,null));
    }

    @GetMapping("/{type}.xlsx")
    public ResponseEntity<byte[]> xlsxEndpoint(@PathVariable String type,
            @RequestParam(required=false) String dateFrom,@RequestParam(required=false) String dateTo,
            @RequestParam(required=false) String partner,@RequestParam(required=false) Long categoryId,
            @RequestParam(required=false) String status,@RequestParam(required=false) String paymentType,
            @RequestParam(defaultValue="false") boolean lowStock,@RequestParam(required=false) String title) throws Exception {
        return xlsx(type,new ReportFilter(dateFrom,dateTo,partner,categoryId,status,paymentType,lowStock,title,null,null));
    }

    @GetMapping("/{type}.pdf")
    public ResponseEntity<byte[]> pdfEndpoint(@PathVariable String type,
            @RequestParam(required=false) String dateFrom,@RequestParam(required=false) String dateTo,
            @RequestParam(required=false) String partner,@RequestParam(required=false) Long categoryId,
            @RequestParam(required=false) String status,@RequestParam(required=false) String paymentType,
            @RequestParam(defaultValue="false") boolean lowStock,@RequestParam(required=false) String title) throws Exception {
        return pdf(type,new ReportFilter(dateFrom,dateTo,partner,categoryId,status,paymentType,lowStock,title,null,null));
    }

    @GetMapping("/audit.csv") public ResponseEntity<byte[]> auditCsv(@RequestParam(defaultValue="") String search,@RequestParam(required=false) String action,@RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) String title){return csv("audit",new ReportFilter(from,to,null,null,null,null,false,title,search,action));}
    @GetMapping("/audit.xlsx") public ResponseEntity<byte[]> auditXlsx(@RequestParam(defaultValue="") String search,@RequestParam(required=false) String action,@RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) String title)throws Exception{return xlsx("audit",new ReportFilter(from,to,null,null,null,null,false,title,search,action));}
    @GetMapping("/audit.pdf") public ResponseEntity<byte[]> auditPdf(@RequestParam(defaultValue="") String search,@RequestParam(required=false) String action,@RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) String title)throws Exception{return pdf("audit",new ReportFilter(from,to,null,null,null,null,false,title,search,action));}

    // Convenience methods retained for focused unit tests and backwards-compatible callers.
    ResponseEntity<byte[]> csv(String type) { return csv(type,ReportFilter.empty()); }
    ResponseEntity<byte[]> xlsx(String type) throws Exception { return xlsx(type,ReportFilter.empty()); }
    ResponseEntity<byte[]> pdf(String type) throws Exception { return pdf(type,ReportFilter.empty()); }

    private ResponseEntity<byte[]> csv(String type,ReportFilter filter) {
        var data=rows(type,filter);var headers=columns(type);var out=new StringBuilder("\uFEFF");
        out.append(headers.stream().map(Column::label).reduce((a,b)->a+";"+b).orElse("")).append("\r\n");
        for(var row:data)out.append(headers.stream().map(c->csvCell(row.get(c.key()))).reduce((a,b)->a+";"+b).orElse("")).append("\r\n");
        return download(out.toString().getBytes(StandardCharsets.UTF_8),filename(type,filter,"csv"),"text/csv; charset=UTF-8");
    }

    private ResponseEntity<byte[]> xlsx(String type,ReportFilter filter) throws Exception {
        var data=rows(type,filter);var columns=columns(type);
        try(var workbook=new XSSFWorkbook();var output=new ByteArrayOutputStream()){
            var sheet=workbook.createSheet("Rapport");var headerStyle=workbook.createCellStyle();var font=workbook.createFont();
            font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());headerStyle.setFont(font);headerStyle.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var header=sheet.createRow(0);for(int i=0;i<columns.size();i++){var cell=header.createCell(i);cell.setCellValue(columns.get(i).label());cell.setCellStyle(headerStyle);}
            for(int r=0;r<data.size();r++){var excelRow=sheet.createRow(r+1);for(int c=0;c<columns.size();c++)excelRow.createCell(c).setCellValue(display(data.get(r).get(columns.get(c).key())));}
            sheet.createFreezePane(0,1);sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0,Math.max(0,data.size()),0,columns.size()-1));
            for(int i=0;i<columns.size();i++){sheet.autoSizeColumn(i);sheet.setColumnWidth(i,Math.min(16000,sheet.getColumnWidth(i)+700));}
            workbook.write(output);return download(output.toByteArray(),filename(type,filter,"xlsx"),"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }
    }

    private ResponseEntity<byte[]> pdf(String type,ReportFilter filter) throws Exception {
        var data=rows(type,filter);var title=reportTitle(type,filter);
        var body=type.equals("stock")?stockPdf(data,title):tablePdf(title,data,columns(type));
        return download(body,filename(type,filter,"pdf"),MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/documents/{kind}/{id}.pdf")
    public ResponseEntity<byte[]> document(@PathVariable String kind,@PathVariable long id) throws Exception {
        var document=individualDocument(kind,id);return download(tablePdf(document.title(),document.rows(),document.columns()),kind+"-"+id+".pdf",MediaType.APPLICATION_PDF_VALUE);
    }

    private DocumentData individualDocument(String kind,long id){return switch(kind){
        case "sale"->orderDocument("Bon de livraison","sales_orders","sales_order_lines","client",id);
        case "purchase"->orderDocument("Bon de commande","purchase_orders","purchase_order_lines","fournisseur",id);
        case "client"->partnerDocument("Fiche client","clients","nom_societe",id);
        case "supplier"->partnerDocument("Fiche fournisseur","suppliers","raison_sociale",id);
        default->throw new IllegalArgumentException("Document inconnu: "+kind);};}
    private DocumentData orderDocument(String title,String orderTable,String linesTable,String partner,long id){var order=jdbc.queryForMap("SELECT numero, "+partner+", statut, total, order_date FROM "+orderTable+" WHERE id = ?",id);var lines=jdbc.queryForList("SELECT designation, quantite, prix_unitaire, remise, tva, total_ligne FROM "+linesTable+" WHERE order_id = ? ORDER BY id",id);return new DocumentData(title+" "+order.get("numero")+" - "+order.get(partner),lines,List.of(new Column("designation","Article",34),new Column("quantite","Quantite",12),new Column("prix_unitaire","Prix",14),new Column("remise","Remise %",12),new Column("tva","TVA %",10),new Column("total_ligne","Total",14)));}
    private DocumentData partnerDocument(String title,String table,String nameColumn,long id){var rows=jdbc.queryForList("SELECT "+nameColumn+" AS nom, ice, telephone, email, ville, pays FROM "+table+" WHERE id = ?",id);if(rows.isEmpty())throw new IllegalArgumentException("Partenaire introuvable");return new DocumentData(title,rows,List.of(new Column("nom","Nom",28),new Column("ice","ICE",18),new Column("telephone","Telephone",18),new Column("email","Email",28),new Column("ville","Ville",16),new Column("pays","Pays",14)));}

    private byte[] stockPdf(List<Map<String,Object>> rows,String title)throws Exception{long alerts=rows.stream().filter(this::belowThreshold).count();var stockValue=rows.stream().map(row->decimal(row.get("stock_actuel")).multiply(decimal(row.get("prix_achat")))).reduce(BigDecimal.ZERO,BigDecimal::add);var summaries=List.of(new PdfTableRenderer.Summary("References",String.valueOf(rows.size())),new PdfTableRenderer.Summary("Produits sous seuil",String.valueOf(alerts)),new PdfTableRenderer.Summary("Valeur du stock",money(stockValue)));var pdfColumns=List.of(pdfColumn("reference","Reference",105,false,this::display),pdfColumn("designation","Designation",210,false,this::display),pdfColumn("categorie","Categorie",95,false,this::display),pdfColumn("stock_actuel","Stock",75,true,this::quantity),pdfColumn("stock_minimum","Minimum",75,true,this::quantity),pdfColumn("prix_achat","Prix achat",105,true,this::money),pdfColumn("prix_vente","Prix vente",105,true,this::money));return new PdfTableRenderer().render(new PdfTableRenderer.Report(title,"Etat valorise du catalogue et suivi des seuils",LocalDateTime.now(),summaries,rows,pdfColumns,this::belowThreshold));}
    private byte[] tablePdf(String title,List<Map<String,Object>> rows,List<Column> columns)throws Exception{float total=columns.stream().mapToInt(Column::width).sum();var pdfColumns=columns.stream().map(column->{float width=770f*column.width()/total;boolean numeric=Set.of("total","montant","quantite","prix_unitaire","remise","tva","total_ligne","lignes","order_id").contains(column.key());return pdfColumn(column.key(),column.label(),width,numeric,numeric?this::number:this::display);}).toList();return new PdfTableRenderer().render(new PdfTableRenderer.Report(title,"Document genere par AMP Stock",LocalDateTime.now(),List.of(),rows,pdfColumns,row->false));}
    private PdfTableRenderer.Column pdfColumn(String key,String label,float width,boolean right,java.util.function.Function<Object,String> formatter){return new PdfTableRenderer.Column(key,label,width,right?PdfTableRenderer.Alignment.RIGHT:PdfTableRenderer.Alignment.LEFT,formatter);}

    private List<Map<String,Object>> rows(String type,ReportFilter filter){filter.validate();var query=query(type,filter);return query.args().isEmpty()?jdbc.queryForList(query.sql()):jdbc.queryForList(query.sql(),query.args().toArray());}
    private Query query(String type,ReportFilter f){var conditions=new ArrayList<String>();var args=new ArrayList<Object>();String select;String from;String group="";String order;
        switch(type){
            case "stock"->{select="SELECT p.reference,p.designation,c.nom AS categorie,p.stock_actuel,p.stock_minimum,p.prix_achat,p.prix_vente";from=" FROM products p LEFT JOIN categories c ON c.id=p.category_id";if(f.categoryId()!=null){conditions.add("p.category_id=?");args.add(f.categoryId());}if(f.lowStock())conditions.add("p.stock_actuel<=p.stock_minimum");order=" ORDER BY p.designation";}
            case "sales"->{select="SELECT so.numero,so.client,so.statut,so.total,so.order_date,COUNT(sol.id) AS lignes";from=" FROM sales_orders so LEFT JOIN sales_order_lines sol ON sol.order_id=so.id";dateConditions(conditions,args,"so.order_date",f);textCondition(conditions,args,"so.client",f.partner());textCondition(conditions,args,"so.statut",f.status());group=" GROUP BY so.id";order=" ORDER BY so.order_date DESC,so.id DESC";}
            case "purchases"->{select="SELECT po.numero,po.fournisseur,po.statut,po.total,po.order_date,COUNT(pol.id) AS lignes";from=" FROM purchase_orders po LEFT JOIN purchase_order_lines pol ON pol.order_id=po.id";dateConditions(conditions,args,"po.order_date",f);textCondition(conditions,args,"po.fournisseur",f.partner());textCondition(conditions,args,"po.statut",f.status());group=" GROUP BY po.id";order=" ORDER BY po.order_date DESC,po.id DESC";}
            case "payments"->{select="SELECT reference,type,partner_name,order_type,order_id,montant,statut,payment_date";from=" FROM payments";dateConditions(conditions,args,"payment_date",f);textCondition(conditions,args,"partner_name",f.partner());textCondition(conditions,args,"statut",f.status());textCondition(conditions,args,"type",f.paymentType());order=" ORDER BY payment_date DESC,id DESC";}
            case "audit"->{select="SELECT created_at,actor,action,entity_name,entity_id";from=" FROM audit_events";dateTimeConditions(conditions,args,"created_at",f);if(notBlank(f.search())){conditions.add("(lower(COALESCE(actor,'')) LIKE ? OR lower(COALESCE(action,'')) LIKE ? OR lower(COALESCE(entity_name,'')) LIKE ?)");var q="%"+f.search().toLowerCase(Locale.ROOT).trim()+"%";args.add(q);args.add(q);args.add(q);}textCondition(conditions,args,"action",f.action());order=" ORDER BY created_at DESC,id DESC";}
            default->throw new IllegalArgumentException("Rapport inconnu: "+type);
        }
        return new Query(select+from+(conditions.isEmpty()?"":" WHERE "+String.join(" AND ",conditions))+group+order,args);
    }
    private void dateConditions(List<String> conditions,List<Object> args,String column,ReportFilter f){if(notBlank(f.dateFrom())){conditions.add(column+">=?");args.add(LocalDate.parse(f.dateFrom()));}if(notBlank(f.dateTo())){conditions.add(column+"<=?");args.add(LocalDate.parse(f.dateTo()));}}
    private void dateTimeConditions(List<String> conditions,List<Object> args,String column,ReportFilter f){if(notBlank(f.dateFrom())){conditions.add(column+">=?");args.add(LocalDate.parse(f.dateFrom()).atStartOfDay());}if(notBlank(f.dateTo())){conditions.add(column+"<?");args.add(LocalDate.parse(f.dateTo()).plusDays(1).atStartOfDay());}}
    private void textCondition(List<String> conditions,List<Object> args,String column,String value){if(notBlank(value)){var values=Arrays.stream(value.split(",")).map(String::trim).filter(v->!v.isBlank()).toList();if(values.size()==1){conditions.add("upper("+column+")=upper(?)");args.add(values.getFirst());}else if(!values.isEmpty()){conditions.add("upper("+column+") IN ("+String.join(",",java.util.Collections.nCopies(values.size(),"upper(?)"))+")");args.addAll(values);}}}

    private List<Column> columns(String type){return switch(type){
        case "stock"->List.of(new Column("reference","Reference",16),new Column("designation","Designation",30),new Column("categorie","Categorie",16),new Column("stock_actuel","Stock",10),new Column("stock_minimum","Minimum",10),new Column("prix_achat","Achat",12),new Column("prix_vente","Vente",12));
        case "sales"->List.of(new Column("numero","Numero",18),new Column("client","Client",28),new Column("statut","Statut",18),new Column("total","Total",14),new Column("order_date","Date",14),new Column("lignes","Lignes",8));
        case "purchases"->List.of(new Column("numero","Numero",18),new Column("fournisseur","Fournisseur",28),new Column("statut","Statut",18),new Column("total","Total",14),new Column("order_date","Date",14),new Column("lignes","Lignes",8));
        case "payments"->List.of(new Column("reference","Reference",16),new Column("type","Type",16),new Column("partner_name","Partenaire",22),new Column("payment_date","Date",12),new Column("montant","Montant",14),new Column("statut","Statut",16));
        case "audit"->List.of(new Column("created_at","Date",20),new Column("actor","Utilisateur",24),new Column("action","Action",18),new Column("entity_name","Entité",18),new Column("entity_id","Identifiant",16));
        default->throw new IllegalArgumentException("Rapport inconnu: "+type);};}

    private String reportTitle(String type,ReportFilter filter){var custom=cleanTitle(filter.title());return custom.isBlank()?switch(type){case "stock"->"Rapport de stock";case "sales"->"Rapport des ventes";case "purchases"->"Rapport des achats";case "payments"->"Rapport des paiements";case "audit"->"Journal d'audit";default->throw new IllegalArgumentException("Rapport inconnu: "+type);}:custom;}
    private String filename(String type,ReportFilter filter,String extension){var base=cleanTitle(filter.title());if(base.isBlank())base="rapport-"+type;var ascii=Normalizer.normalize(base,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("(^-|-$)","");if(ascii.isBlank())ascii="rapport-"+type;return ascii.substring(0,Math.min(80,ascii.length()))+"."+extension;}
    private String cleanTitle(String title){if(title==null)return "";var value=title.replaceAll("[\\p{Cntrl}]"," ").replaceAll("\\s+"," ").trim();return value.substring(0,Math.min(120,value.length()));}
    private boolean belowThreshold(Map<String,Object> row){return decimal(row.get("stock_actuel")).compareTo(decimal(row.get("stock_minimum")))<=0;}
    private BigDecimal decimal(Object value){if(value==null)return BigDecimal.ZERO;if(value instanceof BigDecimal b)return b;if(value instanceof Number n)return BigDecimal.valueOf(n.doubleValue());try{return new BigDecimal(String.valueOf(value));}catch(NumberFormatException ignored){return BigDecimal.ZERO;}}
    private String quantity(Object value){return new DecimalFormat("#,##0.00").format(decimal(value));}private String number(Object value){return value instanceof Number?new DecimalFormat("#,##0.##").format(value):display(value);}private String money(Object value){return new DecimalFormat("#,##0.00 'MAD'").format(decimal(value));}private String csvCell(Object value){return "\""+display(value).replace("\"","\"\"")+"\"";}private String display(Object value){return value==null?"-":value instanceof Boolean b?(b?"Oui":"Non"):String.valueOf(value);}private ResponseEntity<byte[]> download(byte[] bytes,String filename,String contentType){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"").contentType(MediaType.parseMediaType(contentType)).contentLength(bytes.length).body(bytes);}private static boolean notBlank(String value){return value!=null&&!value.isBlank();}

    private record Query(String sql,List<Object> args){}
    private record Column(String key,String label,int width){}
    private record DocumentData(String title,List<Map<String,Object>> rows,List<Column> columns){}
    private record ReportFilter(String dateFrom,String dateTo,String partner,Long categoryId,String status,String paymentType,boolean lowStock,String title,String search,String action){
        static ReportFilter empty(){return new ReportFilter(null,null,null,null,null,null,false,null,null,null);}
        void validate(){LocalDate from=notBlank(dateFrom)?parse(dateFrom,"dateFrom"):null;LocalDate to=notBlank(dateTo)?parse(dateTo,"dateTo"):null;if(from!=null&&to!=null&&from.isAfter(to))throw new IllegalArgumentException("La date de debut doit preceder la date de fin");if(title!=null&&title.length()>120)throw new IllegalArgumentException("Le titre est limite a 120 caracteres");}
        private static LocalDate parse(String value,String field){try{return LocalDate.parse(value);}catch(Exception e){throw new IllegalArgumentException(field+" doit etre au format AAAA-MM-JJ");}}
    }
}
