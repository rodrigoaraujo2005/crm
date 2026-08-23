package br.com.impar.crm.opportunity;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.shared.domain.BaseEntity;
import br.com.impar.crm.vehicle.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Oportunidade de venda: a negociação de um veículo com um cliente. */
@Entity
@Table(name = "opportunities")
public class Opportunity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OpportunityStatus status;

    @Column(name = "proposed_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal proposedValue;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    protected Opportunity() {
        // exigido pelo JPA
    }

    public Opportunity(
        Customer customer,
        Vehicle vehicle,
        OpportunityStatus status,
        BigDecimal proposedValue,
        String notes) {
        this.customer = customer;
        this.vehicle = vehicle;
        this.status = status;
        this.proposedValue = proposedValue;
        this.notes = notes;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public OpportunityStatus getStatus() {
        return status;
    }

    public void setStatus(OpportunityStatus status) {
        this.status = status;
    }

    public BigDecimal getProposedValue() {
        return proposedValue;
    }

    public void setProposedValue(BigDecimal proposedValue) {
        this.proposedValue = proposedValue;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
