package ma.pfe.erp.reports;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {
    @GetMapping("/{type}.csv")
    public ResponseEntity<String> csv(@PathVariable String type) {
        var body = "rapport,statut\n" + type + ",genere\n";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rapport-" + type + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(body);
    }
}
