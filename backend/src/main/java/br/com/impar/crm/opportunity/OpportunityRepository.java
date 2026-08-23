package br.com.impar.crm.opportunity;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OpportunityRepository
    extends JpaRepository<Opportunity, UUID>, JpaSpecificationExecutor<Opportunity> {

    /**
     * Carrega cliente e veículo junto com a página de oportunidades. Sem isso, cada linha da
     * listagem dispararia duas consultas extras ao serializar os resumos embutidos (N+1).
     */
    @Override
    @EntityGraph(attributePaths = {"customer", "vehicle"})
    Page<Opportunity> findAll(Specification<Opportunity> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"customer", "vehicle"})
    Optional<Opportunity> findById(UUID id);

    boolean existsByVehicleId(UUID vehicleId);

    boolean existsByCustomerId(UUID customerId);

    List<Opportunity> findByVehicleId(UUID vehicleId);

    /** Contagem por estágio em uma única consulta agregada, para o dashboard. */
    @Query("""
        select new br.com.impar.crm.opportunity.OpportunityStatusCount(o.status, count(o))
        from Opportunity o
        group by o.status
        """)
    List<OpportunityStatusCount> countGroupedByStatus();

    /**
     * Soma dos valores propostos nas negociações em aberto. O {@code coalesce} garante zero em vez
     * de {@code null} quando não há nenhuma — o dashboard nunca precisa tratar ausência.
     */
    @Query("select coalesce(sum(o.proposedValue), 0) from Opportunity o where o.status in :statuses")
    BigDecimal sumProposedValueByStatusIn(@Param("statuses") Collection<OpportunityStatus> statuses);
}
