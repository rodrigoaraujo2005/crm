package br.com.impar.crm.vehicle;

import br.com.impar.crm.shared.domain.OpportunityLinkChecker;
import br.com.impar.crm.shared.exception.BusinessConflictException;
import br.com.impar.crm.shared.exception.ResourceNotFoundException;
import br.com.impar.crm.shared.web.PageResponse;
import br.com.impar.crm.vehicle.dto.VehicleFilter;
import br.com.impar.crm.vehicle.dto.VehicleRequest;
import br.com.impar.crm.vehicle.dto.VehicleResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {

    private final VehicleRepository repository;
    private final OpportunityLinkChecker linkChecker;

    public VehicleService(VehicleRepository repository, OpportunityLinkChecker linkChecker) {
        this.repository = repository;
        this.linkChecker = linkChecker;
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> search(VehicleFilter filter, Pageable pageable) {
        Page<Vehicle> page = repository.findAll(VehicleSpecifications.from(filter), pageable);
        return PageResponse.from(page, VehicleResponse::from);
    }

    @Transactional(readOnly = true)
    public VehicleResponse findById(UUID id) {
        return VehicleResponse.from(getOrThrow(id));
    }

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        Vehicle vehicle = new Vehicle(
            request.brand(),
            request.model(),
            request.modelYear(),
            request.price(),
            request.color(),
            request.mileage(),
            request.status());
        return VehicleResponse.from(repository.save(vehicle));
    }

    @Transactional
    public VehicleResponse update(UUID id, VehicleRequest request) {
        Vehicle vehicle = getOrThrow(id);
        vehicle.setBrand(request.brand());
        vehicle.setModel(request.model());
        vehicle.setModelYear(request.modelYear());
        vehicle.setPrice(request.price());
        vehicle.setColor(request.color());
        vehicle.setMileage(request.mileage());
        vehicle.setStatus(request.status());
        return VehicleResponse.from(vehicle);
    }

    /**
     * Exclui o veículo. Bloqueia quando existem oportunidades vinculadas (P-07): apagar em cascata
     * eliminaria o histórico comercial em silêncio.
     */
    @Transactional
    public void delete(UUID id) {
        Vehicle vehicle = getOrThrow(id);
        if (linkChecker.existsForVehicle(id)) {
            throw new BusinessConflictException(
                "Não é possível excluir um veículo com oportunidades vinculadas. "
                    + "Exclua ou reatribua as oportunidades antes.");
        }
        repository.delete(vehicle);
    }

    /** Acesso interno à entidade gerenciada, usado pelo módulo de oportunidades. */
    @Transactional(readOnly = true)
    public Vehicle getOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Veículo", id));
    }
}
