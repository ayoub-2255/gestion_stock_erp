package ma.pfe.erp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

@Service
public class AuthTokenService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final long ttlSeconds;
    private final Clock clock;

    @Autowired
    public AuthTokenService(@Value("${app.jwt-secret}") String secret,
                            @Value("${app.token-ttl-seconds:86400}") long ttlSeconds) {
        this(secret, ttlSeconds, Clock.systemUTC());
    }

    AuthTokenService(String secret, long ttlSeconds, Clock clock) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("app.jwt-secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
        this.clock = clock;
    }

    public String issueToken(String email, List<String> roles) {
        var expiresAt = clock.instant().plusSeconds(ttlSeconds).getEpochSecond();
        var normalizedRoles = roles == null ? List.<String>of() : roles.stream()
                .map(String::trim)
                .filter(role -> !role.isBlank())
                .toList();
        var payload = String.join("|", email.toLowerCase(), String.valueOf(expiresAt), String.join(",", normalizedRoles));
        var encodedPayload = ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encodedPayload + "." + sign(encodedPayload);
    }

    public TokenPrincipal validate(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidTokenException("Token manquant");
        }
        var parts = token.split("\\.", -1);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new InvalidTokenException("Token invalide");
        }
        if (!MessageDigest.isEqual(sign(parts[0]).getBytes(StandardCharsets.UTF_8), parts[1].getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidTokenException("Signature invalide");
        }
        var payload = new String(DECODER.decode(parts[0]), StandardCharsets.UTF_8);
        var values = payload.split("\\|", -1);
        if (values.length != 3) {
            throw new InvalidTokenException("Token invalide");
        }
        var expiresAt = Instant.ofEpochSecond(parseExpiry(values[1]));
        if (!expiresAt.isAfter(clock.instant())) {
            throw new InvalidTokenException("Session expiree");
        }
        var roles = Arrays.stream(values[2].split(","))
                .map(String::trim)
                .filter(role -> !role.isBlank())
                .toList();
        return new TokenPrincipal(values[0], roles, expiresAt);
    }

    private long parseExpiry(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new InvalidTokenException("Date d'expiration invalide");
        }
    }

    private String sign(String value) {
        try {
            var mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return ENCODER.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Impossible de signer le token", ex);
        }
    }

    public record TokenPrincipal(String email, List<String> roles, Instant expiresAt) {}

    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message) {
            super(message);
        }
    }
}
