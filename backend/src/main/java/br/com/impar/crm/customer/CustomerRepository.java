package br.com.impar.crm.customer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository
    extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

    /**
     * Busca por e-mail ignorando maiúsculas, espelhando o índice único
     * {@code ux_customers_email (LOWER(email))} criado na migration V1.
     */
    @Query("select c from Customer c where lower(c.email) = lower(:email)")
    Optional<Customer> findByEmailIgnoringCase(@Param("email") String email);

    /** Contagem por interesse principal em uma única consulta agregada, para o dashboard. */
    @Query("""
        select new br.com.impar.crm.customer.MainInterestCount(c.mainInterest, count(c))
        from Customer c
        group by c.mainInterest
        """)
    List<MainInterestCount> countGroupedByMainInterest();
}
