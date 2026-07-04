package ma.pfe.erp.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthTokenServiceTest {
    private final Instant now = Instant.parse("2026-06-25T12:00:00Z");

    @Test
    void signedTokenRoundTripsPrincipal() {
        var service = new AuthTokenService("secret", 60, Clock.fixed(now, ZoneOffset.UTC));

        var token = service.issueToken("Admin@ERP.Local", List.of("ADMINISTRATEUR"));
        var principal = service.validate(token);

        assertThat(principal.email()).isEqualTo("admin@erp.local");
        assertThat(principal.roles()).containsExactly("ADMINISTRATEUR");
        assertThat(principal.expiresAt()).isEqualTo(now.plusSeconds(60));
    }

    @Test
    void rejectsExpiredToken() {
        var issuer = new AuthTokenService("secret", 60, Clock.fixed(now, ZoneOffset.UTC));
        var validator = new AuthTokenService("secret", 60, Clock.fixed(now.plusSeconds(61), ZoneOffset.UTC));

        var token = issuer.issueToken("admin@erp.local", List.of("ADMINISTRATEUR"));

        assertThatThrownBy(() -> validator.validate(token))
                .isInstanceOf(AuthTokenService.InvalidTokenException.class)
                .hasMessage("Session expiree");
    }

    @Test
    void rejectsTamperedToken() {
        var service = new AuthTokenService("secret", 60, Clock.fixed(now, ZoneOffset.UTC));
        var token = service.issueToken("admin@erp.local", List.of("ADMINISTRATEUR"));

        assertThatThrownBy(() -> service.validate(token + "x"))
                .isInstanceOf(AuthTokenService.InvalidTokenException.class);
    }
}
