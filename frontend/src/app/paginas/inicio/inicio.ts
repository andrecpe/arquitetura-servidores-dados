import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, mensagemDeErro } from '../../core/api';
import { Servico } from '../../core/modelos';

@Component({
  selector: 'app-inicio',
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './inicio.html',
  styleUrl: './inicio.css',
})
export class Inicio {
  private readonly api = inject(Api);

  protected readonly servicos = signal<Servico[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);

  /** Serviços agrupados por categoria, na ordem em que aparecem no catálogo. */
  protected readonly categorias = computed(() => {
    const grupos = new Map<string, Servico[]>();
    for (const s of this.servicos()) {
      grupos.set(s.categoria, [...(grupos.get(s.categoria) ?? []), s]);
    }
    return [...grupos.entries()].map(([nome, itens]) => ({ nome, itens }));
  });

  protected readonly passos = [
    {
      titulo: 'Peça o orçamento',
      texto: 'Conte o problema e veja uma estimativa na hora, com os preços do catálogo.',
    },
    {
      titulo: 'Agende a entrega',
      texto: 'Escolha um horário livre. Temos dois mecânicos por horário.',
    },
    {
      titulo: 'Acompanhe o reparo',
      texto: 'Use o código da ordem de serviço para ver cada etapa até a retirada.',
    },
  ];

  constructor() {
    this.api.servicos().subscribe({
      next: (lista) => {
        this.servicos.set(lista);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }
}
