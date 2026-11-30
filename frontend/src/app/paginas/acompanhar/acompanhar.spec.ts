import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { TestBed } from '@angular/core/testing';
import { Acompanhar } from './acompanhar';

registerLocaleData(localePt);

describe('Acompanhar', () => {
  let http: HttpTestingController;

  async function consultar(codigo: string, final: string) {
    TestBed.configureTestingModule({
      imports: [Acompanhar],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Acompanhar);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    for (const [id, valor] of Object.entries({ codigo, final })) {
      const campo = el.querySelector<HTMLInputElement>(`#${id}`)!;
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
    }
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    return { fixture, el };
  }

  it('mostra a etapa atual, a régua e o histórico', async () => {
    const { fixture, el } = await consultar('pb-0001', '0101');
    http.expectOne('/api/ordens/acompanhar/PB-0001?final=0101').flush({
      codigo: 'PB-0001',
      bicicleta: 'Caloi Elite',
      status: 'EM_REPARO',
      previsao: '2030-01-08',
      historico: [
        { id: 1, status: 'RECEBIDA', observacao: null, momento: '2030-01-06T09:00:00Z' },
        {
          id: 2,
          status: 'EM_DIAGNOSTICO',
          observacao: 'Pastilhas no fim',
          momento: '2030-01-06T11:00:00Z',
        },
        { id: 3, status: 'EM_REPARO', observacao: null, momento: '2030-01-07T09:00:00Z' },
      ],
    });
    await fixture.whenStable();

    expect(el.querySelector('.resultado h2')?.textContent).toContain('Em reparo');
    const etapas = el.querySelectorAll('.regua li');
    expect(etapas.length).toBe(5);
    expect(el.querySelectorAll('.regua li.feita').length).toBe(2);
    expect(el.querySelector('.regua li.atual')?.textContent).toContain('Em reparo');
    expect(el.querySelectorAll('.historico li').length).toBe(3);
    expect(el.textContent).toContain('Pastilhas no fim');
  });

  it('inclui "aguardando peça" na régua só quando aconteceu', async () => {
    const { fixture, el } = await consultar('PB-0002', '0102');
    http.expectOne('/api/ordens/acompanhar/PB-0002?final=0102').flush({
      codigo: 'PB-0002',
      bicicleta: 'Oggi',
      status: 'AGUARDANDO_PECA',
      previsao: null,
      historico: [
        { id: 4, status: 'AGUARDANDO_PECA', observacao: null, momento: '2030-01-06T09:00:00Z' },
      ],
    });
    await fixture.whenStable();
    expect(el.querySelectorAll('.regua li').length).toBe(6);
  });

  it('não consulta com código fora do formato', async () => {
    const { fixture, el } = await consultar('123', '01');
    await fixture.whenStable();
    http.expectNone(() => true);
    expect(el.querySelector('.erro-campo')).not.toBeNull();
  });

  it('mostra a mensagem quando a ordem não é encontrada', async () => {
    const { fixture, el } = await consultar('PB-0009', '0000');
    http
      .expectOne('/api/ordens/acompanhar/PB-0009?final=0000')
      .flush(
        { mensagem: 'Nenhuma ordem encontrada com esse código e telefone' },
        { status: 404, statusText: 'Not Found' },
      );
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('Nenhuma ordem');
  });
});
