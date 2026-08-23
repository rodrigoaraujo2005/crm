import { AbstractControl, FormGroup } from '@angular/forms';

import { FieldError } from '../core/http/api-error';

/**
 * Transfere os erros de validação da API para os controles do formulário.
 *
 * O backend valida de novo tudo que o navegador já validou — e às vezes mais, como o ano-modelo
 * máximo, que depende da data. Quando ele recusa, o usuário precisa ver a marcação no campo, não
 * apenas um aviso genérico.
 *
 * Erros de campos que não existem no formulário são devolvidos para o chamador exibir de outro
 * jeito, em vez de desaparecerem em silêncio.
 */
export function applyServerErrors(form: FormGroup, errors: readonly FieldError[]): FieldError[] {
  const unmatched: FieldError[] = [];

  for (const error of errors) {
    const control: AbstractControl | null = form.get(error.field);
    if (!control) {
      unmatched.push(error);
      continue;
    }
    control.setErrors({ ...(control.errors ?? {}), server: error.message });
    control.markAsTouched();
  }

  return unmatched;
}

/** Primeira mensagem de erro de um controle, já em texto pronto para exibir. */
export function firstErrorMessage(control: AbstractControl | null): string | null {
  if (!control || !control.errors || !control.touched) {
    return null;
  }
  const errors = control.errors;

  // A mensagem do servidor tem prioridade: é a mais específica que existe.
  if (typeof errors['server'] === 'string') {
    return errors['server'];
  }
  if (errors['required']) {
    return 'Campo obrigatório.';
  }
  if (errors['email']) {
    return 'Informe um e-mail válido.';
  }
  if (errors['minlength']) {
    return `Mínimo de ${errors['minlength'].requiredLength} caracteres.`;
  }
  if (errors['maxlength']) {
    return `Máximo de ${errors['maxlength'].requiredLength} caracteres.`;
  }
  if (errors['min']) {
    return `Valor mínimo: ${errors['min'].min}.`;
  }
  if (errors['max']) {
    return `Valor máximo: ${errors['max'].max}.`;
  }
  if (errors['pattern']) {
    return 'Formato inválido.';
  }
  return 'Valor inválido.';
}
