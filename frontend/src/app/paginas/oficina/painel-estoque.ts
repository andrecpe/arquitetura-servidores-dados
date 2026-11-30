import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { Api, mensagemDeErro } from '../../core/api';
import { Peca } from '../../core/modelos';

@Component({
  selector: 'app-painel-estoque',
  imports: [CurrencyPipe],
  template: `
    <div class="topo">
      <h2>Estoque de peças</h2>
      <p class="selo" [class.alerta]="paraRepor() > 0">{{ paraRepor() }} para repor</p>
    </div>
    @if (erro()) {
      <p class="aviso erro" role="alert">{{ erro() }}</p>
    }
    <div class="rolagem">
      <table>
        <thead>
          <tr>
            <th>SKU</th>
            <th>Peça</th>
            <th>Qtd.</th>
            <th>Mín.</th>
            <th>Preço</th>
            <th>Movimentar</th>
          </tr>
        </thead>
        <tbody>
          @for (p of pecas(); track p.id) {
            <tr [class.repor]="p.quantidade <= p.minimo">
              <td class="numero">{{ p.sku }}</td>
              <td>
                {{ p.nome }}<br /><span class="dica">{{ p.categoria }}</span>
              </td>
              <td class="numero">
                <strong>{{ p.quantidade }}</strong>
              </td>
              <td class="numero">{{ p.minimo }}</td>
              <td class="dinheiro">{{ p.precoUnitario | currency: 'BRL' }}</td>
              <td class="acoes">
                <button
                  type="button"
                  class="pequeno"
                  [attr.aria-label]="'Saída de 1 ' + p.nome"
                  [disabled]="p.quantidade === 0"
                  (click)="mover(p, 'SAIDA')"
                >
                  −1
                </button>
                <button
                  type="button"
                  class="pequeno"
                  [attr.aria-label]="'Entrada de 5 ' + p.nome"
                  (click)="mover(p, 'ENTRADA')"
                >
                  +5
                </button>
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    .topo {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      gap: 12px;
    }

    tr.repor td:first-child {
      box-shadow: inset 4px 0 0 var(--vermelho);
    }

    .acoes {
      display: flex;
      gap: 6px;
    }
  `,
})
export class PainelEstoque {
  private readonly api = inject(Api);
  protected readonly pecas = signal<Peca[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly paraRepor = computed(
    () => this.pecas().filter((p) => p.quantidade <= p.minimo).length,
  );

  constructor() {
    this.carregar();
  }

  protected mover(peca: Peca, tipo: 'ENTRADA' | 'SAIDA'): void {
    const quantidade = tipo === 'ENTRADA' ? 5 : 1;
    const motivo = tipo === 'ENTRADA' ? 'Reposição pelo painel' : 'Uso em reparo';
    this.api.movimentar(peca.id, tipo, quantidade, motivo).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private carregar(): void {
    this.api.pecas().subscribe({
      next: (lista) => {
        this.pecas.set(lista);
        this.erro.set(null);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
