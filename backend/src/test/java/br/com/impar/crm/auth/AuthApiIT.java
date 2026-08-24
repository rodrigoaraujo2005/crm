package br.com.impar.crm.auth;

import br.com.impar.crm.support.PostgresIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@PostgresIntegrationTest
@DisplayName("Autenticação e proteção da API (R6 — segurança mínima, P-01)")
class AuthApiIT {

    private static final String EMAIL = "operador@impar.local";
    private static final String PASSWORD = "senha-de-teste-123";

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        userRepository.save(new User(EMAIL, passwordEncoder.encode(PASSWORD), "Operador"));
    }

    private String login() throws Exception {
        MvcResult result = mockMvc
            .perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "%s", "password": "%s"}
                    """.formatted(EMAIL, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();

        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    @Test
    @DisplayName("login válido devolve token e dados do usuário")
    void loginSucceeds() throws Exception {
        mockMvc
            .perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "%s", "password": "%s"}
                    """.formatted(EMAIL, PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.expiresIn").isNumber())
            .andExpect(jsonPath("$.user.email").value(EMAIL))
            .andExpect(jsonPath("$.user.name").value("Operador"))
            // O hash da senha jamais pode aparecer na resposta.
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("e-mail inexistente e senha errada devolvem a mesma resposta, sem permitir enumeração")
    void loginFailuresAreIndistinguishable() throws Exception {
        String wrongPassword = mockMvc
            .perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "%s", "password": "senha-errada"}
                    """.formatted(EMAIL)))
            .andExpect(status().isUnauthorized())
            .andReturn()
            .getResponse()
            .getContentAsString();

        String unknownEmail = mockMvc
            .perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "ninguem@impar.local", "password": "%s"}
                    """.formatted(PASSWORD)))
            .andExpect(status().isUnauthorized())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThat(wrongPassword).isEqualTo(unknownEmail);
        assertThat(wrongPassword).contains("E-mail ou senha inválidos");
    }

    @Test
    @DisplayName("login com corpo inválido devolve 400, não 401")
    void loginValidatesPayload() throws Exception {
        mockMvc
            .perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "nao-e-email", "password": ""}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[?(@.field=='email')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='password')]").isNotEmpty());
    }

    @Test
    @DisplayName("sem token, toda a API de negócio responde 401 no formato ProblemDetail")
    void rejectsUnauthenticatedAccess() throws Exception {
        for (String path : new String[] {
            "/api/v1/vehicles", "/api/v1/customers", "/api/v1/opportunities", "/api/v1/dashboard/summary"
        }) {
            mockMvc
                .perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Não autenticado"))
                .andExpect(jsonPath("$.status").value(401));
        }

        // Escrita também: um 401 no GET não valeria de nada se o POST passasse.
        mockMvc
            .perform(post("/api/v1/vehicles").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
        mockMvc
            .perform(delete("/api/v1/vehicles/{id}", "00000000-0000-7000-8000-000000000000"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("com token válido, a API responde normalmente")
    void allowsAuthenticatedAccess() throws Exception {
        String token = login();

        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());

        mockMvc
            .perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    @DisplayName("token adulterado ou malformado é recusado")
    void rejectsTamperedToken() throws Exception {
        String token = login();
        String[] parts = token.split("\\.");

        // Altera o PRIMEIRO caractere do payload, não o último da assinatura.
        //
        // A primeira versão deste teste trocava o último caractere do token e falhava em cerca de
        // uma execução a cada quatro: numa assinatura HS512, o caractere final de base64url carrega
        // só 2 bits significativos, e os demais são descartados na decodificação — trocá-lo pode
        // produzir exatamente os mesmos bytes de assinatura. Um caractere no meio do payload tem os
        // 6 bits significativos, então a alteração é sempre real e a assinatura nunca fecha.
        String tamperedPayload =
            (parts[1].startsWith("A") ? "B" : "A") + parts[1].substring(1);
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];

        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer " + tampered))
            .andExpect(status().isUnauthorized());

        // Assinatura truncada.
        String truncated = parts[0] + "." + parts[1] + "." + parts[2].substring(0, parts[2].length() - 8);
        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer " + truncated))
            .andExpect(status().isUnauthorized());

        // Assinatura vazia — o clássico ataque de "alg: none" tentado na marra.
        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer " + parts[0] + "." + parts[1] + "."))
            .andExpect(status().isUnauthorized());

        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer nao-e-um-jwt"))
            .andExpect(status().isUnauthorized());

        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Basic YWRtaW46YWRtaW4="))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("token de usuário removido deixa de valer imediatamente")
    void rejectsTokenOfDeletedUser() throws Exception {
        String token = login();
        userRepository.deleteAll();

        mockMvc
            .perform(get("/api/v1/vehicles").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("health e documentação da API continuam públicos")
    void keepsPublicEndpointsOpen() throws Exception {
        mockMvc.perform(get("/api/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v3/api-docs")).andExpect(status().isOk());
    }
}
