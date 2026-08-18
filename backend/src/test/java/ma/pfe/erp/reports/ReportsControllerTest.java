package ma.pfe.erp.reports;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ReportsControllerTest {
    private ReportsController controller() {
        return controller(80);
    }
    private ReportsController controller(int count) {
        var jdbc=mock(JdbcTemplate.class);
        var rows=new ArrayList<Map<String,Object>>();
        for(int i=0;i<count;i++) rows.add(new LinkedHashMap<>(Map.of("reference","REF-"+i,"designation",i==0?"Article avec une designation volontairement tres longue pour verifier le retour automatique a la ligne":"Article "+i,"categorie","PVC","stock_actuel",i==0?BigDecimal.ZERO:BigDecimal.TEN,"stock_minimum",BigDecimal.ONE,"prix_achat",BigDecimal.valueOf(12.5),"prix_vente",BigDecimal.valueOf(20))));
        when(jdbc.queryForList(anyString())).thenReturn(rows);
        return new ReportsController(jdbc);
    }
    @Test void pdfIsValidNonEmptyAndPaginated() throws Exception {var bytes=controller().pdf("stock").getBody();assertNotNull(bytes);assertTrue(bytes.length>3000);java.nio.file.Files.createDirectories(java.nio.file.Path.of("target"));java.nio.file.Files.write(java.nio.file.Path.of("target/test-output-stock.pdf"),bytes);try(var pdf=Loader.loadPDF(bytes)){assertTrue(pdf.getNumberOfPages()>1);var text=new PDFTextStripper().getText(pdf);assertTrue(text.contains("Rapport de stock"));assertTrue(text.toLowerCase().contains("valeur du stock"));assertTrue(text.contains("Page 1 /"));assertTrue(text.contains("Reference"));}}

    @Test void emptyStockPdfHasAHelpfulMessage() throws Exception {var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForList(anyString())).thenReturn(List.of());var bytes=new ReportsController(jdbc).pdf("stock").getBody();try(var pdf=Loader.loadPDF(bytes)){assertTrue(new PDFTextStripper().getText(pdf).contains("Aucune donnee de stock"));}}

    @Test void stockPdfScalesFromDemoToLargeCatalogues() throws Exception {for(var size:List.of(8,50,120)){var bytes=controller(size).pdf("stock").getBody();try(var pdf=Loader.loadPDF(bytes)){assertTrue(pdf.getNumberOfPages()>=1);var text=new PDFTextStripper().getText(pdf);assertTrue(text.contains(size+" ligne(s)"));assertTrue(text.contains("designation volontairement"));assertTrue(text.contains("PRODUITS SOUS SEUIL"));}}}
    @Test void xlsxIsReadableAndStyled() throws Exception {var bytes=controller().xlsx("stock").getBody();assertNotNull(bytes);try(var workbook=new XSSFWorkbook(new ByteArrayInputStream(bytes))){var sheet=workbook.getSheetAt(0);assertEquals("Reference",sheet.getRow(0).getCell(0).getStringCellValue());assertEquals(81,sheet.getPhysicalNumberOfRows());assertTrue(sheet.getPaneInformation().isFreezePane());}}
    @Test void csvStartsWithUtf8BomAndUsesSemicolons(){var bytes=controller().csv("stock").getBody();assertNotNull(bytes);assertEquals((byte)0xEF,bytes[0]);assertTrue(new String(bytes,java.nio.charset.StandardCharsets.UTF_8).contains("Reference;Designation"));}

    @Test void personalizedPdfUsesTitleAndFilename() throws Exception {
        var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForList(anyString(),any(Object[].class))).thenReturn(List.of());
        var response=new ReportsController(jdbc).pdfEndpoint("sales","2026-07-01","2026-07-31","Bati Nord",null,"FACTUREE",null,false,"Ventes Bati Nord - Juillet 2026");
        assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("ventes-bati-nord-juillet-2026.pdf"));
        try(var pdf=Loader.loadPDF(response.getBody())){assertTrue(new PDFTextStripper().getText(pdf).contains("Ventes Bati Nord - Juillet 2026"));}
        verify(jdbc).queryForList(contains("so.order_date>=?"),any(Object[].class));
    }

    @Test void invertedPeriodIsRejectedBeforeQueryingDatabase() {
        var jdbc=mock(JdbcTemplate.class);var controller=new ReportsController(jdbc);
        var error=assertThrows(IllegalArgumentException.class,()->controller.xlsxEndpoint("payments","2026-08-01","2026-07-01",null,null,null,null,false,"Paiements"));
        assertTrue(error.getMessage().contains("date de debut"));verifyNoInteractions(jdbc);
    }

    @Test void auditExportAppliesSearchActionAndWholeDayPeriod(){var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForList(anyString(),any(Object[].class))).thenReturn(List.of());var response=new ReportsController(jdbc).auditCsv("admin","UPDATE","2026-08-01","2026-08-12","Audit filtré");assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("audit-filtre.csv"));verify(jdbc).queryForList(argThat((String sql)->sql.contains("created_at>=?")&&sql.contains("created_at<?")&&sql.contains("action")),any(Object[].class));}
}
