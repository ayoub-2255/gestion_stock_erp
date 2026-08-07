package ma.pfe.erp.inventory;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final PersistentErpService data;

    public InventoryController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping("/warehouses")
    public List<Map<String, Object>> warehouses() {
        return data.warehouses();
    }

    @PostMapping("/warehouses")
    public Map<String, Object> addWarehouse(@RequestBody PersistentErpService.WarehouseRequest warehouse) {
        return data.addWarehouse(warehouse);
    }

    @PutMapping("/warehouses/{id}")
    public Map<String, Object> updateWarehouse(@PathVariable long id, @RequestBody PersistentErpService.WarehouseRequest warehouse) {
        return data.updateWarehouse(id, warehouse);
    }

    @GetMapping("/warehouses/{id}")
    public Map<String,Object> warehouseDetails(@PathVariable long id) { return data.warehouseDetails(id); }

    @GetMapping("/movements")
    public List<Map<String, Object>> movements() {
        return data.stockMovements();
    }

    @PostMapping("/movements")
    public Map<String, Object> addMovement(@RequestBody PersistentErpService.StockMovementRequest movement) {
        return data.addStockMovement(movement);
    }

    @GetMapping("/alerts")
    public List<Map<String, Object>> alerts() {
        return data.alerts();
    }
}
