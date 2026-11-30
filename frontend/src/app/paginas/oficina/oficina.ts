import { Component, signal } from '@angular/core';
import { PainelClientes } from './painel-clientes';
import { PainelEstoque } from './painel-estoque';
import { PainelOrcamentos } from './painel-orcamentos';
import { PainelOrdens } from './painel-ordens';

type Aba = 'ordens' | 'orcamentos' | 'estoque' | 'clientes';

@Component({
  selector: 'app-oficina',
  imports: [PainelOrdens, PainelOrcamentos, PainelEstoque, PainelClientes],
  template: `
    <div class="faixa">
      <header class="cabecalho-pagina">
        <h1>Painel da oficina</h1>
        <p>
          Área interna de demonstração. Em produção ficaria atrás de login (ex.: Keycloak com OIDC
          no Quarkus).
        </p>
      </header>

      <div class="abas" role="tablist" aria-label="Áreas do painel">
        @for (a of abas; track a.id) {
          <button
            type="button"
            role="tab"
            [id]="'aba-' + a.id"
            [attr.aria-selected]="aba() === a.id"
            [attr.aria-controls]="'painel-' + a.id"
            [class.ativa]="aba() === a.id"
            (click)="aba.set(a.id)"
          >
            {{ a.rotulo }}
          </button>
        }
      </div>

      <section
        class="cartao"
        role="tabpanel"
        [id]="'painel-' + aba()"
        [attr.aria-labelledby]="'aba-' + aba()"
      >
        @switch (aba()) {
          @case ('ordens') {
            <app-painel-ordens />
          }
          @case ('orcamentos') {
            <app-painel-orcamentos />
          }
          @case ('estoque') {
            <app-painel-estoque />
          }
          @case ('clientes') {
            <app-painel-clientes />
          }
        }
      </section>
    </div>
  `,
  styles: `
    .abas {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin: 8px 0 16px;
    }

    .abas button {
      border-color: var(--linha);
    }

    .abas button.ativa {
      background: var(--tinta);
      border-color: var(--tinta);
      color: #fff;
    }
  `,
})
export class Oficina {
  protected readonly aba = signal<Aba>('ordens');
  protected readonly abas: { id: Aba; rotulo: string }[] = [
    { id: 'ordens', rotulo: 'Ordens de serviço' },
    { id: 'orcamentos', rotulo: 'Orçamentos' },
    { id: 'estoque', rotulo: 'Estoque' },
    { id: 'clientes', rotulo: 'Clientes' },
  ];
}
