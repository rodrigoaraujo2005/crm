package br.com.impar.crm.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emissão e verificação dos tokens JWT (HS256).
 *
 * <p>O segredo vem exclusivamente de variável de ambiente. Se estiver ausente ou curto demais, a
 * aplicação <strong>não sobe</strong>: um fallback silencioso para uma chave fraca é pior do que
 * uma falha visível na inicialização, porque produziria tokens forjáveis sem ninguém perceber.
 */
@Service
public class JwtService {

    /** HS256 exige chave de no mínimo 256 bits. */
    private static final int MIN_SECRET_BYTES = 32;

    private final String secret;
    private final Duration expiration;
    private SecretKey key;

    public JwtService(
        @Value("${app.security.jwt.secret:}") String secret,
        @Value("${app.security.jwt.expiration-minutes:120}") long expirationMinutes) {
        this.secret = secret;
        this.expiration = Duration.ofMinutes(expirationMinutes);
    }

    @PostConstruct
    void validateAndBuildKey() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "JWT_SECRET não configurado. Defina a variável de ambiente antes de subir a aplicação "
                    + "(veja .env.example).");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                "JWT_SECRET curto demais: %d bytes, mínimo %d. Gere um com: openssl rand -base64 48"
                    .formatted(bytes.length, MIN_SECRET_BYTES));
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(user.getEmail())
            .claim("name", user.getName())
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(expiration)))
            .signWith(key)
            .compact();
    }

    /**
     * Devolve o e-mail do token, ou vazio se ele for inválido, expirado ou adulterado.
     *
     * <p>Retorna {@link Optional} em vez de propagar exceção: token inválido é situação esperada
     * numa API pública, não um erro excepcional.
     */
    public Optional<String> extractSubject(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getExpirationSeconds() {
        return expiration.toSeconds();
    }
}
