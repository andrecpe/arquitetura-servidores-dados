import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { OrcamentoPagina } from './orcamento';

registerLocaleData(localePt);

const SERVICOS = [
  {
    id: 3,
    nome: 'Troca de câmara',
    descricao: '',
    categoria: 'Pneus',
    preco: 35,
    duracaoMinutos: 20,
  },
  {
    id: 5,
    nome: 'Regulagem de freios',
    descricao: '',
    categoria: 'Freios',
    preco: 45,
    duracaoMinutos: 30,
  },
];

describe('OrcamentoPagina', () => {
  let http: HttpTestingController;

  async function montar() {
    TestBed.configureTestingModule({
      imports: [OrcamentoPagina],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(OrcamentoPagina);
    http.expectOne('/api/catalogo/servicos').flush(SERVICOS);
    await fixture.whenStable();
    return fixture;
  }

  function preencher(el: HTMLElement) {
    for (const [id, valor] of Object.entries({
      nome: 'Ana',
      contato: '11 95555-0000',
      bicicleta: 'Caloi',
      descricao: 'Pneu furado',
    })) {
      const campo = el.querySelector<HTMLInputElement | HTMLTextAreaElement>(`#${id}`)!;
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
    }
  }

  it('soma a estimativa dos serviços marcados', async () => {
    const fixture = await montar();
    const el = fixture.nativeElement as HTMLElement;
    const caixas = el.querySelectorAll<HTMLInputElement>('input[type=checkbox]');
    expect(caixas.length).toBe(2);
    caixas[0].click();
    caixas[1].click();
    await fixture.whenStable();
    expect(el.querySelector('.total strong')?.textContent).toContain('80,00');
    caixas[0].click();
    await fixture.whenStable();
    expect(el.querySelector('.total strong')?.textContent).toContain('45,00');
  });

  it('não envia formulário incompleto', async () => {
    const fixture = await montar();
    const el = fixture.nativeElement as HTMLElement;
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
    http.expectNone('/api/orcamentos');
    expect(el.querySelectorAll('.erro-campo').length).toBe(4);
  });

  it('envia o pedido e mostra a confirmação com a estimativa', async () => {
    const fixture = await montar();
    const el = fixture.nativeElement as HTMLElement;
    preencher(el);
    el.querySelector<HTMLInputElement>('input[type=checkbox]')!.click();
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();

    const req = http.expectOne({ method: 'POST', url: '/api/orcamentos' });
    expect(req.request.body).toEqual({
      nome: 'Ana',
      contato: '11 95555-0000',
      bicicleta: 'Caloi',
      descricao: 'Pneu furado',
      servicosIds: [3],
    });
    req.flush({ id: 12, contato: '11 95555-0000', valorEstimado: 35, status: 'NOVO' });
    await fixture.whenStable();

    expect(el.querySelector('h2')?.textContent).toContain('Orçamento nº 12');
    expect(el.textContent).toContain('35,00');

    el.querySelector<HTMLButtonElement>('.acoes button')!.click();
    await fixture.whenStable();
    expect(el.querySelector('form')).not.toBeNull();
  });

  it('mostra o erro devolvido pelo serviço', async () => {
    const fixture = await montar();
    const el = fixture.nativeElement as HTMLElement;
    preencher(el);
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    http
      .expectOne('/api/orcamentos')
      .flush({ mensagem: 'Serviço fora do ar' }, { status: 503, statusText: 'Erro' });
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('Serviço fora do ar');
  });
});
