package ma.pfe.erp.dashboard;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final PersistentErpService data;

    public DashboardController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping
    public Map<String, Object> dashboard() {
        return data.dashboard();
    }
}
