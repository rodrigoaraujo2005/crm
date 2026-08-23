package br.com.impar.crm.vehicle;

import br.com.impar.crm.vehicle.dto.VehicleFilter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Tradução dos filtros de consulta em predicados JPA.
 *
 * <p>Usar {@link Specification} em vez de montar JPQL por concatenação mantém tudo parametrizado —
 * não há superfície para injeção de SQL — e permite combinar filtros opcionais sem criar um método
 * de repositório por combinação (ADR-05).
 */
public final class VehicleSpecifications {

    private VehicleSpecifications() {}

    public static Specification<Vehicle> from(VehicleFilter filter) {
        List<Specification<Vehicle>> predicates = new ArrayList<>();

        if (hasText(filter.q())) {
            String pattern = "%" + filter.q().trim().toLowerCase() + "%";
            predicates.add((root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("brand")), pattern),
                cb.like(cb.lower(root.get("model")), pattern)));
        }
        if (hasText(filter.brand())) {
            String brand = filter.brand().trim().toLowerCase();
            predicates.add((root, query, cb) -> cb.equal(cb.lower(root.get("brand")), brand));
        }
        if (filter.status() != null) {
            predicates.add((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.yearMin() != null) {
            predicates.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("modelYear"), filter.yearMin()));
        }
        if (filter.yearMax() != null) {
            predicates.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("modelYear"), filter.yearMax()));
        }
        if (filter.priceMin() != null) {
            predicates.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), filter.priceMin()));
        }
        if (filter.priceMax() != null) {
            predicates.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), filter.priceMax()));
        }

        return predicates.stream().reduce(Specification.unrestricted(), Specification::and);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
