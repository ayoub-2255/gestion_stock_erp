package ma.pfe.erp;

import ma.pfe.erp.demo.ErpDataService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErpDataServiceTest {
    @Test
    void dashboardContainsLowStockAndRevenue() {
        var dashboard = new ErpDataService().dashboard();
        assertThat(dashboard.get("chiffreAffaires")).isEqualTo(18750.0);
        assertThat(dashboard.get("produitsRupture").toString()).contains("Mitigeur");
    }
}
