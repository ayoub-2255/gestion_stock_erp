package ma.pfe.erp.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1")
public class AdminUsersController {
    private static final Set<String> ROLES = Set.of("ADMINISTRATEUR", "COMMERCIAL", "RESPONSABLE_STOCK");
    private final JdbcTemplate jdbc;
    private final PersistentErpService data;

    public AdminUsersController(JdbcTemplate jdbc, PersistentErpService data) {
        this.jdbc = jdbc;
        this.data = data;
    }

    @GetMapping("/admin/users")
    public List<Map<String, Object>> users() {
        return jdbc.queryForList("""
                SELECT id, nom, email, role, actif, last_login_at AS "lastLoginAt", created_at AS "createdAt"
                FROM app_users
                ORDER BY created_at DESC, id DESC
                """);
    }

    @PatchMapping("/admin/users/{id}")
    public Map<String, Object> updateUser(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request) {
        var role = request.role().trim().toUpperCase();
        if (!ROLES.contains(role)) {
            throw new IllegalArgumentException("Role invalide");
        }
        jdbc.update("UPDATE app_users SET role = ?, actif = ? WHERE id = ?", role, request.actif(), id);
        data.audit("UPDATE", "app_users", id);
        return jdbc.queryForMap("""
                SELECT id, nom, email, role, actif, last_login_at AS "lastLoginAt", created_at AS "createdAt"
                FROM app_users
                WHERE id = ?
                """, id);
    }

    @GetMapping("/users/active")
    public List<Map<String, Object>> activeUsers() {
        return jdbc.queryForList("""
                SELECT id, nom, email, role
                FROM app_users
                WHERE actif = TRUE
                ORDER BY nom
                """);
    }

    public record UpdateUserRequest(@NotBlank String role, boolean actif) {}
}
