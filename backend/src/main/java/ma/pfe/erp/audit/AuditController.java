package ma.pfe.erp.audit;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {
    private final PersistentErpService data;

    public AuditController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping("/events")
    public List<Map<String, Object>> events() {
        return data.auditEvents();
    }
}
