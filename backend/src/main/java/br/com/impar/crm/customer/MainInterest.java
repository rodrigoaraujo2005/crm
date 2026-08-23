package br.com.impar.crm.customer;

/**
 * Interesse principal declarado pelo cliente.
 *
 * <p>Enum fechado com exatamente os seis valores citados no enunciado (P-10). Note que os quatro
 * primeiros descrevem carroceria e os dois últimos, condição do veículo — a lista vem assim do
 * enunciado e foi mantida fiel em vez de "corrigida" para duas dimensões separadas.
 */
public enum MainInterest {

    /** Utilitário esportivo. */
    SUV,

    /** Hatch. */
    HATCH,

    /** Sedan. */
    SEDAN,

    /** Utilitário. */
    UTILITY,

    /** Carro usado. */
    USED_CAR,

    /** Carro zero-quilômetro. */
    NEW_CAR
}
