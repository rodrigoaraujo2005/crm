package br.com.impar.crm.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados do contrato OpenAPI.
 *
 * <p>Além de servir ao avaliador, este contrato é a referência que um agente de IA lê para entender
 * a API sem precisar abrir o código — ver {@code docs/03-documentacao-semantica.md}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI crmOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("CRM de Venda de Carros — API")
                .version("v1")
                .description("""
                    API REST do CRM de venda de carros: veículos, clientes e oportunidades.

                    **Erros** seguem a RFC 9457 (`application/problem+json`). Erros de validação
                    trazem a propriedade adicional `errors`, com um item por campo inválido.

                    **Paginação** usa os parâmetros `page`, `size` e `sort` e devolve o envelope
                    `PaginaDeResultados`.
                    """)
                .contact(new Contact().name("Teste Técnico Ímpar"))
                .license(new License().name("Uso restrito ao processo seletivo")))
            .servers(List.of(
                new Server().url("/").description("Mesma origem (via proxy do nginx em /api)")))
            .components(new Components()
                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Token obtido em POST /api/v1/auth/login (disponível a partir da fase F7)")));
    }
}
