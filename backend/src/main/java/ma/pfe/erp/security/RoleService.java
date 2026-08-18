package ma.pfe.erp.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RoleService {
    private final JdbcTemplate jdbc;
    public RoleService(JdbcTemplate jdbc){this.jdbc=jdbc;}

    public SessionUser session(String email){
        var users=jdbc.queryForList("SELECT u.id,u.nom,u.email,u.role,u.actif,u.must_change_password AS \"mustChangePassword\",COALESCE(r.nom,u.role) AS \"roleLabel\" FROM app_users u LEFT JOIN app_roles r ON r.code=u.role WHERE lower(u.email)=lower(?)",email);
        if(users.isEmpty()||!Boolean.TRUE.equals(users.getFirst().get("actif")))throw new IllegalArgumentException("Compte desactive ou introuvable");
        var u=users.getFirst();var role=String.valueOf(u.get("role"));
        return new SessionUser(((Number)u.get("id")).longValue(),String.valueOf(u.get("nom")),String.valueOf(u.get("email")),role,String.valueOf(u.get("roleLabel")),permissions(role),Boolean.TRUE.equals(u.get("mustChangePassword")));
    }

    public List<String> permissions(String role){return jdbc.queryForList("SELECT permission FROM app_role_permissions WHERE role_code=? ORDER BY permission",String.class,role);}
    public boolean exists(String role){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM app_roles WHERE code=?)",Boolean.class,role));}
    public List<Map<String,Object>> roles(){
        var roles=jdbc.queryForList("SELECT r.code,r.nom,r.protected_role AS \"protectedRole\",COUNT(DISTINCT u.id) AS \"userCount\" FROM app_roles r LEFT JOIN app_users u ON u.role=r.code GROUP BY r.code,r.nom,r.protected_role ORDER BY r.protected_role DESC,r.nom");
        roles.forEach(r->r.put("permissions",permissions(String.valueOf(r.get("code")))));return roles;
    }
    public Set<String> validatePermissions(Collection<String> values){var result=new LinkedHashSet<String>();if(values!=null)for(var value:values){var code=value==null?"":value.trim().toUpperCase();if(!Permissions.ALL.contains(code))throw new IllegalArgumentException("Permission invalide: "+value);result.add(code);}var selected=Permissions.DEFINITIONS.stream().filter(d->result.contains(d.code())).toList();for(var permission:selected)if(!"VIEW".equals(permission.level()))Permissions.DEFINITIONS.stream().filter(d->"VIEW".equals(d.level())&&d.module().equals(permission.module())&&d.label().equals(permission.label())).findFirst().ifPresent(d->result.add(d.code()));return result;}
    public record SessionUser(long id,String nom,String email,String role,String roleLabel,List<String> permissions,boolean mustChangePassword){}
}
