package ma.pfe.erp.admin;

import ma.pfe.erp.catalog.PersistentErpService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminUsersControllerTest {
    @Test void validUserIsNormalizedEncodedAndAudited() {
        var jdbc=mock(JdbcTemplate.class);var data=mock(PersistentErpService.class);var encoder=mock(PasswordEncoder.class);
        when(jdbc.queryForObject(contains("SELECT EXISTS"),eq(Boolean.class),eq("user@example.com"))).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("HASH");
        when(jdbc.queryForMap(contains("INSERT INTO app_users"),eq("Nouveau User"),eq("user@example.com"),eq("HASH"),eq("COMMERCIAL"),eq(true)))
                .thenReturn(Map.of("id",42L,"nom","Nouveau User","email","user@example.com","role","COMMERCIAL","actif",true,"mustChangePassword",true));
        var result=new AdminUsersController(jdbc,data,encoder).create(new AdminUsersController.CreateUserRequest(" Nouveau User "," User@Example.com ","password123","commercial",true));
        assertEquals("user@example.com",result.get("email"));assertEquals(true,result.get("mustChangePassword"));verify(data).audit("CREATE","app_users",42L);
    }

    @Test void duplicateEmailHasAUsefulError() {
        var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForObject(contains("SELECT EXISTS"),eq(Boolean.class),eq("user@example.com"))).thenReturn(true);
        var controller=new AdminUsersController(jdbc,mock(PersistentErpService.class),mock(PasswordEncoder.class));
        var error=assertThrows(IllegalArgumentException.class,()->controller.create(new AdminUsersController.CreateUserRequest("User","USER@example.com","password123","COMMERCIAL",true)));
        assertTrue(error.getMessage().contains("existe deja"));verify(jdbc,never()).queryForMap(contains("INSERT INTO app_users"),any(),any(),any(),any(),any());
    }
}
