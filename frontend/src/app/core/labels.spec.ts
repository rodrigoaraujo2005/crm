import {
  MAIN_INTEREST_OPTIONS,
  OPPORTUNITY_STATUS_OPTIONS,
  phoneMask,
  VEHICLE_STATUS_OPTIONS,
} from './labels';

describe('phoneMask', () => {
  it('formata celular de 11 dígitos', () => {
    expect(phoneMask('11988887777')).toBe('(11) 98888-7777');
  });

  it('formata fixo de 10 dígitos', () => {
    expect(phoneMask('1133334444')).toBe('(11) 3333-4444');
  });

  it('devolve vazio para nulo ou indefinido', () => {
    expect(phoneMask(null)).toBe('');
    expect(phoneMask(undefined)).toBe('');
  });

  it('devolve o valor original quando não tem 10 nem 11 dígitos', () => {
    // Não inventa formatação para um dado que não reconhece.
    expect(phoneMask('123')).toBe('123');
  });
});

describe('opções de select', () => {
  it('cobre todos os valores de cada enum, sem rótulo vazio', () => {
    const allOptions = [
      ...VEHICLE_STATUS_OPTIONS,
      ...OPPORTUNITY_STATUS_OPTIONS,
      ...MAIN_INTEREST_OPTIONS,
    ];
    expect(allOptions.length).toBe(3 + 5 + 6);
    for (const option of allOptions) {
      expect(option.label).toBeTruthy();
    }
  });

  it('traduz os identificadores técnicos para pt-BR', () => {
    // "SUV" e "Sedan" são iguais nos dois idiomas; o que importa é que os identificadores
    // com underline nunca vazem para a interface.
    const labels = [
      ...VEHICLE_STATUS_OPTIONS,
      ...OPPORTUNITY_STATUS_OPTIONS,
      ...MAIN_INTEREST_OPTIONS,
    ].map((option) => option.label);

    expect(labels).toContain('Disponível');
    expect(labels).toContain('Em negociação');
    expect(labels).toContain('Carro zero');
    expect(labels.some((label) => label.includes('_'))).toBe(false);
  });
});
