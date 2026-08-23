package br.com.impar.crm.dashboard;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.customer.MainInterest;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.support.PostgresIntegrationTest;
import br.com.impar.crm.support.TestData;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@PostgresIntegrationTest
// A API exige autenticação (P-01). Estes testes miram nas regras de negócio, então entram
// com um usuário já autenticado; quem cobre o 401 é o AuthApiIT.
@WithMockUser(username = "operador@impar.local")
@DisplayName("Dashboard (R7 — indicadores da tela inicial)")
class DashboardApiIT {

    @Autowired MockMvc mockMvc;
    @Autowired TestData data;

    @BeforeEach
    void setUp() {
        data.clear();
    }

    @Test
    @DisplayName("com a base vazia, devolve zeros em todas as chaves do enum")
    void returnsZeroedBuckets() throws Exception {
        mockMvc
            .perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalVehicles").value(0))
            .andExpect(jsonPath("$.totalCustomers").value(0))
            .andExpect(jsonPath("$.totalOpportunities").value(0))
            // um status sem registro precisa aparecer zerado, não sumir do gráfico
            .andExpect(jsonPath("$.vehiclesByStatus.AVAILABLE").value(0))
            .andExpect(jsonPath("$.vehiclesByStatus.RESERVED").value(0))
            .andExpect(jsonPath("$.vehiclesByStatus.SOLD").value(0))
            .andExpect(jsonPath("$.opportunitiesByStatus.NEW_LEAD").value(0))
            .andExpect(jsonPath("$.opportunitiesByStatus.LOST").value(0))
            .andExpect(jsonPath("$.customersByMainInterest.SUV").value(0))
            .andExpect(jsonPath("$.openPipelineValue").value(0));
    }

    @Test
    @DisplayName("agrega totais, distribuições por status e valor do funil em aberto")
    void aggregatesCounts() throws Exception {
        Customer ana = data.customer("Ana Souza", "ana@example.com", "11988887777", MainInterest.SUV);
        Customer bruno = data.customer("Bruno Dias", "bruno@example.com", "11977776666", MainInterest.SUV);
        data.customer("Carla Nunes", "carla@example.com", "11966665555", MainInterest.SEDAN);

        Vehicle corolla = data.vehicle("Toyota", "Corolla", VehicleStatus.AVAILABLE);
        Vehicle civic = data.vehicle("Honda", "Civic", VehicleStatus.AVAILABLE);
        data.vehicle("Fiat", "Argo", VehicleStatus.AVAILABLE);

        // NEW_LEAD e PROPOSAL_SENT estão em aberto; LOST não entra na soma do funil.
        data.opportunity(ana, corolla, OpportunityStatus.NEW_LEAD);
        data.opportunity(bruno, civic, OpportunityStatus.PROPOSAL_SENT);
        data.opportunity(ana, civic, OpportunityStatus.LOST);

        mockMvc
            .perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalVehicles").value(3))
            .andExpect(jsonPath("$.totalCustomers").value(3))
            .andExpect(jsonPath("$.totalOpportunities").value(3))
            .andExpect(jsonPath("$.opportunitiesByStatus.NEW_LEAD").value(1))
            .andExpect(jsonPath("$.opportunitiesByStatus.PROPOSAL_SENT").value(1))
            .andExpect(jsonPath("$.opportunitiesByStatus.LOST").value(1))
            .andExpect(jsonPath("$.opportunitiesByStatus.SOLD").value(0))
            .andExpect(jsonPath("$.customersByMainInterest.SUV").value(2))
            .andExpect(jsonPath("$.customersByMainInterest.SEDAN").value(1))
            // 100000 (NEW_LEAD) + 100000 (PROPOSAL_SENT), sem o LOST
            .andExpect(jsonPath("$.openPipelineValue").value(200000.00));
    }
}
