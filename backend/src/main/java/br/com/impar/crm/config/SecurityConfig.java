package br.com.impar.crm.config;

import br.com.impar.crm.auth.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuração de segurança HTTP.
 *
 * <ul>
 *   <li>sessão {@code STATELESS} — nenhum cookie de sessão é emitido; a identidade vem do JWT;
 *   <li>CSRF desabilitado, coerente com API stateless autenticada por cabeçalho, e não por cookie
 *       (sem cookie de sessão não existe o vetor que o CSRF token protege);
 *   <li>sem CORS configurado: o nginx faz proxy de {@code /api} na mesma origem, então o navegador
 *       nunca emite requisição cross-origin;
 *   <li>401 e 403 saem no mesmo formato {@code ProblemDetail} dos demais erros da API, para que o
 *       frontend tenha um único caminho de tratamento.
 * </ul>
 */
@Configuration
public class SecurityConfig {

    /** Rotas públicas. Tudo o que não estiver aqui exige token. */
    static final String[] PUBLIC_ENDPOINTS = {
        "/api/v1/auth/login",
        "/api/actuator/health",
        "/api/actuator/health/**",
        "/api/v3/api-docs",
        "/api/v3/api-docs/**",
        "/api/swagger-ui.html",
        "/api/swagger-ui/**"
    };

    private final JwtAuthenticationFilter jwtFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter, ObjectMapper objectMapper) {
        this.jwtFilter = jwtFilter;
        this.objectMapper = objectMapper;
    }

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
                .anyRequest().authenticated())
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(problemDetailEntryPoint())
                .accessDeniedHandler(problemDetailAccessDeniedHandler()))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    /** 401 para requisição sem token válido. */
    @Bean
    AuthenticationEntryPoint problemDetailEntryPoint() {
        return (request, response, exception) -> writeProblem(
            response,
            request,
            HttpStatus.UNAUTHORIZED,
            "unauthorized",
            "Não autenticado",
            "Faça login para acessar este recurso.");
    }

    /** 403 para usuário autenticado sem permissão (reservado para quando houver papéis, L-01). */
    @Bean
    AccessDeniedHandler problemDetailAccessDeniedHandler() {
        return (request, response, exception) -> writeProblem(
            response,
            request,
            HttpStatus.FORBIDDEN,
            "forbidden",
            "Acesso negado",
            "Sua conta não tem permissão para esta operação.");
    }

    private void writeProblem(
        HttpServletResponse response,
        HttpServletRequest request,
        HttpStatus status,
        String typeSlug,
        String title,
        String detail)
        throws IOException {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://crm.impar/errors/" + typeSlug));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
