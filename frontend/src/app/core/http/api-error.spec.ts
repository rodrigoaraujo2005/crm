import { HttpErrorResponse } from '@angular/common/http';

import { ApiError } from './api-error';

function response(status: number, body: unknown): HttpErrorResponse {
  return new HttpErrorResponse({ status, error: body, url: '/api/v1/vehicles' });
}

describe('ApiError', () => {
  it('lê o ProblemDetail do backend', () => {
    const error = ApiError.from(
      response(409, {
        title: 'Conflito',
        detail: 'O veículo já foi vendido e não aceita novas oportunidades.',
      }),
    );

    expect(error.status).toBe(409);
    expect(error.title).toBe('Conflito');
    expect(error.detail).toContain('já foi vendido');
    expect(error.isConflict).toBe(true);
    expect(error.isValidation).toBe(false);
  });

  it('expõe os erros de campo de um 400 de validação', () => {
    const error = ApiError.from(
      response(400, {
        title: 'Dados inválidos',
        detail: 'Um ou mais campos estão inválidos.',
        errors: [{ field: 'modelYear', message: 'deve estar entre 1900 e o ano seguinte' }],
      }),
    );

    expect(error.isValidation).toBe(true);
    expect(error.fieldErrors[0].field).toBe('modelYear');
  });

  it('não trata 400 sem lista de campos como erro de validação', () => {
    // Um 400 genérico (JSON malformado, por exemplo) não tem campo para marcar no formulário.
    const error = ApiError.from(response(400, { title: 'Requisição malformada', detail: '...' }));
    expect(error.isValidation).toBe(false);
  });

  it('traduz falha de conexão (status 0) para uma mensagem compreensível', () => {
    const error = ApiError.from(response(0, null));

    expect(error.status).toBe(0);
    expect(error.title).toBe('Sem conexão');
    expect(error.detail).toContain('servidor');
  });

  it('sobrevive a um corpo que não é o ProblemDetail esperado', () => {
    const error = ApiError.from(response(502, '<html>Bad Gateway</html>'));

    expect(error.status).toBe(502);
    expect(error.detail).toBeTruthy();
    // Não pode devolver o HTML cru do gateway para a interface.
    expect(error.detail).not.toContain('<html>');
  });

  it('guarda o traceId de um 500 para exibir ao usuário', () => {
    const error = ApiError.from(
      response(500, { title: 'Erro interno', detail: 'Erro inesperado.', traceId: 'abc-123' }),
    );
    expect(error.traceId).toBe('abc-123');
  });
});
