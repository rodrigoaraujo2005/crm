package br.com.impar.crm.dashboard;

import br.com.impar.crm.customer.MainInterest;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.vehicle.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Indicadores da tela inicial, entregues numa única resposta.
 *
 * <p>Os mapas por status trazem <strong>todas</strong> as chaves do enum, inclusive as zeradas, para
 * que o gráfico do frontend não precise conhecer a lista de status nem lidar com buracos.
 */
@Schema(name = "DashboardResumo", description = "Indicadores gerais do CRM")
public record DashboardSummary(
    @Schema(description = "Total de veículos cadastrados", example = "42") long totalVehicles,
    @Schema(description = "Total de clientes cadastrados", example = "30") long totalCustomers,
    @Schema(description = "Total de oportunidades cadastradas", example = "57") long totalOpportunities,
    @Schema(description = "Quantidade de veículos por situação") Map<VehicleStatus, Long> vehiclesByStatus,
    @Schema(description = "Quantidade de oportunidades por estágio")
        Map<OpportunityStatus, Long> opportunitiesByStatus,
    @Schema(description = "Quantidade de clientes por interesse principal")
        Map<MainInterest, Long> customersByMainInterest,
    @Schema(description = "Soma dos valores propostos nas negociações em aberto", example = "1875000.00")
        BigDecimal openPipelineValue) {}
