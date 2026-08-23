package br.com.impar.crm.opportunity.dto;

import br.com.impar.crm.opportunity.OpportunityStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

/** Filtros opcionais e combináveis da consulta de oportunidades. */
@Schema(name = "OportunidadeFiltro", description = "Filtros opcionais da consulta de oportunidades")
public record OpportunityFilter(
    @Schema(description = "Busca livre no nome do cliente, na marca/modelo do veículo e nas observações")
        @Size(max = 160, message = "deve ter no máximo 160 caracteres")
        String q,
    @Schema(description = "Estágio da negociação") OpportunityStatus status,
    @Schema(description = "Cliente da negociação") UUID customerId,
    @Schema(description = "Veículo negociado") UUID vehicleId,
    @Schema(description = "Valor proposto mínimo") @PositiveOrZero(message = "não pode ser negativo")
        BigDecimal valueMin,
    @Schema(description = "Valor proposto máximo") @PositiveOrZero(message = "não pode ser negativo")
        BigDecimal valueMax) {}
