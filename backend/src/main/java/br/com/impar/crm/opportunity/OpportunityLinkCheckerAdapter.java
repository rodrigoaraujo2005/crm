package br.com.impar.crm.opportunity;

import br.com.impar.crm.shared.domain.OpportunityLinkChecker;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação de {@link OpportunityLinkChecker}. Fica neste pacote — e não em {@code shared} —
 * para que veículo e cliente dependam apenas da interface, sem enxergar o repositório de
 * oportunidades.
 */
@Component
class OpportunityLinkCheckerAdapter implements OpportunityLinkChecker {

    private final OpportunityRepository repository;

    OpportunityLinkCheckerAdapter(OpportunityRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsForVehicle(UUID vehicleId) {
        return repository.existsByVehicleId(vehicleId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsForCustomer(UUID customerId) {
        return repository.existsByCustomerId(customerId);
    }
}
