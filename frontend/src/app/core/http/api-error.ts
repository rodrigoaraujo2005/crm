import { HttpErrorResponse } from '@angular/common/http';

export interface FieldError {
  field: string;
  message: string;
}

/**
 * Erro da API já traduzido para algo que a interface consegue usar.
 *
 * O backend responde no formato RFC 9457 (`ProblemDetail`); esta classe normaliza esse corpo — e
 * também o caso em que não há corpo algum, como uma queda de rede — para que nenhum componente
 * precise inspecionar `HttpErrorResponse` na mão.
 */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly title: string,
    readonly detail: string,
    readonly fieldErrors: FieldError[] = [],
    readonly traceId?: string,
  ) {
    super(detail);
    this.name = 'ApiError';
  }

  /** 400 com lista de campos: o formulário consegue marcar cada campo individualmente. */
  get isValidation(): boolean {
    return this.status === 400 && this.fieldErrors.length > 0;
  }

  get isNotFound(): boolean {
    return this.status === 404;
  }

  /** 409: violação de regra de negócio, com mensagem já pronta para o usuário. */
  get isConflict(): boolean {
    return this.status === 409;
  }

  static from(response: HttpErrorResponse): ApiError {
    // status 0 = a requisição nem chegou ao servidor (offline, DNS, container fora do ar)
    if (response.status === 0) {
      return new ApiError(
        0,
        'Sem conexão',
        'Não foi possível falar com o servidor. Verifique se o ambiente está no ar.',
      );
    }

    const body = response.error as
      | { title?: string; detail?: string; errors?: FieldError[]; traceId?: string }
      | string
      | null;

    if (!body || typeof body === 'string') {
      return new ApiError(
        response.status,
        'Erro inesperado',
        'O servidor respondeu com um erro que não pôde ser interpretado.',
      );
    }

    return new ApiError(
      response.status,
      body.title ?? 'Erro',
      body.detail ?? 'Não foi possível concluir a operação.',
      body.errors ?? [],
      body.traceId,
    );
  }
}
