import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, mensagemDeErro } from '../../core/api';
import { OrdemServico, PROXIMAS_ETAPAS, StatusOrdem, rotuloEtapa } from '../../core/modelos';

@Component({
  selector: 'app-painel-ordens',
  imports: [DatePipe],
  template: `
    <h2>Ordens de serviço</h2>
    @if (erro()) {
      <p class="aviso erro" role="alert">{{ erro() }}</p>
    }
    <div class="rolagem">
      <table>
        <thead>
          <tr>
            <th>Código</th>
            <th>Cliente e bicicleta</th>
            <th>Etapa</th>
            <th>Previsão</th>
            <th>Avançar para</th>
          </tr>
        </thead>
        <tbody>
          @for (o of ordens(); track o.id) {
            <tr>
              <td class="numero">
                <strong>{{ o.codigo }}</strong>
              </td>
              <td>
                {{ o.clienteNome }}<br /><span class="dica"
                  >{{ o.bicicleta }} · {{ o.problema }}</span
                >
              </td>
              <td>
                <span
                  class="selo"
                  [class.ok]="o.status === 'PRONTA'"
                  [class.alerta]="o.status === 'AGUARDANDO_PECA'"
                  >{{ rotulo(o.status) }}</span
                >
              </td>
              <td class="numero">
                {{ o.previsao ? (o.previsao + 'T12:00:00' | date: 'dd/MM') : '—' }}
              </td>
              <td class="acoes">
                @for (p of proximas[o.status]; track p) {
                  <button type="button" class="pequeno" (click)="avancar(o, p)">
                    {{ rotulo(p) }}
                  </button>
                } @empty {
                  <span class="dica">Concluída</span>
                }
              </td>
            </tr>
          } @empty {
            <tr>
              <td colspan="5" class="carregando">Nenhuma ordem aberta.</td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    .acoes {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
    }
  `,
})
export class PainelOrdens {
  private readonly api = inject(Api);
  protected readonly ordens = signal<OrdemServico[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly proximas = PROXIMAS_ETAPAS;
  protected readonly rotulo = rotuloEtapa;

  constructor() {
    this.carregar();
  }

  protected avancar(ordem: OrdemServico, status: StatusOrdem): void {
    this.api.avancarOrdem(ordem.id, status, 'Atualizado pelo painel').subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private carregar(): void {
    this.api.ordens().subscribe({
      next: (lista) => {
        this.ordens.set(lista);
        this.erro.set(null);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
