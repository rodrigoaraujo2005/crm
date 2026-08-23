package br.com.impar.crm.customer;

import br.com.impar.crm.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** Cliente do CRM. */
@Entity
@Table(name = "customers")
public class Customer extends BaseEntity {

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "email", nullable = false, length = 160)
    private String email;

    /** Somente dígitos (P-13). A formatação é responsabilidade da interface. */
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "main_interest", nullable = false, length = 20)
    private MainInterest mainInterest;

    protected Customer() {
        // exigido pelo JPA
    }

    public Customer(String name, String email, String phone, MainInterest mainInterest) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.mainInterest = mainInterest;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public MainInterest getMainInterest() {
        return mainInterest;
    }

    public void setMainInterest(MainInterest mainInterest) {
        this.mainInterest = mainInterest;
    }
}
