import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Api, mensagemDeErro } from './api';
import { rotuloEtapa } from './modelos';

describe('Api', () => {
  let api: Api;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(Api);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('usa as rotas do proxy para cada microsserviço', () => {
    api.servicos().subscribe();
    api.orcamentos('NOVO').subscribe();
    api.disponibilidade('2030-01-07').subscribe();
    api.ordens().subscribe();
    api.pecas('cam').subscribe();
    api.clientes().subscribe();
    api.cliente(3).subscribe();
    api.agendamentosDoDia('2030-01-07').subscribe();

    http.expectOne('/api/catalogo/servicos').flush([]);
    http.expectOne('/api/orcamentos?status=NOVO').flush([]);
    http.expectOne('/api/agenda/disponibilidade?data=2030-01-07').flush({});
    http.expectOne('/api/ordens').flush([]);
    http.expectOne('/api/estoque/pecas?busca=cam').flush([]);
    http.expectOne('/api/clientes').flush([]);
    http.expectOne('/api/clientes/3').flush({});
    http.expectOne('/api/agenda/agendamentos?data=2030-01-07').flush([]);
  });

  it('envia os comandos com o método e o corpo certos', () => {
    api
      .pedirOrcamento({
        nome: 'Ana',
        contato: 'a',
        bicicleta: 'b',
        descricao: 'c',
        servicosIds: [1],
      })
      .subscribe();
    api.mudarStatusOrcamento(2, 'RESPONDIDO', 90).subscribe();
    api
      .agendar({
        data: '2030-01-07',
        hora: '08:00',
        nome: 'Ana',
        telefone: '11955550000',
        servico: 'Revisão',
      })
      .subscribe();
    api.avancarOrdem(4, 'EM_REPARO').subscribe();
    api.movimentar(7, 'SAIDA', 1, 'uso').subscribe();
    api.acompanhar(' PB-0001 ', '0101').subscribe();

    expect(
      http.expectOne({ method: 'POST', url: '/api/orcamentos' }).request.body.servicosIds,
    ).toEqual([1]);
    expect(
      http.expectOne({ method: 'PATCH', url: '/api/orcamentos/2/status' }).request.body,
    ).toEqual({
      status: 'RESPONDIDO',
      valorFinal: 90,
    });
    http.expectOne({ method: 'POST', url: '/api/agenda/agendamentos' }).flush({});
    http.expectOne({ method: 'PATCH', url: '/api/ordens/4/status' }).flush({});
    expect(
      http.expectOne({ method: 'POST', url: '/api/estoque/pecas/7/movimentacoes' }).request.body
        .tipo,
    ).toBe('SAIDA');
    http.expectOne('/api/ordens/acompanhar/PB-0001?final=0101').flush({});
  });
});

describe('mensagemDeErro', () => {
  const erro = (status: number, error: unknown = null) => new HttpErrorResponse({ status, error });

  it('usa a mensagem padronizada dos serviços', () => {
    expect(mensagemDeErro(erro(409, { mensagem: 'Horário lotado' }))).toBe('Horário lotado');
  });

  it('trata falta de conexão, validação e erro do servidor', () => {
    expect(mensagemDeErro(erro(0))).toContain('Sem conexão');
    expect(mensagemDeErro(erro(400))).toContain('Confira');
    expect(mensagemDeErro(erro(503))).toContain('indisponível');
    expect(mensagemDeErro(new Error('x'))).toContain('Não foi possível');
  });

  it('traduz as etapas da ordem', () => {
    expect(rotuloEtapa('AGUARDANDO_PECA')).toBe('Aguardando peça');
  });
});
