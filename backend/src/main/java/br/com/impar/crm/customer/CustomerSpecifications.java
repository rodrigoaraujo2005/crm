package br.com.impar.crm.customer;

import br.com.impar.crm.customer.dto.CustomerFilter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Tradução dos filtros de clientes em predicados JPA (ADR-05). */
public final class CustomerSpecifications {

    private CustomerSpecifications() {}

    public static Specification<Customer> from(CustomerFilter filter) {
        List<Specification<Customer>> predicates = new ArrayList<>();

        if (filter.q() != null && !filter.q().isBlank()) {
            String term = filter.q().trim().toLowerCase();
            String pattern = "%" + term + "%";
            // O telefone é gravado só com dígitos, então a busca por telefone também é normalizada:
            // digitar "(11) 98888" precisa encontrar "11988887777".
            String digitsOnly = term.replaceAll("\\D", "");
            String phonePattern = digitsOnly.isEmpty() ? null : "%" + digitsOnly + "%";

            predicates.add((root, query, cb) -> {
                var byName = cb.like(cb.lower(root.get("name")), pattern);
                var byEmail = cb.like(cb.lower(root.get("email")), pattern);
                if (phonePattern == null) {
                    return cb.or(byName, byEmail);
                }
                return cb.or(byName, byEmail, cb.like(root.get("phone"), phonePattern));
            });
        }
        if (filter.mainInterest() != null) {
            predicates.add((root, query, cb) -> cb.equal(root.get("mainInterest"), filter.mainInterest()));
        }

        return predicates.stream().reduce(Specification.unrestricted(), Specification::and);
    }
}
