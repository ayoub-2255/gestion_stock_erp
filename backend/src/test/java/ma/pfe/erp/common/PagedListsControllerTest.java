package ma.pfe.erp.common;
import org.junit.jupiter.api.Test;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.ArgumentMatchers.*;import static org.mockito.Mockito.*;
class PagedListsControllerTest{
 @Test void productsAcceptCategoryLowStockSearchAndPagination(){var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForObject(anyString(),eq(Long.class),any(Object[].class))).thenReturn(1L);when(jdbc.queryForList(anyString(),any(Object[].class))).thenReturn(List.of(Map.of("id",1L,"reference","REF")));var page=new PagedListsController(jdbc).page("products",2,50,"tube","stock",3L,true);assertEquals(2,page.page());assertEquals(50,page.size());assertEquals(1,page.totalElements());verify(jdbc).queryForObject(contains("p.category_id=?"),eq(Long.class),any(Object[].class));verify(jdbc).queryForList(contains("p.stock_actuel<=p.stock_minimum"),any(Object[].class));}
}
