package br.com.impar.crm.opportunity;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.support.PostgresIntegrationTest;
import br.com.impar.crm.support.TestData;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleRepository;
import br.com.impar.crm.vehicle.VehicleStatus;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cobertura das regras que ligam oportunidade e veículo — as premissas P-02 a P-07, que são
 * inferências documentadas e não vêm prontas do enunciado. É o ponto do sistema onde um erro passa
 * despercebido com mais facilidade, porque o efeito acontece numa entidade diferente da editada.
 */
@PostgresIntegrationTest
// A API exige autenticação (P-01). Estes testes miram nas regras de negócio, então entram
// com um usuário já autenticado; quem cobre o 401 é o AuthApiIT.
@WithMockUser(username = "operador@impar.local")
@DisplayName("Regras de oportunidade × veículo (R3, P-02 a P-07)")
class OpportunityRulesIT {

    @Autowired MockMvc mockMvc;
    @Autowired TestData data;
    @Autowired VehicleRepository vehicleRepository;
    @Autowired OpportunityRepository opportunityRepository;

    private Customer ana;
    private Customer bruno;
    private Vehicle corolla;

    @BeforeEach
    void setUp() {
        data.clear();
        ana = data.customer("Ana Souza");
        bruno = data.customer("Bruno Dias");
        corolla = data.vehicle("Toyota", "Corolla", VehicleStatus.AVAILABLE);
    }

    private VehicleStatus statusOf(Vehicle vehicle) {
        return vehicleRepository.findById(vehicle.getId()).orElseThrow().getStatus();
    }

    private OpportunityStatus statusOf(UUID opportunityId) {
        return opportunityRepository.findById(opportunityId).orElseThrow().getStatus();
    }

    private String body(Customer customer, Vehicle vehicle, OpportunityStatus status) {
        return """
            {"customerId": "%s", "vehicleId": "%s", "status": "%s", "proposedValue": 130000.00,
             "notes": "negociação de teste"}
            """.formatted(customer.getId(), vehicle.getId(), status);
    }

    @Test
    @DisplayName("P-02: o mesmo veículo aceita várias oportunidades abertas em paralelo")
    void allowsCompetingOpportunities() throws Exception {
        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, corolla, OpportunityStatus.NEW_LEAD)))
            .andExpect(status().isCreated());

        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content(body(bruno, corolla, OpportunityStatus.NEW_LEAD)))
            .andExpect(status().isCreated());

        assertThat(opportunityRepository.findByVehicleId(corolla.getId())).hasSize(2);
    }

    @Test
    @DisplayName("P-05: negociação em andamento reserva o veículo disponível")
    void negotiationReservesVehicle() throws Exception {
        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, corolla, OpportunityStatus.IN_NEGOTIATION)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.vehicle.status").value("RESERVED"));

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    @DisplayName("P-05: lead novo, sozinho, não reserva o veículo")
    void newLeadDoesNotReserve() throws Exception {
        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, corolla, OpportunityStatus.NEW_LEAD)))
            .andExpect(status().isCreated());

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    @DisplayName("P-04: ao vender, o veículo vira SOLD e as concorrentes abertas viram LOST")
    void winningClosesCompetitors() throws Exception {
        var loser = data.opportunity(bruno, corolla, OpportunityStatus.PROPOSAL_SENT);
        var winner = data.opportunity(ana, corolla, OpportunityStatus.IN_NEGOTIATION);

        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", winner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "SOLD"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SOLD"))
            .andExpect(jsonPath("$.vehicle.status").value("SOLD"));

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.SOLD);
        assertThat(statusOf(loser.getId())).isEqualTo(OpportunityStatus.LOST);
        assertThat(statusOf(winner.getId())).isEqualTo(OpportunityStatus.SOLD);
    }

    @Test
    @DisplayName("P-04: uma oportunidade já perdida não é tocada quando outra vence")
    void doesNotResurrectLostOpportunities() throws Exception {
        var alreadyLost = data.opportunity(bruno, corolla, OpportunityStatus.LOST);
        var winner = data.opportunity(ana, corolla, OpportunityStatus.PROPOSAL_SENT);

        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", winner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "SOLD"}
                    """))
            .andExpect(status().isOk());

        assertThat(statusOf(alreadyLost.getId())).isEqualTo(OpportunityStatus.LOST);
    }

    @Test
    @DisplayName("P-03: veículo vendido não aceita nova oportunidade")
    void rejectsOpportunityForSoldVehicle() throws Exception {
        Vehicle sold = data.vehicle("Honda", "HR-V", VehicleStatus.SOLD);

        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, sold, OpportunityStatus.NEW_LEAD)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Conflito"));

        assertThat(opportunityRepository.findByVehicleId(sold.getId())).isEmpty();
    }

    @Test
    @DisplayName("P-06: perder a última negociação ativa devolve o veículo para disponível")
    void losingLastActiveOpportunityFreesVehicle() throws Exception {
        var opportunity = data.opportunity(ana, corolla, OpportunityStatus.IN_NEGOTIATION);
        // efetiva a reserva
        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "PROPOSAL_SENT"}
                    """))
            .andExpect(status().isOk());
        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.RESERVED);

        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "LOST"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.vehicle.status").value("AVAILABLE"));

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    @DisplayName("P-06: o veículo segue reservado enquanto restar outra negociação ativa")
    void keepsReservedWhileAnotherNegotiationLives() throws Exception {
        var first = data.opportunity(ana, corolla, OpportunityStatus.IN_NEGOTIATION);
        data.opportunity(bruno, corolla, OpportunityStatus.PROPOSAL_SENT);

        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", first.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "LOST"}
                    """))
            .andExpect(status().isOk());

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    @DisplayName("excluir a oportunidade recalcula o status do veículo")
    void deletingOpportunityRecalculatesVehicle() throws Exception {
        var opportunity = data.opportunity(ana, corolla, OpportunityStatus.IN_NEGOTIATION);
        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "IN_NEGOTIATION"}
                    """))
            .andExpect(status().isOk());
        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.RESERVED);

        mockMvc
            .perform(delete("/api/v1/opportunities/{id}", opportunity.getId()))
            .andExpect(status().isNoContent());

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    @DisplayName("mover a oportunidade para outro veículo libera o veículo anterior")
    void movingOpportunityFreesPreviousVehicle() throws Exception {
        Vehicle civic = data.vehicle("Honda", "Civic", VehicleStatus.AVAILABLE);
        var opportunity = data.opportunity(ana, corolla, OpportunityStatus.IN_NEGOTIATION);
        mockMvc
            .perform(patch("/api/v1/opportunities/{id}/status", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "IN_NEGOTIATION"}
                    """))
            .andExpect(status().isOk());
        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.RESERVED);

        mockMvc
            .perform(put("/api/v1/opportunities/{id}", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, civic, OpportunityStatus.IN_NEGOTIATION)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.vehicle.id").value(civic.getId().toString()));

        assertThat(statusOf(corolla)).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(statusOf(civic)).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    @DisplayName("P-03 na edição: apontar para outro veículo já vendido devolve 409")
    void rejectsMovingToSoldVehicle() throws Exception {
        Vehicle sold = data.vehicle("Honda", "HR-V", VehicleStatus.SOLD);
        var opportunity = data.opportunity(ana, corolla, OpportunityStatus.NEW_LEAD);

        mockMvc
            .perform(put("/api/v1/opportunities/{id}", opportunity.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(ana, sold, OpportunityStatus.NEW_LEAD)))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("cliente ou veículo inexistente na criação devolve 404")
    void rejectsUnknownReferences() throws Exception {
        String missing = "00000000-0000-7000-8000-000000000000";

        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": "%s", "vehicleId": "%s", "status": "NEW_LEAD", "proposedValue": 1000}
                    """.formatted(missing, corolla.getId())))
            .andExpect(status().isNotFound());

        mockMvc
            .perform(post("/api/v1/opportunities").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": "%s", "vehicleId": "%s", "status": "NEW_LEAD", "proposedValue": 1000}
                    """.formatted(ana.getId(), missing)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("a listagem traz cliente e veículo embutidos e filtra por estágio e por cliente")
    void listsWithEmbeddedSummariesAndFilters() throws Exception {
        data.opportunity(ana, corolla, OpportunityStatus.NEW_LEAD);
        Vehicle civic = data.vehicle("Honda", "Civic", VehicleStatus.AVAILABLE);
        data.opportunity(bruno, civic, OpportunityStatus.PROPOSAL_SENT);

        mockMvc
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/v1/opportunities").param("status", "NEW_LEAD"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].customer.name").value("Ana Souza"))
            .andExpect(jsonPath("$.content[0].vehicle.model").value("Corolla"));

        mockMvc
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/v1/opportunities").param("customerId", bruno.getId().toString()))
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/v1/opportunities").param("q", "civic"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }
}
