package br.com.impar.crm.dashboard;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Indicadores gerais do CRM")
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @Operation(
        summary = "Resumo do CRM",
        description =
            "Totais e distribuições por status em uma única resposta, para que a tela inicial "
                + "faça apenas uma requisição.")
    @GetMapping("/summary")
    public DashboardSummary summary() {
        return service.summary();
    }
}
