import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, mensagemDeErro } from '../../core/api';
import { Orcamento, StatusOrcamento } from '../../core/modelos';

@Component({
  selector: 'app-painel-orcamentos',
  imports: [CurrencyPipe, DatePipe],
  template: `
    <h2>Orçamentos</h2>
    @if (erro()) {
      <p class="aviso erro" role="alert">{{ erro() }}</p>
    }
    <div class="rolagem">
      <table>
        <thead>
          <tr>
            <th>Nº</th>
            <th>Pedido</th>
            <th>Estimativa</th>
            <th>Situação</th>
            <th>Ação</th>
          </tr>
        </thead>
        <tbody>
          @for (o of orcamentos(); track o.id) {
            <tr>
              <td class="numero">{{ o.id }}</td>
              <td>
                <strong>{{ o.nome }}</strong> · {{ o.contato }}<br />
                <span class="dica"
                  >{{ o.bicicleta }} · {{ o.descricao }} ·
                  {{ o.criadoEm | date: 'dd/MM HH:mm' }}</span
                >
              </td>
              <td class="dinheiro">
                {{ o.valorEstimado !== null ? (o.valorEstimado | currency: 'BRL') : '—' }}
              </td>
              <td>
                <span
                  class="selo"
                  [class.ok]="o.status === 'APROVADO'"
                  [class.alerta]="o.status === 'RECUSADO'"
                  >{{ o.status }}</span
                >
                @if (o.valorFinal !== null) {
                  <br /><span class="dinheiro">{{ o.valorFinal | currency: 'BRL' }}</span>
                }
              </td>
              <td class="acoes">
                @switch (o.status) {
                  @case ('NOVO') {
                    <input
                      #valor
                      type="number"
                      min="0"
                      step="5"
                      [value]="o.valorEstimado ?? ''"
                      [attr.aria-label]="'Valor final do orçamento ' + o.id"
                    />
                    <button
                      type="button"
                      class="pequeno"
                      (click)="mudar(o, 'RESPONDIDO', valor.valueAsNumber)"
                    >
                      Responder
                    </button>
                  }
                  @case ('RESPONDIDO') {
                    <button type="button" class="pequeno" (click)="mudar(o, 'APROVADO')">
                      Aprovado
                    </button>
                    <button type="button" class="pequeno" (click)="mudar(o, 'RECUSADO')">
                      Recusado
                    </button>
                  }
                  @default {
                    <span class="dica">Encerrado</span>
                  }
                }
              </td>
            </tr>
          } @empty {
            <tr>
              <td colspan="5" class="carregando">Nenhum pedido ainda.</td>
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
      align-items: center;
    }

    .acoes input {
      width: 7em;
      padding: 6px 8px;
    }
  `,
})
export class PainelOrcamentos {
  private readonly api = inject(Api);
  protected readonly orcamentos = signal<Orcamento[]>([]);
  protected readonly erro = signal<string | null>(null);

  constructor() {
    this.carregar();
  }

  protected mudar(orcamento: Orcamento, status: StatusOrcamento, valorFinal?: number): void {
    if (status === 'RESPONDIDO' && (valorFinal === undefined || Number.isNaN(valorFinal))) {
      this.erro.set(`Informe o valor final do orçamento ${orcamento.id}.`);
      return;
    }
    this.api.mudarStatusOrcamento(orcamento.id, status, valorFinal).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private carregar(): void {
    this.api.orcamentos().subscribe({
      next: (lista) => {
        this.orcamentos.set(lista);
        this.erro.set(null);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
