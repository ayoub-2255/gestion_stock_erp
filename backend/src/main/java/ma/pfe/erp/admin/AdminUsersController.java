package ma.pfe.erp.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.pfe.erp.catalog.PersistentErpService;
import ma.pfe.erp.security.RoleService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUsersController {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#";
    private final JdbcTemplate jdbc; private final PersistentErpService data; private final PasswordEncoder encoder; private final RoleService roles; private final SecureRandom random = new SecureRandom();

    @Autowired public AdminUsersController(JdbcTemplate jdbc, PersistentErpService data, PasswordEncoder encoder,RoleService roles) { this.jdbc=jdbc; this.data=data; this.encoder=encoder;this.roles=roles; }
    public AdminUsersController(JdbcTemplate jdbc, PersistentErpService data, PasswordEncoder encoder){this(jdbc,data,encoder,null);}

    @GetMapping
    public List<Map<String,Object>> users() { return jdbc.queryForList("SELECT id,nom,email,role,actif,must_change_password AS \"mustChangePassword\",photo_path AS \"photoPath\",last_login_at AS \"lastLoginAt\",created_at AS \"createdAt\" FROM app_users ORDER BY created_at DESC,id DESC"); }

    @PostMapping @Transactional
    public Map<String,Object> create(@Valid @RequestBody CreateUserRequest r) {
        var role=validRole(r.role()); var email=r.email().trim().toLowerCase(Locale.ROOT);
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM app_users WHERE lower(email)=lower(?))",Boolean.class,email))) throw new IllegalArgumentException("Un compte existe deja avec cet email");
        var row=jdbc.queryForMap("INSERT INTO app_users(nom,email,password_hash,role,actif,must_change_password) VALUES (?,?,?,?,?,TRUE) RETURNING id,nom,email,role,actif,must_change_password AS \"mustChangePassword\"",r.nom().trim(),email,encoder.encode(r.password()),role,r.actif());
        data.audit("CREATE","app_users",row.get("id")); return row;
    }

    @PatchMapping("/{id}") @Transactional
    public Map<String,Object> update(@PathVariable long id,@Valid @RequestBody UpdateUserRequest r) { protect(id,r); jdbc.update("UPDATE app_users SET role=?,actif=? WHERE id=?",validRole(r.role()),r.actif(),id); data.audit("UPDATE","app_users",id); return byId(id); }

    @PatchMapping("/bulk") @Transactional
    public List<Map<String,Object>> bulk(@Valid @RequestBody List<UpdateItem> updates) { if(updates.size()>100) throw new IllegalArgumentException("Maximum 100 utilisateurs par lot"); var out=new ArrayList<Map<String,Object>>(); for(var item:updates) out.add(update(item.id(),new UpdateUserRequest(item.role(),item.actif()))); return out; }

    @PostMapping("/{id}/reset-password")
    public TemporaryPasswordResponse reset(@PathVariable long id) { if(!exists(id)) throw new IllegalArgumentException("Utilisateur introuvable"); var password=randomPassword(); jdbc.update("UPDATE app_users SET password_hash=?,must_change_password=TRUE WHERE id=?",encoder.encode(password),id); data.audit("PASSWORD_RESET","app_users",id); return new TemporaryPasswordResponse(password,"Le mot de passe temporaire ne sera plus affiche."); }

    @GetMapping("/active")
    public List<Map<String,Object>> activeUsers() { return jdbc.queryForList("SELECT id,nom,email,role FROM app_users WHERE actif=TRUE ORDER BY nom"); }

    private void protect(long id,UpdateUserRequest r) {
        var current=SecurityContextHolder.getContext().getAuthentication().getName(); var user=jdbc.queryForMap("SELECT email,role,actif FROM app_users WHERE id=?",id);
        if(current.equalsIgnoreCase(String.valueOf(user.get("email"))) && (!r.actif() || !"ADMINISTRATEUR".equals(validRole(r.role())))) throw new IllegalArgumentException("Vous ne pouvez pas desactiver votre propre compte ni retirer votre role administrateur");
        if("ADMINISTRATEUR".equals(user.get("role")) && (!r.actif() || !"ADMINISTRATEUR".equals(validRole(r.role())))) { var count=jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE role='ADMINISTRATEUR' AND actif=TRUE",Integer.class); if(count!=null&&count<=1) throw new IllegalArgumentException("Le dernier administrateur actif doit etre conserve"); }
    }
    private String validRole(String role) { var value=role==null?"":role.trim().toUpperCase(); var valid=roles!=null?roles.exists(value):Set.of("ADMINISTRATEUR","COMMERCIAL","RESPONSABLE_STOCK").contains(value);if(!valid) throw new IllegalArgumentException("Rôle invalide"); return value; }
    private boolean exists(long id) { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM app_users WHERE id=?)",Boolean.class,id)); }
    private Map<String,Object> byId(long id) { return jdbc.queryForMap("SELECT id,nom,email,role,actif,must_change_password AS \"mustChangePassword\",photo_path AS \"photoPath\",last_login_at AS \"lastLoginAt\",created_at AS \"createdAt\" FROM app_users WHERE id=?",id); }
    private String randomPassword(){var b=new StringBuilder();for(int i=0;i<14;i++)b.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));return b.toString();}

    public record UpdateUserRequest(@NotBlank String role,boolean actif){}
    public record UpdateItem(@Positive long id,@NotBlank String role,boolean actif){}
    public record CreateUserRequest(@NotBlank String nom,@NotBlank @Email String email,@Size(min=8) String password,@NotBlank String role,boolean actif){}
    public record TemporaryPasswordResponse(String temporaryPassword,String message){}
}
