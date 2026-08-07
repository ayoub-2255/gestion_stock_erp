package ma.pfe.erp.business;

import ma.pfe.erp.catalog.PersistentErpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(StatusWorkflowTest.Config.class)
class StatusWorkflowTest {
    private final JdbcTemplate jdbc;
    private final PersistentErpService service;

    @Autowired
    StatusWorkflowTest(JdbcTemplate jdbc, PersistentErpService service) {
        this.jdbc = jdbc;
        this.service = service;
    }

    @BeforeEach
    void resetDatabase() {
        jdbc.execute("DELETE FROM audit_events");
        jdbc.execute("DELETE FROM stock_movements");
        jdbc.execute("DELETE FROM sales_order_lines");
        jdbc.execute("DELETE FROM purchase_order_lines");
        jdbc.execute("DELETE FROM sales_orders");
        jdbc.execute("DELETE FROM purchase_orders");
        jdbc.execute("DELETE FROM payments");
        jdbc.execute("DELETE FROM shipments");
        jdbc.execute("DELETE FROM products");
        jdbc.execute("DELETE FROM warehouse_stocks");
    }

    @Test
    void saleCanBeDeliveredDirectlyAndStockIsAppliedOnlyOnce() {
        sale(10, "EN_PREPARATION", false, new BigDecimal("10"), new BigDecimal("2"));

        var delivered = service.updateSaleStatus(10, status("LIVREE"));
        service.updateSaleStatus(10, status("LIVREE"));

        assertEquals("LIVREE", delivered.get("statut"));
        assertEquals(0, stock().compareTo(new BigDecimal("8")));
        assertEquals(1, count("stock_movements"));
        assertEquals("SORTIE", jdbc.queryForObject("SELECT type FROM stock_movements", String.class));
        service.updateSaleStatus(10, status("EN_PREPARATION"));
        assertEquals(0, stock().compareTo(new BigDecimal("10")));
    }

    @Test
    void concurrentSaleProgressionsDoNotDuplicateTheStockMovement() throws Exception {
        sale(10, "EN_PREPARATION", false, new BigDecimal("10"), new BigDecimal("2"));
        var executor = Executors.newFixedThreadPool(2);
        try {
            var calls = executor.invokeAll(List.of(
                    () -> service.updateSaleStatus(10, status("LIVREE")),
                    () -> service.updateSaleStatus(10, status("LIVREE"))));
            for (var call : calls) assertNotNull(call.get());
        } finally {
            executor.shutdownNow();
        }
        assertEquals(0, stock().compareTo(new BigDecimal("8")));
        assertEquals(1, count("stock_movements"));
    }

    @Test
    void insufficientStockRollsBackTheSaleStatusAndMovement() {
        sale(10, "EN_PREPARATION", false, BigDecimal.ONE, new BigDecimal("2"));

        assertThrows(IllegalArgumentException.class, () -> service.updateSaleStatus(10, status("LIVREE")));

        assertEquals("EN_PREPARATION", jdbc.queryForObject("SELECT statut FROM sales_orders WHERE id=10", String.class));
        assertEquals(0, stock().compareTo(BigDecimal.ONE));
        assertEquals(0, count("stock_movements"));
    }

    @Test
    void purchaseReceptionAddsStockAndPaymentDoesNotAddItAgain() {
        product(new BigDecimal("10"));
        jdbc.update("INSERT INTO purchase_orders(id,numero,fournisseur,statut,total,order_date,stock_applied) VALUES(20,'ACH-20','Fournisseur','COMMANDEE',30,CURRENT_DATE,FALSE)");
        jdbc.update("INSERT INTO purchase_order_lines(order_id,product_id,designation,quantite,prix_unitaire,remise,tva,total_ligne) VALUES(20,1,'Produit',3,10,0,0,30)");

        service.updatePurchaseStatus(20, status("RECEPTIONNEE"));
        service.updatePurchaseStatus(20, status("PAYEE"));

        assertEquals(0, stock().compareTo(new BigDecimal("13")));
        assertEquals(1, count("stock_movements"));
        assertEquals("ENTREE", jdbc.queryForObject("SELECT type FROM stock_movements", String.class));
        service.updatePurchaseStatus(20, status("COMMANDEE"));
        assertEquals(0, stock().compareTo(new BigDecimal("10")));
    }

    @Test
    void paymentAndShipmentFollowTheirConfiguredTransitions() {
        jdbc.update("INSERT INTO payments(id,reference,type,montant,statut,payment_date) VALUES(30,'PAY-30','ENCAISSEMENT',100,'EN_ATTENTE',CURRENT_DATE)");
        jdbc.update("INSERT INTO shipments(id,reference,mode,statut) VALUES(40,'IMP-40','MARITIME','EN_PREPARATION')");

        assertEquals("VALIDE", service.updatePaymentStatus(30, status("VALIDE")).get("statut"));
        assertEquals("REJETE", service.updatePaymentStatus(30, status("REJETE")).get("statut"));
        assertEquals("DOCUMENTS_OK", service.updateShipmentStatus(40, status("DOCUMENTS_OK")).get("statut"));
        service.updateShipmentStatus(40, status("EN_TRANSIT"));
        service.updateShipmentStatus(40, status("DOCUMENTS_OK"));
        assertEquals("LIVRE", service.updateShipmentStatus(40, status("LIVRE")).get("statut"));
    }

    @Test
    void fullUpdateEndpointsUseTheSameTransitionRules() {
        sale(10, "EN_PREPARATION", false, new BigDecimal("10"), new BigDecimal("2"));
        var payload = new PersistentErpService.OrderRequest("VTE-10", "Client", null, "FACTUREE", new BigDecimal("20"), "2026-07-15", null);

        assertEquals("FACTUREE", service.updateSale(10, payload).get("statut"));
        var backward = new PersistentErpService.OrderRequest("VTE-10", "Client", null, "EN_PREPARATION", new BigDecimal("20"), "2026-07-15", null);
        assertEquals("EN_PREPARATION", service.updateSale(10, backward).get("statut"));
    }

    private PersistentErpService.StatusUpdateRequest status(String value) {
        return new PersistentErpService.StatusUpdateRequest(value);
    }

    private void sale(long id, String status, boolean applied, BigDecimal stock, BigDecimal quantity) {
        product(stock);
        jdbc.update("INSERT INTO sales_orders(id,numero,client,statut,total,order_date,stock_applied) VALUES(?,'VTE-10','Client',?,20,CURRENT_DATE,?)", id, status, applied);
        jdbc.update("INSERT INTO sales_order_lines(order_id,product_id,designation,quantite,prix_unitaire,remise,tva,total_ligne) VALUES(?,1,'Produit',?,10,0,0,20)", id, quantity);
    }

    private void product(BigDecimal stock) {
        jdbc.update("INSERT INTO products(id,reference,designation,stock_actuel) VALUES(1,'P-1','Produit',?)", stock);
        jdbc.update("INSERT INTO warehouse_stocks(warehouse_id,product_id,quantity) VALUES(1,1,?)", stock);
    }

    private BigDecimal stock() {
        return jdbc.queryForObject("SELECT stock_actuel FROM products WHERE id=1", BigDecimal.class);
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:status-workflow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000", "sa", "");
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource dataSource) {
            var jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("CREATE TABLE products(id BIGINT PRIMARY KEY,reference VARCHAR(80),designation VARCHAR(255),stock_actuel NUMERIC(14,2))");
            jdbc.execute("CREATE TABLE warehouses(id BIGINT PRIMARY KEY,nom VARCHAR(160),capacite NUMERIC(14,2))");
            jdbc.execute("INSERT INTO warehouses VALUES(1,'Depot principal',5000)");
            jdbc.execute("CREATE TABLE warehouse_stocks(warehouse_id BIGINT,product_id BIGINT,quantity NUMERIC(14,2),PRIMARY KEY(warehouse_id,product_id))");
            jdbc.execute("CREATE TABLE sales_orders(id BIGINT PRIMARY KEY,numero VARCHAR(80),client VARCHAR(255),statut VARCHAR(40),total NUMERIC(14,2),order_date DATE,stock_applied BOOLEAN,warehouse_id BIGINT)");
            jdbc.execute("CREATE TABLE purchase_orders(id BIGINT PRIMARY KEY,numero VARCHAR(80),fournisseur VARCHAR(255),statut VARCHAR(40),total NUMERIC(14,2),order_date DATE,stock_applied BOOLEAN,warehouse_id BIGINT)");
            jdbc.execute("CREATE TABLE sales_order_lines(id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,order_id BIGINT,product_id BIGINT,designation VARCHAR(255),quantite NUMERIC(14,2),prix_unitaire NUMERIC(14,2),remise NUMERIC(14,2),tva NUMERIC(14,2),total_ligne NUMERIC(14,2))");
            jdbc.execute("CREATE TABLE purchase_order_lines(id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,order_id BIGINT,product_id BIGINT,designation VARCHAR(255),quantite NUMERIC(14,2),prix_unitaire NUMERIC(14,2),remise NUMERIC(14,2),tva NUMERIC(14,2),total_ligne NUMERIC(14,2))");
            jdbc.execute("CREATE TABLE stock_movements(id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,type VARCHAR(40),product_id BIGINT,produit VARCHAR(255),quantite NUMERIC(14,2),movement_date DATE,utilisateur VARCHAR(255),warehouse_id BIGINT)");
            jdbc.execute("CREATE TABLE payments(id BIGINT PRIMARY KEY,reference VARCHAR(80),type VARCHAR(40),montant NUMERIC(14,2),statut VARCHAR(40),partner_type VARCHAR(40),partner_name VARCHAR(255),order_type VARCHAR(40),order_id BIGINT,payment_date DATE)");
            jdbc.execute("CREATE TABLE shipments(id BIGINT PRIMARY KEY,reference VARCHAR(80),mode VARCHAR(40),port VARCHAR(255),statut VARCHAR(40),eta DATE)");
            jdbc.execute("CREATE TABLE audit_events(id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,actor VARCHAR(255),action VARCHAR(80),entity_name VARCHAR(120),entity_id VARCHAR(80),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            return jdbc;
        }
        @Bean PersistentErpService persistentErpService(JdbcTemplate jdbc) { return new PersistentErpService(jdbc); }
        @Bean PlatformTransactionManager transactionManager(DataSource dataSource) { return new DataSourceTransactionManager(dataSource); }
    }
}
