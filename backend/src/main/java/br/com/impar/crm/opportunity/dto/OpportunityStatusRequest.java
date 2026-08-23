package br.com.impar.crm.opportunity.dto;

import br.com.impar.crm.opportunity.OpportunityStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Corpo do atalho de mudança de estágio, usado pela listagem e pelo quadro de oportunidades. */
@Schema(name = "OportunidadeStatusRequest", description = "Novo estágio da negociação")
public record OpportunityStatusRequest(
    @Schema(description = "Estágio da negociação", example = "PROPOSAL_SENT")
        @NotNull(message = "é obrigatório")
        OpportunityStatus status) {}
