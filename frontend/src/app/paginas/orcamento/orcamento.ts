import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, mensagemDeErro } from '../../core/api';
import { Orcamento, Servico } from '../../core/modelos';

@Component({
  selector: 'app-orcamento',
  imports: [ReactiveFormsModule, CurrencyPipe, RouterLink],
  templateUrl: './orcamento.html',
  styleUrl: './orcamento.css',
})
export class OrcamentoPagina {
  private readonly api = inject(Api);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    contato: ['', [Validators.required, Validators.maxLength(120)]],
    bicicleta: ['', [Validators.required, Validators.maxLength(100)]],
    descricao: ['', [Validators.required, Validators.maxLength(1000)]],
  });

  protected readonly servicos = signal<Servico[]>([]);
  protected readonly selecionados = signal<ReadonlySet<number>>(new Set());
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly enviado = signal<Orcamento | null>(null);

  /** Estimativa ao vivo, com os preços de referência do catálogo. */
  protected readonly estimativa = computed(() =>
    this.servicos()
      .filter((s) => this.selecionados().has(s.id))
      .reduce((total, s) => total + s.preco, 0),
  );

  constructor() {
    this.api.servicos().subscribe({
      next: (lista) => this.servicos.set(lista),
      error: () => this.servicos.set([]),
    });
  }

  protected alternar(id: number): void {
    this.selecionados.update((atual) => {
      const novo = new Set(atual);
      if (novo.has(id)) {
        novo.delete(id);
      } else {
        novo.add(id);
      }
      return novo;
    });
  }

  protected enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.erro.set(null);
    this.api
      .pedirOrcamento({ ...this.form.getRawValue(), servicosIds: [...this.selecionados()] })
      .subscribe({
        next: (orcamento) => {
          this.enviado.set(orcamento);
          this.enviando.set(false);
        },
        error: (e) => {
          this.erro.set(mensagemDeErro(e));
          this.enviando.set(false);
        },
      });
  }

  protected novoPedido(): void {
    this.form.reset();
    this.selecionados.set(new Set());
    this.enviado.set(null);
  }

  protected invalido(campo: keyof typeof this.form.controls): boolean {
    const controle = this.form.controls[campo];
    return controle.invalid && controle.touched;
  }
}
