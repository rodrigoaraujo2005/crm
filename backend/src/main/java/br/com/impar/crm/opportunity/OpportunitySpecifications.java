package br.com.impar.crm.opportunity;

import br.com.impar.crm.opportunity.dto.OpportunityFilter;
import jakarta.persistence.criteria.JoinType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Tradução dos filtros de oportunidades em predicados JPA (ADR-05). */
public final class OpportunitySpecifications {

    private OpportunitySpecifications() {}

    public static Specification<Opportunity> from(OpportunityFilter filter) {
        List<Specification<Opportunity>> predicates = new ArrayList<>();

        if (filter.q() != null && !filter.q().isBlank()) {
            String pattern = "%" + filter.q().trim().toLowerCase() + "%";
            predicates.add((root, query, cb) -> {
                var customer = root.join("customer", JoinType.LEFT);
                var vehicle = root.join("vehicle", JoinType.LEFT);
                return cb.or(
                    cb.like(cb.lower(customer.get("name")), pattern),
                    cb.like(cb.lower(vehicle.get("brand")), pattern),
                    cb.like(cb.lower(vehicle.get("model")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), pattern));
            });
        }
        if (filter.status() != null) {
            predicates.add((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.customerId() != null) {
            predicates.add((root, query, cb) -> cb.equal(root.get("customer").get("id"), filter.customerId()));
        }
        if (filter.vehicleId() != null) {
            predicates.add((root, query, cb) -> cb.equal(root.get("vehicle").get("id"), filter.vehicleId()));
        }
        if (filter.valueMin() != null) {
            predicates.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("proposedValue"), filter.valueMin()));
        }
        if (filter.valueMax() != null) {
            predicates.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("proposedValue"), filter.valueMax()));
        }

        return predicates.stream().reduce(Specification.unrestricted(), Specification::and);
    }
}
