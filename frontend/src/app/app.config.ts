import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import localePt from '@angular/common/locales/pt';
import {
  ApplicationConfig,
  DEFAULT_CURRENCY_CODE,
  LOCALE_ID,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { MAT_FORM_FIELD_DEFAULT_OPTIONS } from '@angular/material/form-field';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';

import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';
import { errorInterceptor } from './core/http/error.interceptor';
import { ptBrPaginatorIntl } from './core/paginator-intl';

// A interface é em pt-BR (premissa D7): datas, números e moeda seguem o locale.
registerLocaleData(localePt, 'pt-BR');

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      // Trocar de tela volta ao topo; sem isso a lista abre rolada na posição da tela anterior.
      withInMemoryScrolling({ scrollPositionRestoration: 'top' }),
    ),
    // Ordem importa: o errorInterceptor converte HttpErrorResponse em ApiError, e o
    // authInterceptor precisa desse tipo já pronto para reconhecer o 401 de sessão expirada.
    provideHttpClient(withFetch(), withInterceptors([authInterceptor, errorInterceptor])),
    { provide: LOCALE_ID, useValue: 'pt-BR' },
    { provide: DEFAULT_CURRENCY_CODE, useValue: 'BRL' },
    {
      provide: MAT_FORM_FIELD_DEFAULT_OPTIONS,
      // subscriptSizing dinâmico: o espaço de hint/erro só existe quando há mensagem, e a altura
      // do campo passa a refletir isso. Com o padrão 'fixed', uma mensagem de duas linhas vaza
      // por cima do campo seguinte do grid.
      useValue: { appearance: 'outline', subscriptSizing: 'dynamic' },
    },
    { provide: MatPaginatorIntl, useFactory: ptBrPaginatorIntl },
  ],
};
