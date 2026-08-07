package ma.pfe.erp.business;

import jakarta.validation.Valid;
import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class BusinessController {
    private final PersistentErpService data;

    public BusinessController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping("/sales")
    public List<Map<String, Object>> sales() {
        return data.sales();
    }

    @PostMapping("/sales")
    public Map<String, Object> addSale(@RequestBody PersistentErpService.OrderRequest sale) {
        return data.addSale(sale);
    }

    @PutMapping("/sales/{id}")
    public Map<String, Object> updateSale(@PathVariable long id, @RequestBody PersistentErpService.OrderRequest sale) {
        return data.updateSale(id, sale);
    }

    @PatchMapping("/sales/{id}/status")
    public Map<String, Object> updateSaleStatus(@PathVariable long id, @Valid @RequestBody PersistentErpService.StatusUpdateRequest request) {
        return data.updateSaleStatus(id, request);
    }
    @PatchMapping("/sales/status") public List<Map<String,Object>> updateSalesStatus(@Valid @RequestBody PersistentErpService.BulkStatusUpdateRequest request){return data.updateSalesStatus(request);}

    @GetMapping("/purchases")
    public List<Map<String, Object>> purchases() {
        return data.purchases();
    }

    @PostMapping("/purchases")
    public Map<String, Object> addPurchase(@RequestBody PersistentErpService.OrderRequest purchase) {
        return data.addPurchase(purchase);
    }

    @PutMapping("/purchases/{id}")
    public Map<String, Object> updatePurchase(@PathVariable long id, @RequestBody PersistentErpService.OrderRequest purchase) {
        return data.updatePurchase(id, purchase);
    }

    @PatchMapping("/purchases/{id}/status")
    public Map<String, Object> updatePurchaseStatus(@PathVariable long id, @Valid @RequestBody PersistentErpService.StatusUpdateRequest request) {
        return data.updatePurchaseStatus(id, request);
    }
    @PatchMapping("/purchases/status") public List<Map<String,Object>> updatePurchasesStatus(@Valid @RequestBody PersistentErpService.BulkStatusUpdateRequest request){return data.updatePurchasesStatus(request);}

    @GetMapping("/finance/payments")
    public List<Map<String, Object>> payments() {
        return data.payments();
    }

    @PostMapping("/finance/payments")
    public Map<String, Object> addPayment(@RequestBody PersistentErpService.PaymentRequest payment) {
        return data.addPayment(payment);
    }

    @PutMapping("/finance/payments/{id}")
    public Map<String, Object> updatePayment(@PathVariable long id, @RequestBody PersistentErpService.PaymentRequest payment) {
        return data.updatePayment(id, payment);
    }

    @PatchMapping("/finance/payments/{id}/status")
    public Map<String, Object> updatePaymentStatus(@PathVariable long id, @Valid @RequestBody PersistentErpService.StatusUpdateRequest request) {
        return data.updatePaymentStatus(id, request);
    }

    @GetMapping("/import-export/shipments")
    public List<Map<String, Object>> shipments() {
        return data.shipments();
    }

    @PostMapping("/import-export/shipments")
    public Map<String, Object> addShipment(@RequestBody PersistentErpService.ShipmentRequest shipment) {
        return data.addShipment(shipment);
    }

    @PutMapping("/import-export/shipments/{id}")
    public Map<String, Object> updateShipment(@PathVariable long id, @RequestBody PersistentErpService.ShipmentRequest shipment) {
        return data.updateShipment(id, shipment);
    }

    @PatchMapping("/import-export/shipments/{id}/status")
    public Map<String, Object> updateShipmentStatus(@PathVariable long id, @Valid @RequestBody PersistentErpService.StatusUpdateRequest request) {
        return data.updateShipmentStatus(id, request);
    }
}
