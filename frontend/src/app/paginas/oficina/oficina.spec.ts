import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { TestBed } from '@angular/core/testing';
import { Oficina } from './oficina';

registerLocaleData(localePt);

const ORDENS = [
  {
    id: 1,
    codigo: 'PB-0001',
    clienteNome: 'Marina',
    bicicleta: 'Caloi',
    problema: 'Freio',
    status: 'EM_REPARO',
    previsao: '2030-01-08',
    atualizadaEm: '2030-01-07T10:00:00Z',
  },
  {
    id: 2,
    codigo: 'PB-0002',
    clienteNome: 'Caio',
    bicicleta: 'Oggi',
    problema: 'Pneu',
    status: 'ENTREGUE',
    previsao: null,
    atualizadaEm: '2030-01-07T10:00:00Z',
  },
];

const ORCAMENTOS = [
  {
    id: 1,
    nome: 'Ana',
    contato: 'a',
    bicicleta: 'b',
    descricao: 'c',
    servicosIds: [],
    valorEstimado: 95,
    valorFinal: null,
    status: 'NOVO',
    criadoEm: '2030-01-07T10:00:00Z',
  },
  {
    id: 2,
    nome: 'Rui',
    contato: 'r',
    bicicleta: 'b',
    descricao: 'c',
    servicosIds: [],
    valorEstimado: null,
    valorFinal: 110,
    status: 'RESPONDIDO',
    criadoEm: '2030-01-07T10:00:00Z',
  },
];

const PECAS = [
  {
    id: 2,
    sku: 'CAM-29',
    nome: 'Câmara 29',
    categoria: 'Pneus',
    quantidade: 3,
    minimo: 6,
    precoUnitario: 28,
  },
  {
    id: 7,
    sku: 'CABO',
    nome: 'Cabo',
    categoria: 'Transmissão',
    quantidade: 0,
    minimo: 0,
    precoUnitario: 12,
  },
];

describe('Oficina', () => {
  let http: HttpTestingController;
  let el: HTMLElement;

  async function montar() {
    TestBed.configureTestingModule({
      imports: [Oficina],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Oficina);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    return fixture;
  }

  async function abrirAba(fixture: Awaited<ReturnType<typeof montar>>, rotulo: string) {
    [...el.querySelectorAll<HTMLButtonElement>('[role=tab]')]
      .find((b) => b.textContent?.includes(rotulo))!
      .click();
    await fixture.whenStable();
  }

  afterEach(() => http.verify());

  it('lista as ordens e avança a etapa', async () => {
    const fixture = await montar();
    http.expectOne('/api/ordens').flush(ORDENS);
    await fixture.whenStable();
    expect(el.querySelectorAll('tbody tr').length).toBe(2);
    expect(el.textContent).toContain('Concluída');

    const botoes = [...el.querySelectorAll<HTMLButtonElement>('tbody button')].map((b) =>
      b.textContent?.trim(),
    );
    expect(botoes).toEqual(['Aguardando peça', 'Pronta para retirar']);
    el.querySelectorAll<HTMLButtonElement>('tbody button')[1].click();
    const req = http.expectOne({ method: 'PATCH', url: '/api/ordens/1/status' });
    expect(req.request.body.status).toBe('PRONTA');
    req.flush({});
    http.expectOne('/api/ordens').flush(ORDENS);
  });

  it('mostra erro quando o serviço de ordens falha', async () => {
    const fixture = await montar();
    http
      .expectOne('/api/ordens')
      .flush({ mensagem: 'Ordens fora do ar' }, { status: 503, statusText: 'Erro' });
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('Ordens fora do ar');
  });

  it('responde, aprova e exige valor nos orçamentos', async () => {
    const fixture = await montar();
    http.expectOne('/api/ordens').flush([]);
    await abrirAba(fixture, 'Orçamentos');
    http.expectOne('/api/orcamentos').flush(ORCAMENTOS);
    await fixture.whenStable();

    const valor = el.querySelector<HTMLInputElement>('tbody input')!;
    expect(valor.value).toBe('95');
    el.querySelector<HTMLButtonElement>('tbody button')!.click();
    const responder = http.expectOne('/api/orcamentos/1/status');
    expect(responder.request.body).toEqual({ status: 'RESPONDIDO', valorFinal: 95 });
    responder.flush({});
    http.expectOne('/api/orcamentos').flush(ORCAMENTOS);
    await fixture.whenStable();

    [...el.querySelectorAll<HTMLButtonElement>('tbody button')]
      .find((b) => b.textContent?.includes('Aprovado'))!
      .click();
    http.expectOne('/api/orcamentos/2/status').flush({});
    http.expectOne('/api/orcamentos').flush(ORCAMENTOS);
    await fixture.whenStable();

    el.querySelector<HTMLInputElement>('tbody input')!.value = '';
    el.querySelector<HTMLButtonElement>('tbody button')!.click();
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('Informe o valor final');
  });

  it('marca peças para repor e movimenta o estoque', async () => {
    const fixture = await montar();
    http.expectOne('/api/ordens').flush([]);
    await abrirAba(fixture, 'Estoque');
    http.expectOne('/api/estoque/pecas').flush(PECAS);
    await fixture.whenStable();

    expect(el.querySelector('.selo')?.textContent).toContain('2 para repor');
    const saidaCabo = el.querySelector<HTMLButtonElement>('[aria-label="Saída de 1 Cabo"]')!;
    expect(saidaCabo.disabled).toBe(true);
    el.querySelector<HTMLButtonElement>('[aria-label="Entrada de 5 Câmara 29"]')!.click();
    const req = http.expectOne('/api/estoque/pecas/2/movimentacoes');
    expect(req.request.body).toEqual({
      tipo: 'ENTRADA',
      quantidade: 5,
      motivo: 'Reposição pelo painel',
    });
    req.flush({ mensagem: 'Estoque insuficiente' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('insuficiente');

    el.querySelector<HTMLButtonElement>('[aria-label="Saída de 1 Câmara 29"]')!.click();
    http.expectOne('/api/estoque/pecas/2/movimentacoes').flush({});
    http.expectOne('/api/estoque/pecas').flush(PECAS);
  });

  it('busca clientes e mostra as bicicletas', async () => {
    const fixture = await montar();
    http.expectOne('/api/ordens').flush([]);
    await abrirAba(fixture, 'Clientes');
    http
      .expectOne('/api/clientes')
      .flush([{ id: 1, nome: 'Marina Lopes', telefone: '11955550101', email: null }]);
    await fixture.whenStable();

    const busca = el.querySelector<HTMLInputElement>('#busca-cliente')!;
    busca.value = ' Marina ';
    el.querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    http
      .expectOne('/api/clientes?busca=Marina')
      .flush([{ id: 1, nome: 'Marina Lopes', telefone: '11955550101', email: 'm@x.test' }]);
    await fixture.whenStable();

    el.querySelector<HTMLButtonElement>('.cliente')!.click();
    http.expectOne('/api/clientes/1').flush({
      cliente: { id: 1, nome: 'Marina Lopes', telefone: '11955550101', email: 'm@x.test' },
      bicicletas: [{ id: 1, marca: 'Caloi', modelo: 'Elite', tipo: 'mtb', aro: 29, cor: 'Preta' }],
    });
    await fixture.whenStable();
    expect(el.querySelector('.painel')?.textContent).toContain('Caloi Elite');
    expect(el.querySelector('.painel')?.textContent).toContain('aro 29');
  });
});
