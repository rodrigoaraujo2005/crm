package br.com.impar.crm.customer;

import br.com.impar.crm.customer.dto.CustomerFilter;
import br.com.impar.crm.customer.dto.CustomerRequest;
import br.com.impar.crm.customer.dto.CustomerResponse;
import br.com.impar.crm.shared.domain.OpportunityLinkChecker;
import br.com.impar.crm.shared.exception.BusinessConflictException;
import br.com.impar.crm.shared.exception.ResourceNotFoundException;
import br.com.impar.crm.shared.web.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final OpportunityLinkChecker linkChecker;

    public CustomerService(CustomerRepository repository, OpportunityLinkChecker linkChecker) {
        this.repository = repository;
        this.linkChecker = linkChecker;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> search(CustomerFilter filter, Pageable pageable) {
        Page<Customer> page = repository.findAll(CustomerSpecifications.from(filter), pageable);
        return PageResponse.from(page, CustomerResponse::from);
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(UUID id) {
        return CustomerResponse.from(getOrThrow(id));
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        requireEmailAvailable(request.email(), null);
        Customer customer = new Customer(
            request.name(), request.email(), request.phone(), request.mainInterest());
        return CustomerResponse.from(repository.save(customer));
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest request) {
        Customer customer = getOrThrow(id);
        requireEmailAvailable(request.email(), id);
        customer.setName(request.name());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());
        customer.setMainInterest(request.mainInterest());
        return CustomerResponse.from(customer);
    }

    /**
     * Exclui o cliente. Bloqueia quando existem oportunidades vinculadas (P-07), preservando o
     * histórico de negociações.
     */
    @Transactional
    public void delete(UUID id) {
        Customer customer = getOrThrow(id);
        if (linkChecker.existsForCustomer(id)) {
            throw new BusinessConflictException(
                "Não é possível excluir um cliente com oportunidades vinculadas. "
                    + "Exclua ou reatribua as oportunidades antes.");
        }
        repository.delete(customer);
    }

    /** Acesso interno à entidade gerenciada, usado pelo módulo de oportunidades. */
    @Transactional(readOnly = true)
    public Customer getOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Cliente", id));
    }

    /**
     * Garante a unicidade de e-mail (P-09) antes de tocar o banco, para devolver uma mensagem útil
     * em vez de deixar a violação do índice único virar um 409 genérico.
     *
     * @param currentId id do cliente sendo editado, ou {@code null} numa criação
     */
    private void requireEmailAvailable(String email, UUID currentId) {
        repository.findByEmailIgnoringCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new BusinessConflictException("Já existe um cliente cadastrado com este e-mail.");
            }
        });
    }
}
