package br.com.impar.crm.customer.dto;

import br.com.impar.crm.customer.MainInterest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** Filtros opcionais e combináveis da consulta de clientes. */
@Schema(name = "ClienteFiltro", description = "Filtros opcionais da consulta de clientes")
public record CustomerFilter(
    @Schema(description = "Busca livre em nome, e-mail e telefone", example = "ana")
        @Size(max = 160, message = "deve ter no máximo 160 caracteres")
        String q,
    @Schema(description = "Interesse principal") MainInterest mainInterest) {}
