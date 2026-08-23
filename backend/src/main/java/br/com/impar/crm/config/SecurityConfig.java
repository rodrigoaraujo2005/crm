package br.com.impar.crm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração de segurança HTTP.
 *
 * <p><strong>ESTADO ATUAL (fase F0 — scaffolding):</strong> a API ainda está aberta porque os
 * endpoints de autenticação só são implementados na fase F7. A troca para
 * {@code .anyRequest().authenticated()} com o filtro JWT está prevista em F7 e é coberta por
 * teste ("acesso não autenticado deve retornar 401"). Ver
 * {@code docs/01-plano-de-desenvolvimento.md} §11.
 *
 * <p>O que já vale desde agora:
 * <ul>
 *   <li>sessão {@code STATELESS} — nenhum cookie de sessão é emitido;
 *   <li>CSRF desabilitado, coerente com API stateless consumida por token (não por cookie);
 *   <li>sem CORS configurado: o nginx faz proxy de {@code /api} na mesma origem, então o
 *       navegador nunca emite requisição cross-origin.
 * </ul>
 */
@Configuration
public class SecurityConfig {

    /** Rotas que permanecem públicas mesmo depois de F7. */
    static final String[] PUBLIC_ENDPOINTS = {
        "/api/v1/auth/login",
        "/actuator/health",
        "/actuator/health/**",
        "/v3/api-docs",
        "/v3/api-docs/**",
        "/swagger-ui.html",
        "/swagger-ui/**"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(Customizer.withDefaults()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                // TODO(F7): trocar por .anyRequest().authenticated() + JwtAuthenticationFilter
                .anyRequest().permitAll())
            .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
