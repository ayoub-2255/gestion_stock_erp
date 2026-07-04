package ma.pfe.erp.auth;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ma.pfe.erp.security.AuthTokenService;

import java.sql.ResultSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AuthTokenService tokenService = new AuthTokenService("test-secret", 86_400);
    private final AuthController controller = newController();

    @Test
    void loginAcceptsStoredPasswordHash() {
        when(jdbc.queryForObject(contains("admin@erp.local"), eq(Integer.class))).thenReturn(1);
        when(jdbc.query(contains("SELECT id, nom, email, password_hash"), any(RowMapper.class), eq("admin@erp.local")))
                .thenAnswer(invocation -> List.of(mapUser(invocation.getArgument(1), "Administrateur ERP",
                        "admin@erp.local", encoder.encode("admin123"), "ADMINISTRATEUR", true)));

        var response = controller.login(new AuthController.LoginRequest(" admin@erp.local ", " admin123 "));

        assertThat(response.email()).isEqualTo("admin@erp.local");
        assertThat(response.nom()).isEqualTo("Administrateur ERP");
        assertThat(response.roles()).containsExactly("ADMINISTRATEUR");
        assertThat(response.token()).isNotBlank();
        assertThat(tokenService.validate(response.token()).email()).isEqualTo("admin@erp.local");
        verify(jdbc).update("UPDATE app_users SET last_login_at = now() WHERE id = ?", 42L);
    }

    @Test
    void registerCreatesAccountAndReturnsSession() {
        when(jdbc.queryForObject(contains("admin@erp.local"), eq(Integer.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("SELECT COUNT(*) FROM app_users WHERE lower(email) = lower(?)"),
                eq(Integer.class), eq("new@erp.local"))).thenReturn(0);
        when(jdbc.query(contains("INSERT INTO app_users"), any(RowMapper.class), eq("Nouveau User"),
                eq("new@erp.local"), any(String.class)))
                .thenAnswer(invocation -> List.of(mapUser(invocation.getArgument(1), "Nouveau User",
                        "new@erp.local", invocation.getArgument(4), "ADMINISTRATEUR", true)));

        var response = controller.register(new AuthController.RegisterRequest(" Nouveau User ", " NEW@ERP.LOCAL ", " secret1 "));

        assertThat(response.email()).isEqualTo("new@erp.local");
        assertThat(response.nom()).isEqualTo("Nouveau User");
        assertThat(response.roles()).containsExactly("ADMINISTRATEUR");
    }

    private AuthController newController() {
        return new AuthController(jdbc, encoder, tokenService);
    }

    private Object mapUser(RowMapper<?> mapper, String nom, String email, String passwordHash, String role, boolean actif)
            throws Exception {
        var rs = mock(ResultSet.class);
        when(rs.getLong("id")).thenReturn(42L);
        when(rs.getString("nom")).thenReturn(nom);
        when(rs.getString("email")).thenReturn(email);
        when(rs.getString("password_hash")).thenReturn(passwordHash);
        when(rs.getString("role")).thenReturn(role);
        when(rs.getBoolean("actif")).thenReturn(actif);
        return mapper.mapRow(rs, 0);
    }
}
