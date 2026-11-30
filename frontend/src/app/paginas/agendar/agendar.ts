import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Api, mensagemDeErro } from '../../core/api';
import { Agendamento, Disponibilidade, Servico } from '../../core/modelos';

/** Data local no formato AAAA-MM-DD, deslocada em dias. */
export function dataIso(base: Date, dias = 0): string {
  const d = new Date(base.getFullYear(), base.getMonth(), base.getDate() + dias);
  const mes = String(d.getMonth() + 1).padStart(2, '0');
  const dia = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mes}-${dia}`;
}

@Component({
  selector: 'app-agendar',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './agendar.html',
  styleUrl: './agendar.css',
})
export class Agendar {
  private readonly api = inject(Api);

  protected readonly hoje = dataIso(new Date());
  protected readonly limite = dataIso(new Date(), 60);

  protected readonly data = signal(dataIso(new Date(), 1));
  protected readonly disponibilidade = signal<Disponibilidade | null>(null);
  protected readonly carregando = signal(false);
  protected readonly horaEscolhida = signal<string | null>(null);
  protected readonly servicos = signal<Servico[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly enviando = signal(false);
  protected readonly confirmado = signal<Agendamento | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    telefone: ['', [Validators.required, Validators.pattern(/^[0-9() +-]{8,20}$/)]],
    servico: ['Revisão completa', Validators.required],
  });

  constructor() {
    this.api
      .servicos()
      .subscribe({ next: (s) => this.servicos.set(s), error: () => this.servicos.set([]) });
    this.carregar();
  }

  protected mudarData(valor: string): void {
    if (!valor) {
      return;
    }
    this.data.set(valor);
    this.horaEscolhida.set(null);
    this.carregar();
  }

  protected escolher(hora: string): void {
    this.horaEscolhida.set(hora);
  }

  protected agendar(): void {
    const hora = this.horaEscolhida();
    if (this.form.invalid || !hora) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.erro.set(null);
    this.api.agendar({ data: this.data(), hora, ...this.form.getRawValue() }).subscribe({
      next: (a) => {
        this.confirmado.set(a);
        this.enviando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.enviando.set(false);
        this.carregar();
      },
    });
  }

  protected novo(): void {
    this.confirmado.set(null);
    this.horaEscolhida.set(null);
    this.form.reset();
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.api.disponibilidade(this.data()).subscribe({
      next: (d) => {
        this.disponibilidade.set(d);
        this.carregando.set(false);
      },
      error: (e) => {
        this.disponibilidade.set(null);
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }
}
