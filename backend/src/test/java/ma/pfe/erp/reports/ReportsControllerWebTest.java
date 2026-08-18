package ma.pfe.erp.reports;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import ma.pfe.erp.security.AuthTokenService;
import ma.pfe.erp.security.RoleService;
import java.util.List;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportsController.class)
@AutoConfigureMockMvc(addFilters=false)
class ReportsControllerWebTest{
 @Autowired MockMvc mvc;@MockBean JdbcTemplate jdbc;@MockBean AuthTokenService tokenService;@MockBean RoleService roleService;
 @Test void exactAuditRouteAcceptsItsDedicatedFilters()throws Exception{when(jdbc.queryForList(anyString(),any(Object[].class))).thenReturn(List.of());mvc.perform(get("/api/v1/reports/audit.csv").param("search","admin").param("action","UPDATE").param("from","2026-08-01").param("to","2026-08-12")).andExpect(status().isOk()).andExpect(header().string("Content-Disposition",org.hamcrest.Matchers.containsString("rapport-audit.csv")));}
}
