package br.com.digidatasistemas.starterPackage.service.implement;

import br.com.digidatasistemas.starterPackage.service.IJwtService;
import io.jsonwebtoken.Claims;
import br.com.digidatasistemas.starterPackage.repository.SessionRepository;
import java.util.UUID;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

import static br.com.digidatasistemas.starterPackage.constants.MessageConstants.MSG_JWT_EXPIRACAO_INVALIDA;
import static br.com.digidatasistemas.starterPackage.constants.MessageConstants.MSG_JWT_SEGREDO_TAMANHO_INVALIDO;

@Service
public class JwtService implements IJwtService {

    private final SecretKey key;
    private final long expirationMillis;
    private final Clock clock;
    private final SessionRepository sessions;

    @Autowired
    public JwtService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.expiration}") long expirationMillis,
            SessionRepository sessions
    ) {
        this(secret, expirationMillis, Clock.systemUTC(), sessions);
    }

    JwtService(String secret, long expirationMillis, Clock clock) {
        this(secret, expirationMillis, clock, null);
    }

    private JwtService(String secret, long expirationMillis, Clock clock, SessionRepository sessions) {
        this.sessions = sessions;
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(MSG_JWT_SEGREDO_TAMANHO_INVALIDO);
        }
        if (expirationMillis <= 0) {
            throw new IllegalArgumentException(MSG_JWT_EXPIRACAO_INVALIDA);
        }

        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationMillis;
        this.clock = clock;
    }

    @Override
    public String generateToken(UserDetails usuario) {
        return generateSessionToken(usuario.getUsername(), null, expirationMillis);
    }

    @Override
    public String generateSessionToken(String cpf, UUID accessId, long ttl) {
        Instant issuedAt = clock.instant();

        return Jwts.builder()
                .subject(cpf)
                .id(accessId == null ? null : accessId.toString())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusMillis(ttl)))
                .signWith(key)
                .compact();
    }

    @Override
    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    @Override
    public boolean isTokenValid(String token, UserDetails usuario) {
        Claims claims = extractClaims(token);

        return usuario.isEnabled()
                && usuario.getUsername().equals(claims.getSubject())
                && !claims.getExpiration().before(Date.from(clock.instant()))
                && (claims.getId() == null || sessions.active(UUID.fromString(claims.getId()),
                    claims.getSubject(), clock.millis()));
    }

    @Override
    public long getExpirationMillis() {
        return expirationMillis;
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
