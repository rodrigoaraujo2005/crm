package br.com.impar.crm.auth;

import br.com.impar.crm.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Usuário do sistema.
 *
 * <p>Só armazena o hash BCrypt da senha — a senha em claro nunca é persistida nem registrada em
 * log. Não há papéis/perfis: todo usuário autenticado tem o mesmo acesso (limitação L-01).
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "email", nullable = false, length = 160)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 120)
    private String passwordHash;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    protected User() {
        // exigido pelo JPA
    }

    public User(String email, String passwordHash, String name) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
