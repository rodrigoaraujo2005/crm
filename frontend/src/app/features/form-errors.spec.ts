import { FormControl, FormGroup, Validators } from '@angular/forms';

import { applyServerErrors, firstErrorMessage } from './form-errors';

describe('applyServerErrors', () => {
  it('marca o campo correspondente com a mensagem do servidor', () => {
    const form = new FormGroup({ modelYear: new FormControl(3000) });

    const unmatched = applyServerErrors(form, [
      { field: 'modelYear', message: 'deve estar entre 1900 e o ano seguinte' },
    ]);

    expect(unmatched).toEqual([]);
    expect(form.controls.modelYear.errors?.['server']).toContain('1900');
    // Sem marcar como tocado, o mat-error não aparece.
    expect(form.controls.modelYear.touched).toBe(true);
  });

  it('devolve os erros de campos que não existem no formulário', () => {
    // Não podem sumir em silêncio: o chamador precisa exibi-los de outra forma.
    const form = new FormGroup({ brand: new FormControl('') });

    const unmatched = applyServerErrors(form, [{ field: 'campoDesconhecido', message: 'inválido' }]);

    expect(unmatched.length).toBe(1);
    expect(unmatched[0].field).toBe('campoDesconhecido');
  });

  it('preserva os erros locais já existentes no controle', () => {
    const control = new FormControl('', Validators.required);
    control.markAsTouched();
    const form = new FormGroup({ brand: control });

    applyServerErrors(form, [{ field: 'brand', message: 'já cadastrado' }]);

    expect(control.errors?.['required']).toBeTruthy();
    expect(control.errors?.['server']).toBe('já cadastrado');
  });
});

describe('firstErrorMessage', () => {
  it('não mostra erro em campo ainda não tocado', () => {
    const control = new FormControl('', Validators.required);
    expect(firstErrorMessage(control)).toBeNull();
  });

  it('traduz os validadores nativos para pt-BR', () => {
    const required = new FormControl('', Validators.required);
    required.markAsTouched();
    expect(firstErrorMessage(required)).toBe('Campo obrigatório.');

    const email = new FormControl('nao-e-email', Validators.email);
    email.markAsTouched();
    expect(firstErrorMessage(email)).toBe('Informe um e-mail válido.');

    const min = new FormControl(-1, Validators.min(0));
    min.markAsTouched();
    expect(firstErrorMessage(min)).toContain('0');
  });

  it('prioriza a mensagem do servidor sobre a validação local', () => {
    // A do servidor é sempre a mais específica — foi ele quem recusou de fato.
    const control = new FormControl('', Validators.required);
    control.markAsTouched();
    control.setErrors({ required: true, server: 'Já existe um cliente com este e-mail.' });

    expect(firstErrorMessage(control)).toBe('Já existe um cliente com este e-mail.');
  });
});
