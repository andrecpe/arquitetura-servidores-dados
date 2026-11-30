import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Inicio } from './inicio';

registerLocaleData(localePt);

describe('Inicio', () => {
  let http: HttpTestingController;

  async function montar() {
    TestBed.configureTestingModule({
      imports: [Inicio],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    return TestBed.createComponent(Inicio);
  }

  it('agrupa o catálogo por categoria e formata os preços', async () => {
    const fixture = await montar();
    http.expectOne('/api/catalogo/servicos').flush([
      {
        id: 1,
        nome: 'Revisão completa',
        descricao: 'Tudo',
        categoria: 'Revisão',
        preco: 120,
        duracaoMinutos: 120,
      },
      {
        id: 2,
        nome: 'Revisão rápida',
        descricao: 'Básico',
        categoria: 'Revisão',
        preco: 60,
        duracaoMinutos: 45,
      },
      {
        id: 5,
        nome: 'Regulagem de freios',
        descricao: 'V-brake',
        categoria: 'Freios',
        preco: 45,
        duracaoMinutos: 30,
      },
    ]);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const categorias = el.querySelectorAll('.categoria');
    expect(categorias.length).toBe(2);
    expect(categorias[0].querySelectorAll('li').length).toBe(2);
    expect(el.textContent).toContain('120,00');
  });

  it('mostra aviso quando o catálogo está fora do ar', async () => {
    const fixture = await montar();
    http
      .expectOne('/api/catalogo/servicos')
      .flush(null, { status: 502, statusText: 'Bad Gateway' });
    await fixture.whenStable();
    expect(
      (fixture.nativeElement as HTMLElement).querySelector('.aviso.erro')?.textContent,
    ).toContain('indisponível');
  });
});
