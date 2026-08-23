package br.com.impar.crm.customer;

import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.support.PostgresIntegrationTest;
import br.com.impar.crm.support.TestData;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleStatus;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@PostgresIntegrationTest
// A API exige autenticação (P-01). Estes testes miram nas regras de negócio, então entram
// com um usuário já autenticado; quem cobre o 401 é o AuthApiIT.
@WithMockUser(username = "operador@impar.local")
@DisplayName("API de clientes (R2, R4)")
class CustomerApiIT {

    @Autowired MockMvc mockMvc;
    @Autowired TestData data;

    @BeforeEach
    void setUp() {
        data.clear();
    }

    @Test
    @DisplayName("P-13: aceita telefone com máscara e persiste apenas os dígitos")
    void normalizesPhoneAndEmail() throws Exception {
        mockMvc
            .perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Ana Beatriz Souza",
                      "email": "Ana.Souza@Example.COM",
                      "phone": "(11) 98888-7777",
                      "mainInterest": "SUV"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.phone").value("11988887777"))
            .andExpect(jsonPath("$.email").value("ana.souza@example.com"));
    }

    @Test
    @DisplayName("rejeita e-mail inválido e telefone com quantidade errada de dígitos")
    void rejectsInvalidContact() throws Exception {
        mockMvc
            .perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Jo", "email": "nao-e-email", "phone": "123", "mainInterest": "HATCH"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[?(@.field=='name')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='email')]").isNotEmpty())
            .andExpect(jsonPath("$.errors[?(@.field=='phone')]").isNotEmpty());
    }

    @Test
    @DisplayName("P-09: e-mail duplicado devolve 409, ignorando maiúsculas")
    void rejectsDuplicateEmail() throws Exception {
        data.customer("Ana Souza", "ana@example.com", "11988887777", MainInterest.SUV);

        mockMvc
            .perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Outra Ana", "email": "ANA@EXAMPLE.COM", "phone": "11977776666",
                     "mainInterest": "SEDAN"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Conflito"));
    }

    @Test
    @DisplayName("editar o cliente mantendo o próprio e-mail não dispara conflito")
    void allowsKeepingOwnEmailOnUpdate() throws Exception {
        Customer customer = data.customer("Ana Souza", "ana@example.com", "11988887777", MainInterest.SUV);

        mockMvc
            .perform(put("/api/v1/customers/{id}", customer.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Ana Beatriz Souza", "email": "ana@example.com", "phone": "11955554444",
                     "mainInterest": "NEW_CAR"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Ana Beatriz Souza"))
            .andExpect(jsonPath("$.mainInterest").value("NEW_CAR"));
    }

    @Test
    @DisplayName("busca livre alcança nome, e-mail e telefone, mesmo digitado com máscara")
    void searchesAcrossFields() throws Exception {
        data.customer("Ana Souza", "ana@example.com", "11988887777", MainInterest.SUV);
        data.customer("Bruno Dias", "bruno@outro.com", "21977776666", MainInterest.HATCH);

        mockMvc
            .perform(get("/api/v1/customers").param("q", "ana"))
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc
            .perform(get("/api/v1/customers").param("q", "outro.com"))
            .andExpect(jsonPath("$.totalElements").value(1));

        // o termo vem com máscara; a busca normaliza para dígitos antes de comparar
        mockMvc
            .perform(get("/api/v1/customers").param("q", "(21) 97777"))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].name").value("Bruno Dias"));

        mockMvc
            .perform(get("/api/v1/customers").param("mainInterest", "HATCH"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("P-07: exclusão é bloqueada quando há oportunidade vinculada")
    void blocksDeletionWhenLinkedToOpportunity() throws Exception {
        Customer customer = data.customer("Carla Nunes");
        Vehicle vehicle = data.vehicle("Hyundai", "Creta", VehicleStatus.AVAILABLE);
        data.opportunity(customer, vehicle, OpportunityStatus.NEW_LEAD);

        mockMvc
            .perform(delete("/api/v1/customers/{id}", customer.getId()))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("cliente sem vínculo é excluído normalmente")
    void deletesUnlinkedCustomer() throws Exception {
        Customer customer = data.customer("Diego Alves");

        mockMvc.perform(delete("/api/v1/customers/{id}", customer.getId())).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/customers/{id}", customer.getId())).andExpect(status().isNotFound());
    }
}
