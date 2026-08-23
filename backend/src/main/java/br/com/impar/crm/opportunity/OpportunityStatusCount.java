package br.com.impar.crm.opportunity;

/** Projeção de {@code count(*) group by status}, usada pelo dashboard. */
public record OpportunityStatusCount(OpportunityStatus status, long total) {}
