package br.com.impar.crm.vehicle;

import br.com.impar.crm.auth.JwtService;
import br.com.impar.crm.auth.UserRepository;
import br.com.impar.crm.shared.exception.ResourceNotFoundException;
import br.com.impar.crm.shared.web.ApiExceptionHandler;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fatia web pura: exercita o contrato HTTP do controller sem banco nem contexto completo.
 *
 * <p>Complementa {@link VehicleApiIT} — aqui o alvo é a camada de tradução (validação, códigos de
 * status, formato do corpo de erro), que roda em milissegundos e falha por um motivo só.
 */
@WebMvcTest(VehicleController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandler.class)
@DisplayName("Contrato HTTP do controller de veículos")
class VehicleControllerWebTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean VehicleService service;

    // A fatia web carrega o SecurityConfig e, com ele, o JwtAuthenticationFilter. Estas duas
    // dependências dele vivem fora do slice; como os filtros estão desligados (addFilters = false),
    // basta que os beans existam.
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;

    @Test
    @DisplayName("corpo vazio devolve 400, não 500")
    void rejectsEmptyBody() throws Exception {
        mockMvc
            .perform(post("/api/v1/vehicles").contentType(MediaType.APPLICATION_JSON).content(""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Requisição malformada"));
    }

    @Test
    @DisplayName("campo desconhecido no JSON é rejeitado em vez de ignorado em silêncio")
    void rejectsUnknownField() throws Exception {
        mockMvc
            .perform(post("/api/v1/vehicles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"brand": "Fiat", "model": "Argo", "modelYear": 2023, "price": 80000,
                     "color": "Branco", "mileage": 1000, "status": "AVAILABLE", "descontoSecreto": 999}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("id que não é UUID devolve 400 com o nome do parâmetro")
    void rejectsMalformedId() throws Exception {
        mockMvc
            .perform(get("/api/v1/vehicles/{id}", "nao-e-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    @Test
    @DisplayName("recurso ausente vira 404 no formato ProblemDetail")
    void mapsNotFound() throws Exception {
        given(service.findById(any(UUID.class)))
            .willThrow(ResourceNotFoundException.of("Veículo", UUID.randomUUID()));

        mockMvc
            .perform(get("/api/v1/vehicles/{id}", UUID.randomUUID()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.type").value("https://crm.impar/errors/not-found"))
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
    }

    @Test
    @DisplayName("caminho inexistente devolve 404, não 500")
    void mapsUnknownRouteToNotFound() throws Exception {
        // Regressão: sem um handler para NoResourceFoundException, a exceção caía no catch-all
        // e um erro de digitação na URL virava 500.
        mockMvc
            .perform(get("/api/v1/veiculos"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
    }

    @Test
    @DisplayName("método não suportado devolve 405")
    void mapsMethodNotAllowed() throws Exception {
        mockMvc
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/v1/vehicles"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.title").value("Método não permitido"));
    }

    @Test
    @DisplayName("falha inesperada devolve 500 genérico com traceId e sem stack trace")
    void hidesInternalFailures() throws Exception {
        given(service.findById(any(UUID.class))).willThrow(new IllegalStateException("detalhe interno"));

        mockMvc
            .perform(get("/api/v1/vehicles/{id}", UUID.randomUUID()))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado. Informe o identificador abaixo ao suporte."))
            .andExpect(jsonPath("$.traceId").isNotEmpty())
            .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }
}
