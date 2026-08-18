package ma.pfe.erp.admin;

import ma.pfe.erp.catalog.PersistentErpService;
import ma.pfe.erp.security.RoleService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminRolesControllerTest{
 @Test void protectedRolesCannotBeEdited(){var jdbc=mock(JdbcTemplate.class);var roles=mock(RoleService.class);var data=mock(PersistentErpService.class);when(jdbc.queryForList(anyString(),eq("ADMINISTRATEUR"))).thenReturn(List.of(new HashMap<>(Map.of("code","ADMINISTRATEUR","nom","Administrateur","protectedRole",true))));var controller=new AdminRolesController(jdbc,roles,data);assertThrows(IllegalArgumentException.class,()->controller.update("ADMINISTRATEUR",new AdminRolesController.RoleRequest("Admin",List.of("USERS_VIEW"))));verify(jdbc,never()).update(startsWith("UPDATE app_roles"),any(Object[].class));}
 @Test void assignedCustomRolesCannotBeDeleted(){var jdbc=mock(JdbcTemplate.class);var roles=mock(RoleService.class);var data=mock(PersistentErpService.class);when(jdbc.queryForList(anyString(),eq("ROLE_MAGASIN"))).thenReturn(List.of(new HashMap<>(Map.of("code","ROLE_MAGASIN","nom","Magasin","protectedRole",false))));when(jdbc.queryForObject(contains("app_users"),eq(Integer.class),eq("ROLE_MAGASIN"))).thenReturn(2);var controller=new AdminRolesController(jdbc,roles,data);assertThrows(IllegalArgumentException.class,()->controller.delete("ROLE_MAGASIN"));verify(jdbc,never()).update(startsWith("DELETE FROM app_roles"),any(Object[].class));}
}
