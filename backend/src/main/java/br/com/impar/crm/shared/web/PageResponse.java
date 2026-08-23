package br.com.impar.crm.shared.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * Envelope de paginação da API.
 *
 * <p>Existe para não serializar {@code PageImpl} diretamente: o formato do {@code Page} do Spring
 * não é um contrato estável e emite aviso ao ser serializado. Aqui o contrato é explícito.
 */
@Schema(name = "PaginaDeResultados", description = "Página de resultados de uma consulta")
public record PageResponse<T>(
    @Schema(description = "Itens da página atual") List<T> content,
    @Schema(description = "Índice da página, começando em 0", example = "0") int page,
    @Schema(description = "Quantidade de itens por página", example = "20") int size,
    @Schema(description = "Total de itens que satisfazem o filtro", example = "137") long totalElements,
    @Schema(description = "Total de páginas", example = "7") int totalPages,
    @Schema(description = "Indica se esta é a primeira página") boolean first,
    @Schema(description = "Indica se esta é a última página") boolean last) {

    /** Converte uma {@link Page} de entidades aplicando {@code mapper} a cada item. */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
            page.getContent().stream().map(mapper).toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isFirst(),
            page.isLast());
    }
}
