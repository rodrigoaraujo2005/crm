package br.com.impar.crm.opportunity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Estágio da negociação. Enum fechado com exatamente os cinco valores do enunciado (P-10).
 *
 * <p>As transições são livres (P-11): um vendedor precisa poder corrigir um status registrado por
 * engano. A única restrição é P-03, que impede abrir negociação sobre veículo já vendido.
 */
public enum OpportunityStatus {

    /** Lead recém-capturado, sem contato efetivo ainda. */
    NEW_LEAD,

    /** Negociação em andamento. */
    IN_NEGOTIATION,

    /** Proposta formal enviada ao cliente. */
    PROPOSAL_SENT,

    /** Negociação ganha — o veículo foi vendido a este cliente. */
    SOLD,

    /** Negociação perdida. */
    LOST;

    /** Estágios em que a negociação segue viva. */
    public static final Set<OpportunityStatus> OPEN =
        EnumSet.of(NEW_LEAD, IN_NEGOTIATION, PROPOSAL_SENT);

    /** Estágios que reservam o veículo, porque há compromisso concreto em curso (P-05). */
    public static final Set<OpportunityStatus> RESERVING = EnumSet.of(IN_NEGOTIATION, PROPOSAL_SENT);

    public boolean isOpen() {
        return OPEN.contains(this);
    }

    public boolean reservesVehicle() {
        return RESERVING.contains(this);
    }
}
