package ma.pfe.erp.admin;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/users") public class ActiveUsersController {private final JdbcTemplate jdbc;public ActiveUsersController(JdbcTemplate jdbc){this.jdbc=jdbc;}@GetMapping("/active") public List<Map<String,Object>> active(){return jdbc.queryForList("SELECT id,nom,email,role FROM app_users WHERE actif=TRUE ORDER BY nom");}}
