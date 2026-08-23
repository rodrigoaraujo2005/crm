package br.com.impar.crm.opportunity;

import br.com.impar.crm.opportunity.dto.OpportunityFilter;
import br.com.impar.crm.opportunity.dto.OpportunityRequest;
import br.com.impar.crm.opportunity.dto.OpportunityResponse;
import br.com.impar.crm.opportunity.dto.OpportunityStatusRequest;
import br.com.impar.crm.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Oportunidades", description = "Gestão do funil de oportunidades de venda")
@RestController
@RequestMapping("/api/v1/opportunities")
public class OpportunityController {

    private final OpportunityService service;

    public OpportunityController(OpportunityService service) {
        this.service = service;
    }

    @Operation(
        summary = "Lista oportunidades",
        description = "Filtros por estágio, cliente, veículo, faixa de valor e busca livre.")
    @GetMapping
    public PageResponse<OpportunityResponse> search(
        @ParameterObject @Valid OpportunityFilter filter,
        @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return service.search(filter, pageable);
    }

    @Operation(summary = "Detalha uma oportunidade")
    @GetMapping("/{id}")
    public OpportunityResponse findById(@PathVariable UUID id) {
        return service.findById(id);
    }

    @Operation(
        summary = "Cadastra uma oportunidade",
        description =
            "Retorna 409 quando o veículo já foi vendido. Ao criar já com estágio 'SOLD', o veículo "
                + "passa a vendido e as demais negociações abertas dele são encerradas como perdidas.")
    @PostMapping
    public ResponseEntity<OpportunityResponse> create(@Valid @RequestBody OpportunityRequest request) {
        OpportunityResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/opportunities/" + created.id())).body(created);
    }

    @Operation(summary = "Atualiza uma oportunidade")
    @PutMapping("/{id}")
    public OpportunityResponse update(
        @PathVariable UUID id, @Valid @RequestBody OpportunityRequest request) {
        return service.update(id, request);
    }

    @Operation(
        summary = "Altera apenas o estágio da negociação",
        description = "Atalho para mover a oportunidade no funil sem reenviar o cadastro inteiro.")
    @PatchMapping("/{id}/status")
    public OpportunityResponse changeStatus(
        @PathVariable UUID id, @Valid @RequestBody OpportunityStatusRequest request) {
        return service.changeStatus(id, request.status());
    }

    @Operation(
        summary = "Exclui uma oportunidade",
        description = "O status do veículo é recalculado a partir das oportunidades restantes.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
