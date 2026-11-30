import { Component, inject, signal } from '@angular/core';
import { Api, mensagemDeErro } from '../../core/api';
import { Cliente, ClienteDetalhe } from '../../core/modelos';

@Component({
  selector: 'app-painel-clientes',
  template: `
    <h2>Clientes e bicicletas</h2>
    <form class="busca" (submit)="$event.preventDefault(); buscar(termo.value)">
      <label class="rotulo" for="busca-cliente">Buscar por nome ou telefone</label>
      <div class="linha">
        <input id="busca-cliente" #termo type="search" placeholder="Ex.: Marina ou 0101" />
        <button type="submit">Buscar</button>
      </div>
    </form>
    @if (erro()) {
      <p class="aviso erro" role="alert">{{ erro() }}</p>
    }
    <div class="grade-2">
      <ul class="lista">
        @for (c of clientes(); track c.id) {
          <li>
            <button
              type="button"
              class="cliente"
              [class.ativo]="detalhe()?.cliente?.id === c.id"
              (click)="abrir(c.id)"
            >
              <strong>{{ c.nome }}</strong>
              <span class="dica numero">{{ c.telefone }}</span>
            </button>
          </li>
        } @empty {
          <li class="dica">Nenhum cliente encontrado.</li>
        }
      </ul>
      @if (detalhe(); as d) {
        <div class="painel">
          <h3>{{ d.cliente.nome }}</h3>
          <p class="dica">
            {{ d.cliente.telefone }}{{ d.cliente.email ? ' · ' + d.cliente.email : '' }}
          </p>
          <ul class="bikes">
            @for (b of d.bicicletas; track b.id) {
              <li>
                <strong>{{ b.marca }} {{ b.modelo }}</strong>
                <span class="dica"
                  >{{ b.tipo }}{{ b.aro ? ' · aro ' + b.aro : ''
                  }}{{ b.cor ? ' · ' + b.cor : '' }}</span
                >
              </li>
            } @empty {
              <li class="dica">Nenhuma bicicleta cadastrada.</li>
            }
          </ul>
        </div>
      }
    </div>
  `,
  styles: `
    .linha {
      display: flex;
      gap: 8px;
      margin: 6px 0 16px;
    }

    .lista,
    .bikes {
      list-style: none;
      padding: 0;
      margin: 0;
    }

    .cliente {
      width: 100%;
      justify-content: space-between;
      border-color: var(--linha);
      margin-bottom: 6px;
      font-weight: 500;
    }

    .cliente.ativo {
      border-color: var(--tinta);
      background: var(--painel);
    }

    .bikes li {
      display: grid;
      padding: 8px 0;
      border-top: 1px solid var(--linha);
    }
  `,
})
export class PainelClientes {
  private readonly api = inject(Api);
  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly detalhe = signal<ClienteDetalhe | null>(null);
  protected readonly erro = signal<string | null>(null);

  constructor() {
    this.buscar('');
  }

  protected buscar(termo: string): void {
    this.api.clientes(termo.trim()).subscribe({
      next: (lista) => {
        this.clientes.set(lista);
        this.erro.set(null);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected abrir(id: number): void {
    this.api.cliente(id).subscribe({
      next: (d) => this.detalhe.set(d),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
