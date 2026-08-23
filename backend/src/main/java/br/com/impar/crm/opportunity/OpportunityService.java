package br.com.impar.crm.opportunity;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.customer.CustomerService;
import br.com.impar.crm.opportunity.dto.OpportunityFilter;
import br.com.impar.crm.opportunity.dto.OpportunityRequest;
import br.com.impar.crm.opportunity.dto.OpportunityResponse;
import br.com.impar.crm.shared.exception.BusinessConflictException;
import br.com.impar.crm.shared.exception.ResourceNotFoundException;
import br.com.impar.crm.shared.web.PageResponse;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleService;
import br.com.impar.crm.vehicle.VehicleStatus;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da gestão de oportunidades.
 *
 * <p>Este serviço é o dono do status do veículo enquanto houver oportunidades: toda operação que
 * altere o conjunto de negociações de um veículo termina em {@link #syncVehicleStatus(Vehicle)},
 * que <em>deriva</em> o status a partir das oportunidades em vez de confiar em atualizações
 * pontuais. Derivar em vez de acumular deixa a regra idempotente — reexecutar não corrompe nada —
 * e impossibilita que veículo e oportunidade divirjam.
 *
 * <p>Regras implementadas: P-02 a P-07 (ver {@code docs/06-premissas-e-decisoes.md}).
 *
 * <p><strong>Efeito conhecido:</strong> como o status é derivado, um status de veículo definido
 * manualmente é sobrescrito na próxima alteração de uma oportunidade daquele veículo. Para
 * veículos sem oportunidade nenhuma, o valor manual é preservado.
 */
@Service
public class OpportunityService {

    private final OpportunityRepository repository;
    private final CustomerService customerService;
    private final VehicleService vehicleService;

    public OpportunityService(
        OpportunityRepository repository, CustomerService customerService, VehicleService vehicleService) {
        this.repository = repository;
        this.customerService = customerService;
        this.vehicleService = vehicleService;
    }

    @Transactional(readOnly = true)
    public PageResponse<OpportunityResponse> search(OpportunityFilter filter, Pageable pageable) {
        Page<Opportunity> page = repository.findAll(OpportunitySpecifications.from(filter), pageable);
        return PageResponse.from(page, OpportunityResponse::from);
    }

    @Transactional(readOnly = true)
    public OpportunityResponse findById(UUID id) {
        return OpportunityResponse.from(getOrThrow(id));
    }

    @Transactional
    public OpportunityResponse create(OpportunityRequest request) {
        Customer customer = customerService.getOrThrow(request.customerId());
        Vehicle vehicle = vehicleService.getOrThrow(request.vehicleId());

        // P-03: não se abre negociação sobre veículo já vendido.
        if (vehicle.getStatus() == VehicleStatus.SOLD) {
            throw new BusinessConflictException(
                "O veículo já foi vendido e não aceita novas oportunidades.");
        }

        Opportunity opportunity = repository.save(new Opportunity(
            customer, vehicle, request.status(), request.proposedValue(), request.notes()));

        applyStatusEffects(opportunity);
        return OpportunityResponse.from(opportunity);
    }

    @Transactional
    public OpportunityResponse update(UUID id, OpportunityRequest request) {
        Opportunity opportunity = getOrThrow(id);
        Vehicle previousVehicle = opportunity.getVehicle();

        Customer customer = customerService.getOrThrow(request.customerId());
        Vehicle vehicle = vehicleService.getOrThrow(request.vehicleId());

        boolean vehicleChanged = !Objects.equals(previousVehicle.getId(), vehicle.getId());
        // P-03 na edição: só barra ao apontar para OUTRO veículo já vendido. Manter o mesmo veículo
        // é legítimo — pode ser justamente a oportunidade que o vendeu.
        if (vehicleChanged && vehicle.getStatus() == VehicleStatus.SOLD) {
            throw new BusinessConflictException(
                "O veículo já foi vendido e não aceita novas oportunidades.");
        }

        opportunity.setCustomer(customer);
        opportunity.setVehicle(vehicle);
        opportunity.setStatus(request.status());
        opportunity.setProposedValue(request.proposedValue());
        opportunity.setNotes(request.notes());

        applyStatusEffects(opportunity);
        if (vehicleChanged) {
            // O veículo antigo pode ter perdido sua única negociação ativa.
            syncVehicleStatus(previousVehicle);
        }
        return OpportunityResponse.from(opportunity);
    }

    @Transactional
    public OpportunityResponse changeStatus(UUID id, OpportunityStatus status) {
        Opportunity opportunity = getOrThrow(id);
        opportunity.setStatus(status);
        applyStatusEffects(opportunity);
        return OpportunityResponse.from(opportunity);
    }

    @Transactional
    public void delete(UUID id) {
        Opportunity opportunity = getOrThrow(id);
        Vehicle vehicle = opportunity.getVehicle();
        repository.delete(opportunity);
        syncVehicleStatus(vehicle);
    }

    // --- regras ------------------------------------------------------------

    /**
     * Propaga as consequências do status atual da oportunidade: encerra as concorrentes quando esta
     * foi vendida (P-04) e recalcula o status do veículo (P-04 a P-06).
     */
    private void applyStatusEffects(Opportunity opportunity) {
        if (opportunity.getStatus() == OpportunityStatus.SOLD) {
            closeCompetingOpportunities(opportunity);
        }
        syncVehicleStatus(opportunity.getVehicle());
    }

    /**
     * P-04: vendido o veículo, as demais negociações abertas sobre ele estão perdidas. Fechá-las
     * aqui, na mesma transação, evita que o funil mostre negociações vivas para um carro que já
     * saiu do estoque.
     */
    private void closeCompetingOpportunities(Opportunity winner) {
        repository.findByVehicleId(winner.getVehicle().getId()).stream()
            .filter(other -> !Objects.equals(other.getId(), winner.getId()))
            .filter(other -> other.getStatus().isOpen())
            .forEach(other -> other.setStatus(OpportunityStatus.LOST));
    }

    /**
     * Deriva o status do veículo a partir das suas oportunidades:
     *
     * <ul>
     *   <li>alguma vendida → {@code SOLD};
     *   <li>alguma em negociação ou com proposta enviada → {@code RESERVED} (P-05);
     *   <li>nenhuma das duas → {@code AVAILABLE} (P-06).
     * </ul>
     *
     * <p>A consulta força o flush das alterações pendentes, então o cálculo enxerga o estado já
     * atualizado nesta transação.
     */
    private void syncVehicleStatus(Vehicle vehicle) {
        List<Opportunity> opportunities = repository.findByVehicleId(vehicle.getId());

        boolean sold = opportunities.stream()
            .anyMatch(opportunity -> opportunity.getStatus() == OpportunityStatus.SOLD);
        boolean reserved = opportunities.stream()
            .anyMatch(opportunity -> opportunity.getStatus().reservesVehicle());

        vehicle.setStatus(sold ? VehicleStatus.SOLD : reserved ? VehicleStatus.RESERVED : VehicleStatus.AVAILABLE);
    }

    private Opportunity getOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Oportunidade", id));
    }
}
