import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { TestBed } from '@angular/core/testing';
import { Disponibilidade } from '../../core/modelos';
import { Agendar, dataIso } from './agendar';

registerLocaleData(localePt);

describe('dataIso', () => {
  it('formata a data local e soma dias, virando o mês', () => {
    expect(dataIso(new Date(2030, 0, 31))).toBe('2030-01-31');
    expect(dataIso(new Date(2030, 0, 31), 1)).toBe('2030-02-01');
  });
});

describe('Agendar', () => {
  let http: HttpTestingController;

  async function montar(disponibilidade: Disponibilidade) {
    TestBed.configureTestingModule({
      imports: [Agendar],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Agendar);
    http
      .expectOne('/api/catalogo/servicos')
      .flush([{ id: 1, nome: 'Revisão completa', preco: 120 }]);
    http.expectOne((r) => r.url === '/api/agenda/disponibilidade').flush(disponibilidade);
    await fixture.whenStable();
    return fixture;
  }

  it('mostra os horários e bloqueia os lotados', async () => {
    const fixture = await montar({
      data: '2030-01-07',
      aberto: true,
      horarios: [
        { hora: '08:00:00', vagas: 2 },
        { hora: '09:00:00', vagas: 0 },
      ],
    });
    const botoes = (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>(
      'button.horario',
    );
    expect(botoes.length).toBe(2);
    expect(botoes[0].textContent).toContain('08:00');
    expect(botoes[1].disabled).toBe(true);
    expect(botoes[1].textContent).toContain('lotado');
  });

  it('avisa quando a oficina está fechada', async () => {
    const fixture = await montar({ data: '2030-01-06', aberto: false, horarios: [] });
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('não abre neste dia');
  });

  it('reserva o horário escolhido e confirma', async () => {
    const fixture = await montar({
      data: '2030-01-07',
      aberto: true,
      horarios: [{ hora: '10:00:00', vagas: 1 }],
    });
    const el = fixture.nativeElement as HTMLElement;
    el.querySelector<HTMLButtonElement>('button.horario')!.click();
    for (const [id, valor] of Object.entries({
      'ag-nome': 'Bruno',
      'ag-telefone': '(11) 95555-0123',
    })) {
      const campo = el.querySelector<HTMLInputElement>(`#${id}`)!;
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
    }
    await fixture.whenStable();
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();

    const req = http.expectOne({ method: 'POST', url: '/api/agenda/agendamentos' });
    expect(req.request.body.hora).toBe('10:00:00');
    expect(req.request.body.servico).toBe('Revisão completa');
    req.flush({
      id: 1,
      data: '2030-01-07',
      hora: '10:00:00',
      nome: 'Bruno',
      telefone: '11955550123',
      servico: 'Revisão completa',
    });
    await fixture.whenStable();
    expect(el.querySelector('.confirmacao')?.textContent).toContain('Bruno');
  });

  it('recarrega a agenda quando a reserva falha por lotação', async () => {
    const fixture = await montar({
      data: '2030-01-07',
      aberto: true,
      horarios: [{ hora: '10:00:00', vagas: 1 }],
    });
    const el = fixture.nativeElement as HTMLElement;
    el.querySelector<HTMLButtonElement>('button.horario')!.click();
    for (const [id, valor] of Object.entries({ 'ag-nome': 'Caio', 'ag-telefone': '11955550124' })) {
      const campo = el.querySelector<HTMLInputElement>(`#${id}`)!;
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
    }
    await fixture.whenStable();
    el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    http
      .expectOne('/api/agenda/agendamentos')
      .flush(
        { mensagem: 'O horário das 10:00 já está lotado' },
        { status: 409, statusText: 'Conflict' },
      );
    http
      .expectOne((r) => r.url === '/api/agenda/disponibilidade')
      .flush({ data: '2030-01-07', aberto: true, horarios: [] });
    await fixture.whenStable();
    expect(el.textContent).toContain('já está lotado');
  });
});
