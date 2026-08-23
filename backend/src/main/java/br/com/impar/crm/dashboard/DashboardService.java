package br.com.impar.crm.dashboard;

import br.com.impar.crm.customer.CustomerRepository;
import br.com.impar.crm.customer.MainInterest;
import br.com.impar.crm.customer.MainInterestCount;
import br.com.impar.crm.opportunity.OpportunityRepository;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.opportunity.OpportunityStatusCount;
import br.com.impar.crm.vehicle.VehicleRepository;
import br.com.impar.crm.vehicle.VehicleStatus;
import br.com.impar.crm.vehicle.VehicleStatusCount;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final OpportunityRepository opportunityRepository;

    public DashboardService(
        VehicleRepository vehicleRepository,
        CustomerRepository customerRepository,
        OpportunityRepository opportunityRepository) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.opportunityRepository = opportunityRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        Map<VehicleStatus, Long> vehiclesByStatus = toCompleteMap(
            VehicleStatus.class,
            vehicleRepository.countGroupedByStatus(),
            VehicleStatusCount::status,
            VehicleStatusCount::total);

        Map<OpportunityStatus, Long> opportunitiesByStatus = toCompleteMap(
            OpportunityStatus.class,
            opportunityRepository.countGroupedByStatus(),
            OpportunityStatusCount::status,
            OpportunityStatusCount::total);

        Map<MainInterest, Long> customersByMainInterest = toCompleteMap(
            MainInterest.class,
            customerRepository.countGroupedByMainInterest(),
            MainInterestCount::mainInterest,
            MainInterestCount::total);

        BigDecimal openPipelineValue =
            opportunityRepository.sumProposedValueByStatusIn(OpportunityStatus.OPEN);

        return new DashboardSummary(
            sum(vehiclesByStatus),
            sum(customersByMainInterest),
            sum(opportunitiesByStatus),
            vehiclesByStatus,
            opportunitiesByStatus,
            customersByMainInterest,
            openPipelineValue);
    }

    /**
     * Converte as linhas do {@code group by} num mapa que contém <em>todas</em> as constantes do
     * enum, preenchendo com zero as que não vieram do banco. Sem isso, um status sem nenhum registro
     * simplesmente sumiria do gráfico em vez de aparecer zerado.
     */
    private static <E extends Enum<E>, R> Map<E, Long> toCompleteMap(
        Class<E> enumType, List<R> rows, Function<R, E> keyOf, ToLongFunction<R> valueOf) {
        Map<E, Long> result = new EnumMap<>(enumType);
        for (E constant : enumType.getEnumConstants()) {
            result.put(constant, 0L);
        }
        for (R row : rows) {
            result.put(keyOf.apply(row), valueOf.applyAsLong(row));
        }
        return result;
    }

    /** Total derivado do próprio agrupamento — evita uma consulta {@code count(*)} extra por entidade. */
    private static long sum(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }
}
