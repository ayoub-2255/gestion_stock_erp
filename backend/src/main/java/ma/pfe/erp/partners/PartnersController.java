package ma.pfe.erp.partners;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/partners")
public class PartnersController {
    private final PersistentErpService data;

    public PartnersController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping("/clients")
    public List<Map<String, Object>> clients() {
        return data.clients();
    }

    @PostMapping("/clients")
    public Map<String, Object> addClient(@RequestBody PersistentErpService.ClientRequest client) {
        return data.addClient(client);
    }

    @GetMapping("/clients/{id}")
    public Map<String, Object> clientDetails(@PathVariable long id) {
        return data.clientDetails(id);
    }

    @PutMapping("/clients/{id}")
    public Map<String, Object> updateClient(@PathVariable long id, @RequestBody PersistentErpService.ClientRequest client) {
        return data.updateClient(id, client);
    }

    @GetMapping("/suppliers")
    public List<Map<String, Object>> suppliers() {
        return data.suppliers();
    }

    @GetMapping("/suppliers/{id}")
    public Map<String, Object> supplierDetails(@PathVariable long id) {
        return data.supplierDetails(id);
    }

    @PostMapping("/suppliers")
    public Map<String, Object> addSupplier(@RequestBody PersistentErpService.SupplierRequest supplier) {
        return data.addSupplier(supplier);
    }

    @PutMapping("/suppliers/{id}")
    public Map<String, Object> updateSupplier(@PathVariable long id, @RequestBody PersistentErpService.SupplierRequest supplier) {
        return data.updateSupplier(id, supplier);
    }
}
