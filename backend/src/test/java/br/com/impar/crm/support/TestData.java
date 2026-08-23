package br.com.impar.crm.support;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.customer.CustomerRepository;
import br.com.impar.crm.customer.MainInterest;
import br.com.impar.crm.opportunity.Opportunity;
import br.com.impar.crm.opportunity.OpportunityRepository;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleRepository;
import br.com.impar.crm.vehicle.VehicleStatus;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * Criação de dados e limpeza para os testes de integração.
 *
 * <p>A limpeza é explícita em vez de {@code @Transactional} com rollback: as regras de negócio
 * lançam exceção dentro de transação, o que marcaria a transação de teste como rollback-only e
 * derrubaria as asserções seguintes do mesmo teste.
 */
@Component
public class TestData {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final OpportunityRepository opportunityRepository;
    private final AtomicInteger sequence = new AtomicInteger();

    public TestData(
        VehicleRepository vehicleRepository,
        CustomerRepository customerRepository,
        OpportunityRepository opportunityRepository) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.opportunityRepository = opportunityRepository;
    }

    /** Ordem obrigatória: as FKs de oportunidade usam {@code ON DELETE RESTRICT}. */
    public void clear() {
        opportunityRepository.deleteAll();
        vehicleRepository.deleteAll();
        customerRepository.deleteAll();
    }

    public Vehicle vehicle(String brand, String model, VehicleStatus status) {
        return vehicleRepository.save(
            new Vehicle(brand, model, 2024, new BigDecimal("120000.00"), "Prata", 15000, status));
    }

    public Vehicle vehicle(
        String brand, String model, int modelYear, String price, VehicleStatus status) {
        return vehicleRepository.save(
            new Vehicle(brand, model, modelYear, new BigDecimal(price), "Prata", 15000, status));
    }

    public Customer customer(String name) {
        int index = sequence.incrementAndGet();
        return customerRepository.save(
            new Customer(name, "cliente%d@example.com".formatted(index), "1198888000" + (index % 10),
                MainInterest.SUV));
    }

    public Customer customer(String name, String email, String phone, MainInterest interest) {
        return customerRepository.save(new Customer(name, email, phone, interest));
    }

    public Opportunity opportunity(Customer customer, Vehicle vehicle, OpportunityStatus status) {
        return opportunityRepository.save(
            new Opportunity(customer, vehicle, status, new BigDecimal("100000.00"), null));
    }
}
