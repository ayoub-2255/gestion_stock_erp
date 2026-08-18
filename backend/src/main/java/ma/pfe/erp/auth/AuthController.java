package ma.pfe.erp.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ma.pfe.erp.security.AuthTokenService;
import ma.pfe.erp.security.RoleService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService tokenService;
    private final RoleService roles;
    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired public AuthController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AuthTokenService tokenService,RoleService roles) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.roles=roles;
    }
    public AuthController(JdbcTemplate jdbc,PasswordEncoder passwordEncoder,AuthTokenService tokenService){this(jdbc,passwordEncoder,tokenService,null);}

    @GetMapping("/session")
    public AuthResponse session(){return authResponse(roles.session(SecurityContextHolder.getContext().getAuthentication().getName()),null);}

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        ensureDemoUsers();
        var email = request.email().toLowerCase();
        var users = jdbc.query("""
                SELECT id, nom, email, password_hash, role, actif, must_change_password
                FROM app_users
                WHERE lower(email) = lower(?)
                """, this::mapUser, email);
        if (users.isEmpty()) {
            recordLogin(email, "FAILED", "Utilisateur introuvable");
            throw new IllegalArgumentException("Identifiants invalides");
        }
        var user = users.get(0);
        if (!user.actif()) {
            recordLogin(email, "FAILED", "Compte desactive");
            throw new IllegalArgumentException("Compte desactive");
        }
        if (!passwordEncoder.matches(request.password(), user.passwordHash())) {
            recordLogin(email, "FAILED", "Mot de passe incorrect");
            throw new IllegalArgumentException("Identifiants invalides");
        }
        jdbc.update("UPDATE app_users SET last_login_at = now() WHERE id = ?", user.id());
        recordLogin(email, "SUCCESS", "Connexion reussie");
        return authResponse(user);
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        ensureDemoUsers();
        var exists = jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE lower(email) = lower(?)", Integer.class, request.email());
        if (exists != null && exists > 0) {
            throw new IllegalArgumentException("Un compte existe deja avec cet email");
        }
        var users = jdbc.query("""
                INSERT INTO app_users(nom, email, password_hash, role, actif)
                VALUES (?, ?, ?, 'COMMERCIAL', TRUE)
                RETURNING id, nom, email, password_hash, role, actif, must_change_password
                """, this::mapUser, request.nom(), request.email().toLowerCase(), passwordEncoder.encode(request.password()));
        recordLogin(request.email(), "REGISTERED", "Compte cree");
        return authResponse(users.get(0));
    }

    @PostMapping("/forgot-password")
    public ResetResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        ensureDemoUsers();
        var users = jdbc.queryForList("SELECT id FROM app_users WHERE lower(email) = lower(?) AND actif = TRUE", request.email());
        if (users.isEmpty()) {
            jdbc.update("INSERT INTO login_events(email, status, message) VALUES (?, 'RESET_REQUESTED', 'Email introuvable')", request.email());
            return new ResetResponse("Si ce compte existe, un code de reinitialisation a ete genere.", null);
        }
        var token = resetToken();
        jdbc.update("""
                INSERT INTO password_reset_tokens(user_id, email, reset_token, expires_at)
                VALUES (?, ?, ?, ?)
                """, users.get(0).get("id"), request.email().toLowerCase(), token, LocalDateTime.now().plusMinutes(30));
        jdbc.update("INSERT INTO login_events(email, status, message) VALUES (?, 'RESET_REQUESTED', 'Code genere')", request.email());
        return new ResetResponse("Code de reinitialisation genere. En production il serait envoye par email.", token);
    }

    @PostMapping("/reset-password")
    public ResetResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        var tokens = jdbc.queryForList("""
                SELECT id, user_id AS "userId"
                FROM password_reset_tokens
                WHERE reset_token = ? AND used_at IS NULL AND expires_at > now()
                """, request.token());
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Code invalide ou expire");
        }
        var token = tokens.get(0);
        jdbc.update("UPDATE app_users SET password_hash = ?, must_change_password = FALSE WHERE id = ?",
                passwordEncoder.encode(request.password()), token.get("userId"));
        jdbc.update("UPDATE password_reset_tokens SET used_at = now() WHERE id = ?", token.get("id"));
        jdbc.update("""
                INSERT INTO login_events(email, status, message)
                SELECT email, 'PASSWORD_RESET', 'Mot de passe reinitialise' FROM app_users WHERE id = ?
                """, token.get("userId"));
        return new ResetResponse("Mot de passe reinitialise. Vous pouvez vous connecter.", null);
    }

    private AuthResponse authResponse(UserAccount user) {
        var token=tokenService.issueToken(user.email(),List.of(user.role()));if(roles==null)return new AuthResponse(token,user.nom(),user.email(),List.of(user.role()),user.role(),user.role(),List.of(),user.mustChangePassword());return authResponse(roles.session(user.email()),token);
    }

    private AuthResponse authResponse(RoleService.SessionUser user,String token){return new AuthResponse(token,user.nom(),user.email(),List.of(user.role()),user.role(),user.roleLabel(),user.permissions(),user.mustChangePassword());}

    private UserAccount mapUser(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new UserAccount(
                rs.getLong("id"),
                rs.getString("nom"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getBoolean("actif"),
                rs.getBoolean("must_change_password")
        );
    }

    private void ensureDemoUsers() {
        ensureDemoUser("Administrateur ERP", "admin@erp.local", "admin123", "ADMINISTRATEUR");
        ensureDemoUser("Commercial ERP", "commercial@erp.local", "commercial123", "COMMERCIAL");
        ensureDemoUser("Responsable Stock", "stock@erp.local", "stock123", "RESPONSABLE_STOCK");
    }

    private void ensureDemoUser(String nom, String email, String password, String role) {
        var exists = jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE lower(email) = lower(?)", Integer.class, email);
        if (exists != null && exists > 0) {
            jdbc.update("UPDATE app_users SET role = ? WHERE lower(email) = lower(?)", role, email);
            return;
        }
        jdbc.update("""
                INSERT INTO app_users(nom, email, password_hash, role, actif, must_change_password)
                VALUES (?, ?, ?, ?, TRUE, FALSE)
                """, nom, email, passwordEncoder.encode(password), role);
    }

    private void recordLogin(String email, String status, String message) {
        jdbc.update("INSERT INTO login_events(email, status, message) VALUES (?, ?, ?)", email.toLowerCase(), status, message);
        jdbc.update("""
                INSERT INTO audit_events(actor, action, entity_name, entity_id)
                VALUES (?, ?, 'auth', ?)
                """, email.toLowerCase(), status, email.toLowerCase());
    }

    private String resetToken() {
        var bytes = new byte[16];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes).toUpperCase();
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
        public LoginRequest {
            email = email == null ? "" : email.trim();
            password = password == null ? "" : password.trim();
        }
    }

    public record RegisterRequest(@NotBlank String nom, @NotBlank @Email String email, @Size(min = 6) String password) {
        public RegisterRequest {
            nom = nom == null ? "" : nom.trim();
            email = email == null ? "" : email.trim();
            password = password == null ? "" : password.trim();
        }
    }

    public record ForgotPasswordRequest(@NotBlank @Email String email) {
        public ForgotPasswordRequest {
            email = email == null ? "" : email.trim();
        }
    }

    public record ResetPasswordRequest(@NotBlank String token, @Size(min = 6) String password) {
        public ResetPasswordRequest {
            token = token == null ? "" : token.trim();
            password = password == null ? "" : password.trim();
        }
    }

    public record AuthResponse(String token, String nom, String email, List<String> roles,String role,String roleLabel,List<String> permissions, boolean mustChangePassword) {}
    public record ResetResponse(String message, String resetToken) {}
    private record UserAccount(long id, String nom, String email, String passwordHash, String role, boolean actif, boolean mustChangePassword) {}
}
