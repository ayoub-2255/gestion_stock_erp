package ma.pfe.erp.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import ma.pfe.erp.catalog.PersistentErpService;
import ma.pfe.erp.security.Permissions;
import ma.pfe.erp.security.RoleService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/roles")
public class AdminRolesController {
    private final JdbcTemplate jdbc;private final RoleService roles;private final PersistentErpService data;
    public AdminRolesController(JdbcTemplate jdbc,RoleService roles,PersistentErpService data){this.jdbc=jdbc;this.roles=roles;this.data=data;}

    @GetMapping public List<Map<String,Object>> list(){return roles.roles();}
    @GetMapping("/permissions") public List<Permissions.Definition> permissions(){return Permissions.DEFINITIONS;}

    @PostMapping @Transactional public Map<String,Object> create(@Valid @RequestBody RoleRequest request){
        var name=cleanName(request.nom());ensureUniqueName(name,null);var code=nextCode(name);var permissions=roles.validatePermissions(request.permissions());
        jdbc.update("INSERT INTO app_roles(code,nom,protected_role) VALUES (?,?,FALSE)",code,name);replacePermissions(code,permissions);data.audit("CREATE","app_roles",code);return byCode(code);
    }
    @PutMapping("/{code}") @Transactional public Map<String,Object> update(@PathVariable String code,@Valid @RequestBody RoleRequest request){
        var current=role(code);if(Boolean.TRUE.equals(current.get("protectedRole")))throw new IllegalArgumentException("Les rôles prédéfinis ne peuvent pas être modifiés");
        var name=cleanName(request.nom());ensureUniqueName(name,code);var permissions=roles.validatePermissions(request.permissions());jdbc.update("UPDATE app_roles SET nom=? WHERE code=?",name,code);replacePermissions(code,permissions);data.audit("UPDATE","app_roles",code);return byCode(code);
    }
    @DeleteMapping("/{code}") @Transactional public void delete(@PathVariable String code){
        var current=role(code);if(Boolean.TRUE.equals(current.get("protectedRole")))throw new IllegalArgumentException("Les rôles prédéfinis ne peuvent pas être supprimés");
        var count=jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE role=?",Integer.class,code);if(count!=null&&count>0)throw new IllegalArgumentException("Ce rôle est attribué à des utilisateurs");jdbc.update("DELETE FROM app_roles WHERE code=?",code);data.audit("DELETE","app_roles",code);
    }
    private void replacePermissions(String code,Set<String> permissions){jdbc.update("DELETE FROM app_role_permissions WHERE role_code=?",code);for(var permission:permissions)jdbc.update("INSERT INTO app_role_permissions(role_code,permission) VALUES (?,?)",code,permission);}
    private Map<String,Object> byCode(String code){return roles.roles().stream().filter(r->code.equals(r.get("code"))).findFirst().orElseThrow();}
    private Map<String,Object> role(String code){var rows=jdbc.queryForList("SELECT code,nom,protected_role AS \"protectedRole\" FROM app_roles WHERE code=?",code);if(rows.isEmpty())throw new IllegalArgumentException("Rôle introuvable");return rows.getFirst();}
    private void ensureUniqueName(String name,String except){var count=except==null?jdbc.queryForObject("SELECT COUNT(*) FROM app_roles WHERE lower(nom)=lower(?)",Integer.class,name):jdbc.queryForObject("SELECT COUNT(*) FROM app_roles WHERE lower(nom)=lower(?) AND code<>?",Integer.class,name,except);if(count!=null&&count>0)throw new IllegalArgumentException("Un rôle existe déjà avec ce nom");}
    private String cleanName(String name){var value=name==null?"":name.trim().replaceAll("\\s+"," ");if(value.length()<2||value.length()>120)throw new IllegalArgumentException("Le nom du rôle doit contenir entre 2 et 120 caractères");return value;}
    private String nextCode(String name){var ascii=Normalizer.normalize(name,Normalizer.Form.NFD).replaceAll("\\p{M}","").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+","_").replaceAll("(^_|_$)","");if(ascii.isBlank())ascii="PERSONNALISE";var base="ROLE_"+ascii;var code=base;for(int i=2;roles.exists(code);i++)code=base+"_"+i;return code;}
    public record RoleRequest(@NotBlank String nom,Collection<String> permissions){}
}
