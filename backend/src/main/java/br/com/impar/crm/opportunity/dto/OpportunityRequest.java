package br.com.impar.crm.opportunity.dto;

import br.com.impar.crm.opportunity.OpportunityStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

/** Dados de entrada para criar ou atualizar uma oportunidade de venda. */
@Schema(name = "OportunidadeRequest", description = "Dados para cadastro ou edição de uma oportunidade")
public record OpportunityRequest(
    @Schema(description = "Cliente da negociação") @NotNull(message = "é obrigatório") UUID customerId,
    @Schema(description = "Veículo negociado") @NotNull(message = "é obrigatório") UUID vehicleId,
    @Schema(description = "Estágio da negociação", example = "IN_NEGOTIATION")
        @NotNull(message = "é obrigatório")
        OpportunityStatus status,
    @Schema(description = "Valor proposto em reais", example = "125000.00")
        @NotNull(message = "é obrigatório")
        @PositiveOrZero(message = "não pode ser negativo")
        @DecimalMax(value = "9999999999.99", message = "excede o valor máximo permitido")
        BigDecimal proposedValue,
    @Schema(description = "Observações da negociação")
        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String notes) {

    public OpportunityRequest {
        // Observação em branco é ausência de observação — evita gravar "" ou "   " no banco.
        notes = (notes == null || notes.isBlank()) ? null : notes.trim();
    }
}
