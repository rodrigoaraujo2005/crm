package br.com.impar.crm.vehicle;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.support.PostgresIntegrationTest;
import br.com.impar.crm.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@PostgresIntegrationTest
// A API exige autenticação (P-01). Estes testes miram nas regras de negócio, então entram
// com um usuário já autenticado; quem cobre o 401 é o AuthApiIT.
@WithMockUser(username = "operador@impar.local")
@DisplayName("API de veículos (R1, R4)")
class VehicleApiIT {

    @Autowired MockMvc mockMvc;
    @Autowired TestData data;
    @Autowired VehicleRepository vehicleRepository;

    @BeforeEach
    void setUp() {
        data.clear();
    }

    @Test
    @DisplayName("cadastra um veículo e devolve 201 com Location")
    void createsVehicle() throws Exception {
        mockMvc
            .perform(post("/api/v1/vehicles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "brand": "  Volkswagen  ",
                      "model": "T-Cross Highline",
                      "modelYear": 2024,
                      "price": 139900.00,
                      "color": "Prata",
                      "mileage": 18500,
                      "status": "AVAILABLE"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").isNotEmpty())
            // o construtor compacto do DTO apara os espaços antes de persistir
            .andExpect(jsonPath("$.brand").value("Volkswagen"))
            .andExpect(jsonPath("$.status").value("AVAILABLE"))
            .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("rejeita campos obrigatórios ausentes ou inválidos com 400 e lista de erros")
    void rejectsInvalidPayload() throws Exception {
        mockMvc
            .perform(post("/api/v1/vehicles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "brand": "   ",
                      "model": "Onix",
                      "modelYear": 3000,
                      "price": -1,
                      "color": "Preto",
                      "mileage": -5,
                      "status": "AVAILABLE"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Dados inválidos"))
            .andExpect(jsonPath("$.instance").value("/api/v1/vehicles"))
            .andExpect(jsonPath("$.errors[?(@.field=='brand')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='modelYear')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='price')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='mileage')]").isNotEmpty());
    }

    @Test
    @DisplayName("rejeita status desconhecido sem vazar detalhe interno")
    void rejectsUnknownStatus() throws Exception {
        mockMvc
            .perform(post("/api/v1/vehicles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "brand": "Fiat", "model": "Argo", "modelYear": 2023, "price": 80000,
                      "color": "Branco", "mileage": 1000, "status": "INEXISTENTE"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Requisição malformada"))
            // o detalhe é a mensagem genérica: nem o valor rejeitado, nem o nome da classe do
            // enum, nem stack trace podem aparecer na resposta
            .andExpect(jsonPath("$.detail").value(
                "O corpo da requisição não pôde ser lido. Verifique o JSON enviado e os valores dos campos."))
            .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.containsString("VehicleStatus"))))
            .andExpect(jsonPath("$.stackTrace").doesNotExist())
            .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("filtra por busca livre, status e faixa de preço, combinando os critérios")
    void filtersVehicles() throws Exception {
        data.vehicle("Toyota", "Corolla XEi", 2023, "150000.00", VehicleStatus.AVAILABLE);
        data.vehicle("Toyota", "Corolla Cross", 2024, "210000.00", VehicleStatus.SOLD);
        data.vehicle("Honda", "Civic", 2022, "145000.00", VehicleStatus.AVAILABLE);

        mockMvc
            .perform(get("/api/v1/vehicles").param("q", "corolla"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc
            .perform(get("/api/v1/vehicles").param("q", "corolla").param("status", "AVAILABLE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].model").value("Corolla XEi"));

        mockMvc
            .perform(get("/api/v1/vehicles").param("priceMin", "146000").param("priceMax", "220000"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc
            .perform(get("/api/v1/vehicles").param("brand", "honda"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("pagina e ordena, devolvendo os metadados da página")
    void paginatesAndSorts() throws Exception {
        data.vehicle("Fiat", "Mobi", 2021, "60000.00", VehicleStatus.AVAILABLE);
        data.vehicle("Fiat", "Argo", 2022, "80000.00", VehicleStatus.AVAILABLE);
        data.vehicle("Fiat", "Pulse", 2023, "110000.00", VehicleStatus.AVAILABLE);

        mockMvc
            .perform(get("/api/v1/vehicles").param("size", "2").param("sort", "price,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].model").value("Mobi"))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.first").value(true))
            .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    @DisplayName("ordenação por campo inexistente vira 400, não 500")
    void rejectsUnknownSortProperty() throws Exception {
        mockMvc
            .perform(get("/api/v1/vehicles").param("sort", "campoQueNaoExiste,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Ordenação inválida"));
    }

    @Test
    @DisplayName("detalha, atualiza e exclui um veículo")
    void readsUpdatesAndDeletes() throws Exception {
        Vehicle vehicle = data.vehicle("Jeep", "Renegade", VehicleStatus.AVAILABLE);

        mockMvc
            .perform(get("/api/v1/vehicles/{id}", vehicle.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.model").value("Renegade"));

        mockMvc
            .perform(put("/api/v1/vehicles/{id}", vehicle.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "brand": "Jeep", "model": "Renegade Longitude", "modelYear": 2025,
                      "price": 165000.00, "color": "Cinza", "mileage": 100, "status": "RESERVED"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.model").value("Renegade Longitude"))
            .andExpect(jsonPath("$.status").value("RESERVED"));

        mockMvc
            .perform(delete("/api/v1/vehicles/{id}", vehicle.getId()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/vehicles/{id}", vehicle.getId())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("veículo inexistente devolve 404 com corpo ProblemDetail")
    void returnsNotFound() throws Exception {
        mockMvc
            .perform(get("/api/v1/vehicles/{id}", "00000000-0000-7000-8000-000000000000"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("P-07: exclusão é bloqueada quando há oportunidade vinculada")
    void blocksDeletionWhenLinkedToOpportunity() throws Exception {
        Vehicle vehicle = data.vehicle("Renault", "Kwid", VehicleStatus.AVAILABLE);
        Customer customer = data.customer("Marcos Lima");
        data.opportunity(customer, vehicle, OpportunityStatus.NEW_LEAD);

        mockMvc
            .perform(delete("/api/v1/vehicles/{id}", vehicle.getId()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Conflito"));

        // o veículo continua no banco: o 409 não pode ter apagado nada pela metade
        org.assertj.core.api.Assertions.assertThat(vehicleRepository.existsById(vehicle.getId())).isTrue();
    }
}
