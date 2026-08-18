package ma.pfe.erp.security;

import ma.pfe.erp.catalog.PersistentErpService;
import ma.pfe.erp.dashboard.DashboardController;
import ma.pfe.erp.system.SystemController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {DashboardController.class, SystemController.class})
@Import({SecurityConfig.class, AuthTokenFilter.class, AuthTokenService.class})
@TestPropertySource(properties = {
        "app.jwt-secret=test-secret",
        "app.token-ttl-seconds=86400"
})
class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthTokenService tokenService;

    @MockBean
    private PersistentErpService data;

    @MockBean
    private JdbcTemplate jdbc;

    @MockBean
    private RoleService roleService;

    @Test
    void protectedEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointAcceptsValidToken() throws Exception {
        when(data.dashboard()).thenReturn(Map.of("totalProduits", 0));
        when(roleService.session("admin@erp.local")).thenReturn(new RoleService.SessionUser(1,"Admin","admin@erp.local","ADMINISTRATEUR","Administrateur",List.of("DASHBOARD_VIEW"),false));
        var token = tokenService.issueToken("admin@erp.local", List.of("ADMINISTRATEUR"));

        mockMvc.perform(get("/api/v1/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void localFrontendOriginIsAllowedForCorsPreflight() throws Exception {
        mockMvc.perform(options("/api/v1/dashboard")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4300")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4300"));
    }

    @Test
    void publicHealthEndpointIgnoresStaleBearerToken() throws Exception {
        when(jdbc.queryForObject("SELECT 'UP'", String.class)).thenReturn("UP");

        mockMvc.perform(get("/api/v1/system/health")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer stale-token"))
                .andExpect(status().isOk());
    }
}
