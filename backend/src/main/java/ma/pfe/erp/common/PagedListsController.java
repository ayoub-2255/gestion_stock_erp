package ma.pfe.erp.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/** Server-side paging and whitelisted sorting for every operational list. */
@RestController @RequestMapping("/api/v1/pages")
public class PagedListsController {
  private final JdbcTemplate jdbc;
  public PagedListsController(JdbcTemplate jdbc){this.jdbc=jdbc;}
  /** Compatibility overload retained for focused tests and older callers. */
  public PageResponse<Map<String,Object>> page(String resource,int page,int size,String search,String sort,Long categoryId,boolean lowStock){return page(resource,page,size,search,sort,categoryId,null,null,null,null,null,null,null,null,null,null,null,null,null,null,lowStock);}
  @GetMapping("/{resource}") public PageResponse<Map<String,Object>> page(@PathVariable String resource,
    @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="") String search,
    @RequestParam(defaultValue="") String sort,@RequestParam(required=false) Long categoryId,@RequestParam(required=false) Long warehouseId,
    @RequestParam(required=false) String status,@RequestParam(required=false) String partner,@RequestParam(required=false) String mode,
    @RequestParam(required=false) String port,@RequestParam(required=false) String type,@RequestParam(required=false) String user,
    @RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) java.math.BigDecimal minAmount,
    @RequestParam(required=false) java.math.BigDecimal maxAmount,@RequestParam(required=false) String supplier,
    @RequestParam(required=false) java.math.BigDecimal minMargin,@RequestParam(required=false) java.math.BigDecimal maxMargin,@RequestParam(defaultValue="false") boolean lowStock) {
    var s=spec(resource); size=Set.of(10,20,50).contains(size)?size:20; page=Math.max(0,page);
    var conditions=new ArrayList<String>(); var args=new ArrayList<Object>();
    if(!search.isBlank()){conditions.add("lower(concat_ws(' ',"+s.searchColumns+")) LIKE ?");args.add("%"+search.toLowerCase().trim()+"%");}
    add(conditions,args,categoryId,"p.category_id=?"); add(conditions,args,warehouseId,s.warehouseColumn);
    addText(conditions,args,status,s.statusColumn); addText(conditions,args,partner,s.partnerColumn); addText(conditions,args,mode,s.modeColumn); addText(conditions,args,port,s.portColumn); addText(conditions,args,type,s.typeColumn); addText(conditions,args,user,s.userColumn);
    if(from!=null&&!from.isBlank()&&s.dateColumn!=null){conditions.add(s.dateColumn+">=?");args.add(java.sql.Date.valueOf(from));}
    if(to!=null&&!to.isBlank()&&s.dateColumn!=null){conditions.add(s.dateColumn+"<=?");args.add(java.sql.Date.valueOf(to));}
    if(minAmount!=null&&s.amountColumn!=null){conditions.add(s.amountColumn+">=?");args.add(minAmount);} if(maxAmount!=null&&s.amountColumn!=null){conditions.add(s.amountColumn+"<=?");args.add(maxAmount);}
    if(minMargin!=null&&maxMargin!=null&&minMargin.compareTo(maxMargin)>0)throw new IllegalArgumentException("La marge minimale doit être inférieure ou égale à la marge maximale");
    if("products".equals(resource)){if(lowStock)conditions.add("p.stock_actuel<=p.stock_minimum");addText(conditions,args,supplier,"p.fournisseur_principal");if(minMargin!=null){conditions.add("(p.prix_vente-p.prix_achat)>=?");args.add(minMargin);}if(maxMargin!=null){conditions.add("(p.prix_vente-p.prix_achat)<=?");args.add(maxMargin);}}
    if("alerts".equals(resource))conditions.add("p.stock_actuel<=p.stock_minimum");
    var where=conditions.isEmpty()?"":" WHERE "+String.join(" AND ",conditions); var total=jdbc.queryForObject("SELECT COUNT(*) FROM "+s.from+where,Long.class,args.toArray());
    var listArgs=new ArrayList<>(args);listArgs.add(size);listArgs.add(page*size);var order=s.sorts.getOrDefault(sort,s.defaultSort);
    return PageResponse.of(jdbc.queryForList("SELECT "+s.select+" FROM "+s.from+where+s.group+" ORDER BY "+order+" LIMIT ? OFFSET ?",listArgs.toArray()),page,size,total==null?0:total);
  }
  private void add(List<String> c,List<Object>a,Object v,String sql){if(v!=null&&sql!=null){c.add(sql);a.add(v);}}
  private void addText(List<String> c,List<Object>a,String v,String column){if(v!=null&&!v.isBlank()&&column!=null){c.add("upper("+column+")=upper(?)");a.add(v.trim());}}
  private Spec spec(String r){return switch(r){
    case "categories"->new Spec("categories","id,nom,description,created_at AS \"createdAt\"","nom,description",Map.of("name","nom ASC","-name","nom DESC"),"nom ASC",null,null,null,null,null,null,null,null,null);
    case "products"->new Spec("products p LEFT JOIN categories c ON c.id=p.category_id LEFT JOIN brands b ON b.id=p.brand_id LEFT JOIN units u ON u.id=p.unit_id","p.id,p.reference,p.designation,p.description,p.category_id AS \"categoryId\",c.nom AS categorie,b.nom AS marque,u.nom AS unite,p.fournisseur_principal AS \"fournisseurPrincipal\",p.stock_actuel AS \"stockActuel\",p.stock_minimum AS \"stockMinimum\",p.stock_maximum AS \"stockMaximum\",p.prix_achat AS \"prixAchat\",p.prix_vente AS \"prixVente\"","p.reference,p.designation,c.nom,b.nom,p.fournisseur_principal",Map.of("name","p.designation ASC","-name","p.designation DESC","stock","p.stock_actuel ASC"),"p.designation ASC",null,null,null,null,null,null,null,null,null);
    case "alerts"->new Spec("products p","p.id,p.reference,p.designation,p.stock_actuel AS \"stockActuel\",p.stock_minimum AS \"stockMinimum\"","p.reference,p.designation",Map.of("critical","p.stock_actuel ASC,p.designation ASC","name","p.designation ASC"),"p.stock_actuel ASC,p.designation ASC",null,null,null,null,null,null,null,null,null);
    case "movements"->new Spec("stock_movements sm LEFT JOIN warehouses w ON w.id=sm.warehouse_id","sm.id,sm.type,sm.product_id AS \"productId\",sm.produit,sm.quantite,sm.movement_date AS date,sm.utilisateur,sm.warehouse_id AS \"warehouseId\",w.nom AS \"warehouseName\"","sm.type,sm.produit,sm.utilisateur,w.nom",Map.of("date","sm.movement_date DESC,sm.id DESC","-date","sm.movement_date ASC,sm.id ASC"),"sm.movement_date DESC,sm.id DESC","sm.warehouse_id","sm.type",null,null,null,"sm.utilisateur","sm.movement_date",null,null);
    case "warehouses"->new Spec("warehouses w LEFT JOIN warehouse_stocks ws ON ws.warehouse_id=w.id","w.id,w.nom,w.adresse,w.capacite,COALESCE(SUM(ws.quantity),0) AS \"usedCapacity\",w.capacite-COALESCE(SUM(ws.quantity),0) AS \"remainingCapacity\",COUNT(ws.product_id) AS \"productCount\"","w.nom,w.adresse",Map.of("name","w.nom ASC","capacity","w.capacite-COALESCE(SUM(ws.quantity),0) DESC","-capacity","w.capacite-COALESCE(SUM(ws.quantity),0) ASC"),"w.nom ASC",null,null,null,null,null,null,null,null,null).grouped(" GROUP BY w.id");
    case "sales"->order("sales_orders","client"); case "purchases"->order("purchase_orders","fournisseur");
    case "payments"->new Spec("payments","id,reference,type,montant,statut,partner_type AS \"partnerType\",partner_name AS \"partnerName\",order_type AS \"orderType\",order_id AS \"orderId\",payment_date AS date","reference,type,statut,partner_name",Map.of("date","payment_date DESC,id DESC","amount","montant DESC"),"payment_date DESC,id DESC",null,"statut","partner_name",null,null,"type",null,"payment_date","montant");
    case "shipments"->new Spec("shipments","id,reference,mode,port,statut,eta","reference,mode,port,statut",Map.of("date","eta DESC NULLS LAST,id DESC","-date","eta ASC NULLS LAST,id ASC"),"eta DESC NULLS LAST,id DESC",null,"statut",null,"mode","port",null,null,"eta",null);
    case "users"->new Spec("app_users","id,nom,email,role,actif,last_login_at AS \"lastLoginAt\",created_at AS \"createdAt\",must_change_password AS \"mustChangePassword\"","nom,email,role",Map.of("name","nom ASC","date","created_at DESC"),"created_at DESC,id DESC",null,null,null,null,null,null,null,"created_at",null);
    default->throw new IllegalArgumentException("Liste inconnue: "+r);};}
  private Spec order(String table,String partner){return new Spec(table,"id,numero,"+partner+",statut,total,order_date AS date,stock_applied AS \"stockApplied\",warehouse_id AS \"warehouseId\"","numero,"+partner+",statut",Map.of("date","order_date DESC,id DESC","-date","order_date ASC,id ASC","total","total DESC","-total","total ASC"),"order_date DESC,id DESC","warehouse_id","statut",partner,null,null,null,null,"order_date","total");}
  private static final class Spec {final String from,select,searchColumns,defaultSort,warehouseColumn,statusColumn,partnerColumn,modeColumn,portColumn,typeColumn,userColumn,dateColumn,amountColumn,group;final Map<String,String> sorts;Spec(String f,String se,String sc,Map<String,String> so,String d,String wh,String st,String pa,String mo,String po,String ty,String us,String da,String am){from=f;select=se;searchColumns=sc;sorts=so;defaultSort=d;warehouseColumn=wh;statusColumn=st;partnerColumn=pa;modeColumn=mo;portColumn=po;typeColumn=ty;userColumn=us;dateColumn=da;amountColumn=am;group="";}Spec grouped(String g){return new Spec(this,g);}private Spec(Spec s,String g){from=s.from;select=s.select;searchColumns=s.searchColumns;sorts=s.sorts;defaultSort=s.defaultSort;warehouseColumn=s.warehouseColumn;statusColumn=s.statusColumn;partnerColumn=s.partnerColumn;modeColumn=s.modeColumn;portColumn=s.portColumn;typeColumn=s.typeColumn;userColumn=s.userColumn;dateColumn=s.dateColumn;amountColumn=s.amountColumn;group=g;}}
}
