package br.com.impar.crm.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autentica a requisição a partir do cabeçalho {@code Authorization: Bearer <token>}.
 *
 * <p>O filtro nunca rejeita nada por conta própria: token ausente ou inválido apenas deixa o
 * contexto de segurança vazio, e a decisão de recusar fica com as regras de autorização. Isso evita
 * que uma rota pública passe a exigir token só porque alguém mandou um `Authorization` estranho.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            chain.doFilter(request, response);
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        jwtService
            .extractSubject(header.substring(BEARER_PREFIX.length()))
            // Confere que o usuário ainda existe: um token válido de conta removida não deve valer.
            .flatMap(userRepository::findByEmailIgnoringCase)
            .ifPresent(user -> {
                var authentication = new UsernamePasswordAuthenticationToken(
                    user.getEmail(), null, List.of());
                authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });

        chain.doFilter(request, response);
    }
}
