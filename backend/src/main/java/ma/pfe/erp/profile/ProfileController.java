package ma.pfe.erp.profile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/v1/profile")
public class ProfileController {
    private final JdbcTemplate jdbc;private final PasswordEncoder encoder;private final PersistentErpService data;
    public ProfileController(JdbcTemplate jdbc,PasswordEncoder encoder,PersistentErpService data){this.jdbc=jdbc;this.encoder=encoder;this.data=data;}
    @GetMapping public Map<String,Object> me(){return jdbc.queryForMap("SELECT id,nom,email,role,photo_path AS \"photoPath\",must_change_password AS \"mustChangePassword\" FROM app_users WHERE lower(email)=lower(?)",email());}
    @PutMapping public Map<String,Object> update(@Valid @RequestBody ProfileRequest r){var id=id();jdbc.update("UPDATE app_users SET nom=? WHERE id=?",r.nom().trim(),id);data.audit("UPDATE_PROFILE","app_users",id);return me();}
    @PostMapping("/password") public Map<String,String> password(@Valid @RequestBody PasswordRequest r){var row=jdbc.queryForMap("SELECT id,password_hash FROM app_users WHERE id=?",id());if(!encoder.matches(r.currentPassword(),String.valueOf(row.get("password_hash"))))throw new IllegalArgumentException("Mot de passe actuel incorrect");jdbc.update("UPDATE app_users SET password_hash=?,must_change_password=FALSE WHERE id=?",encoder.encode(r.newPassword()),row.get("id"));data.audit("CHANGE_PASSWORD","app_users",row.get("id"));return Map.of("message","Mot de passe modifie");}
    private String email(){return SecurityContextHolder.getContext().getAuthentication().getName();} private long id(){var value=jdbc.queryForObject("SELECT id FROM app_users WHERE lower(email)=lower(?)",Long.class,email());if(value==null)throw new IllegalArgumentException("Utilisateur introuvable");return value;}
    public record ProfileRequest(@NotBlank String nom){} public record PasswordRequest(@NotBlank String currentPassword,@Size(min=8) String newPassword){}
}
