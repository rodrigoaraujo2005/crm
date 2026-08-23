package br.com.impar.crm.vehicle;

/** Projeção de {@code count(*) group by status}, usada pelo dashboard. */
public record VehicleStatusCount(VehicleStatus status, long total) {}
