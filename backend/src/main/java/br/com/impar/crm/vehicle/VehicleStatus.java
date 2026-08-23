package br.com.impar.crm.vehicle;

/**
 * Situação comercial do veículo no estoque.
 *
 * <p>Enum fechado com exatamente os três valores citados no enunciado (P-10). Fora de uma
 * alteração manual, o status é derivado das oportunidades do veículo — ver
 * {@code OpportunityService#syncVehicleStatus} e as regras P-04, P-05 e P-06.
 */
public enum VehicleStatus {

    /** Disponível para negociação. */
    AVAILABLE,

    /** Há negociação em andamento ou proposta enviada para este veículo. */
    RESERVED,

    /** Vendido. Não aceita novas oportunidades (P-03). */
    SOLD
}
