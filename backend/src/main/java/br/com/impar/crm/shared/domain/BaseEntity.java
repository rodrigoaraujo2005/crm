package br.com.impar.crm.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Base de todas as entidades: identidade e auditoria temporal.
 *
 * <p>O id é um UUID versão 7 gerado pela aplicação ({@code style = TIME}): mantém a ordenação
 * temporal — importante para não fragmentar o índice da chave primária — sem expor uma sequência
 * previsível na API (ADR-04).
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Igualdade por identidade persistida. Entidades ainda sem id nunca são iguais entre si —
     * o que evita que duas instâncias novas colidam dentro de um {@code Set}.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity that)) {
            return false;
        }
        return id != null && id.equals(that.id);
    }

    /**
     * Constante por tipo: o hash não pode mudar quando o id é atribuído na primeira gravação.
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
