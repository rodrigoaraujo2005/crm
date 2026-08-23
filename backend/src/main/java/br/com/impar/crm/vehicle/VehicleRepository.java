package br.com.impar.crm.vehicle;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface VehicleRepository
    extends JpaRepository<Vehicle, UUID>, JpaSpecificationExecutor<Vehicle> {

    /**
     * Contagem por situação em uma única consulta agregada, em vez de um {@code count} por valor do
     * enum — o dashboard precisa de todas de uma vez.
     */
    @Query("""
        select new br.com.impar.crm.vehicle.VehicleStatusCount(v.status, count(v))
        from Vehicle v
        group by v.status
        """)
    List<VehicleStatusCount> countGroupedByStatus();
}
