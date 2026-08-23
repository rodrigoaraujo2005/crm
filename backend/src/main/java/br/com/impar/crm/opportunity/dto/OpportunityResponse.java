package br.com.impar.crm.opportunity.dto;

import br.com.impar.crm.customer.dto.CustomerResponse;
import br.com.impar.crm.opportunity.Opportunity;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.vehicle.dto.VehicleResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Representação de uma oportunidade devolvida pela API.
 *
 * <p>Cliente e veículo vêm embutidos como resumo para que a listagem seja exibível numa única
 * requisição — sem isso, cada linha da tabela exigiria duas chamadas extras do frontend.
 */
@Schema(name = "OportunidadeResponse", description = "Oportunidade de venda")
public record OpportunityResponse(
    UUID id,
    CustomerResponse.Summary customer,
    VehicleResponse.Summary vehicle,
    OpportunityStatus status,
    BigDecimal proposedValue,
    String notes,
    Instant createdAt,
    Instant updatedAt) {

    public static OpportunityResponse from(Opportunity opportunity) {
        return new OpportunityResponse(
            opportunity.getId(),
            CustomerResponse.Summary.from(opportunity.getCustomer()),
            VehicleResponse.Summary.from(opportunity.getVehicle()),
            opportunity.getStatus(),
            opportunity.getProposedValue(),
            opportunity.getNotes(),
            opportunity.getCreatedAt(),
            opportunity.getUpdatedAt());
    }
}
