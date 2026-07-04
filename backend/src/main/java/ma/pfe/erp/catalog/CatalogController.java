package ma.pfe.erp.catalog;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {
    private final PersistentErpService data;

    public CatalogController(PersistentErpService data) {
        this.data = data;
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories() {
        return data.categories();
    }

    @PostMapping("/categories")
    public Map<String, Object> addCategory(@RequestBody Map<String, Object> category) {
        return data.addCategory(category);
    }

    @PutMapping("/categories/{id}")
    public Map<String, Object> updateCategory(@PathVariable long id, @RequestBody Map<String, Object> category) {
        return data.updateCategory(id, category);
    }

    @DeleteMapping("/categories/{id}")
    public void deleteCategory(@PathVariable long id) {
        data.deleteCategory(id);
    }

    @GetMapping("/products")
    public List<Map<String, Object>> products(@RequestParam(required = false) String search,
                                              @RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) Boolean lowStock) {
        return data.products(search, categoryId, lowStock);
    }

    @PostMapping("/products")
    public Map<String, Object> addProduct(@RequestBody PersistentErpService.ProductRequest product) {
        return data.addProduct(product);
    }

    @PutMapping("/products/{id}")
    public Map<String, Object> updateProduct(@PathVariable long id, @RequestBody PersistentErpService.ProductRequest product) {
        return data.updateProduct(id, product);
    }

    @DeleteMapping("/products/{id}")
    public void deleteProduct(@PathVariable long id) {
        data.deleteProduct(id);
    }

    @GetMapping("/referentials")
    public Map<String, Object> referentials() {
        return data.referentials();
    }
}
