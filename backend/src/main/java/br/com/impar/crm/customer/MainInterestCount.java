package br.com.impar.crm.customer;

/** Projeção de {@code count(*) group by main_interest}, usada pelo dashboard. */
public record MainInterestCount(MainInterest mainInterest, long total) {}
