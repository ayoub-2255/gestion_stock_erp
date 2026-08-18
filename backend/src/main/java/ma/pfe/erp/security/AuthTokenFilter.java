package ma.pfe.erp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AuthTokenFilter extends OncePerRequestFilter {
    private final AuthTokenService tokenService;
    private final RoleService roles;

    public AuthTokenFilter(AuthTokenService tokenService,RoleService roles) {
        this.tokenService = tokenService;
        this.roles=roles;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || (path.startsWith("/api/v1/auth/") && !path.equals("/api/v1/auth/session"))
                || path.equals("/api/v1/system/health")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/swagger-ui/")
                || path.startsWith("/v3/api-docs/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!header.startsWith("Bearer ")) {
            unauthorized(response, "Format d'autorisation invalide");
            return;
        }
        try {
            var principal = tokenService.validate(header.substring(7));
            var session=roles.session(principal.email());
            var authorities = java.util.stream.Stream.concat(java.util.stream.Stream.of(session.role()),session.permissions().stream())
                    .map(SimpleGrantedAuthority::new)
                    .toList();
            var authentication = new UsernamePasswordAuthenticationToken(principal.email(), null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (AuthTokenService.InvalidTokenException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            unauthorized(response, ex.getMessage());
        }
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"message":"%s","path":"/api/v1/auth"}
                """.formatted(message.replace("\"", "\\\"")));
    }
}
