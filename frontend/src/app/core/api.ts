import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Acompanhamento,
  Agendamento,
  ClienteDetalhe,
  Cliente,
  Disponibilidade,
  NovoAgendamento,
  NovoOrcamento,
  Orcamento,
  OrdemServico,
  Peca,
  Servico,
  StatusOrcamento,
  StatusOrdem,
} from './modelos';

/**
 * Acesso aos seis microsserviços. Todas as rotas passam pelo proxy reverso Nginx
 * no mesmo domínio do site (/api/<serviço>), então não há CORS nem URLs fixas.
 */
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  // Catálogo
  servicos(): Observable<Servico[]> {
    return this.http.get<Servico[]>('/api/catalogo/servicos');
  }

  // Orçamentos
  pedirOrcamento(pedido: NovoOrcamento): Observable<Orcamento> {
    return this.http.post<Orcamento>('/api/orcamentos', pedido);
  }

  orcamentos(status?: StatusOrcamento): Observable<Orcamento[]> {
    const params = status ? new HttpParams().set('status', status) : undefined;
    return this.http.get<Orcamento[]>('/api/orcamentos', { params });
  }

  mudarStatusOrcamento(
    id: number,
    status: StatusOrcamento,
    valorFinal?: number,
  ): Observable<Orcamento> {
    return this.http.patch<Orcamento>(`/api/orcamentos/${id}/status`, { status, valorFinal });
  }

  // Agenda
  disponibilidade(data: string): Observable<Disponibilidade> {
    return this.http.get<Disponibilidade>('/api/agenda/disponibilidade', { params: { data } });
  }

  agendar(pedido: NovoAgendamento): Observable<Agendamento> {
    return this.http.post<Agendamento>('/api/agenda/agendamentos', pedido);
  }

  agendamentosDoDia(data: string): Observable<Agendamento[]> {
    return this.http.get<Agendamento[]>('/api/agenda/agendamentos', { params: { data } });
  }

  // Ordens de serviço
  acompanhar(codigo: string, finalTelefone: string): Observable<Acompanhamento> {
    return this.http.get<Acompanhamento>(
      `/api/ordens/acompanhar/${encodeURIComponent(codigo.trim())}`,
      {
        params: { final: finalTelefone },
      },
    );
  }

  ordens(): Observable<OrdemServico[]> {
    return this.http.get<OrdemServico[]>('/api/ordens');
  }

  avancarOrdem(id: number, status: StatusOrdem, observacao?: string): Observable<OrdemServico> {
    return this.http.patch<OrdemServico>(`/api/ordens/${id}/status`, { status, observacao });
  }

  // Estoque
  pecas(busca?: string): Observable<Peca[]> {
    const params = busca ? new HttpParams().set('busca', busca) : undefined;
    return this.http.get<Peca[]>('/api/estoque/pecas', { params });
  }

  movimentar(
    id: number,
    tipo: 'ENTRADA' | 'SAIDA',
    quantidade: number,
    motivo: string,
  ): Observable<unknown> {
    return this.http.post(`/api/estoque/pecas/${id}/movimentacoes`, { tipo, quantidade, motivo });
  }

  // Clientes
  clientes(busca?: string): Observable<Cliente[]> {
    const params = busca ? new HttpParams().set('busca', busca) : undefined;
    return this.http.get<Cliente[]>('/api/clientes', { params });
  }

  cliente(id: number): Observable<ClienteDetalhe> {
    return this.http.get<ClienteDetalhe>(`/api/clientes/${id}`);
  }
}

/** Mensagem amigável a partir de um erro HTTP dos serviços. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) {
      return 'Sem conexão com a oficina. Tente de novo em instantes.';
    }
    const corpo = erro.error as { mensagem?: string; title?: string } | null;
    if (corpo?.mensagem) {
      return corpo.mensagem;
    }
    if (erro.status === 400) {
      return 'Confira os dados informados.';
    }
    if (erro.status >= 500) {
      return 'O serviço está indisponível no momento.';
    }
  }
  return 'Não foi possível concluir. Tente de novo.';
}
