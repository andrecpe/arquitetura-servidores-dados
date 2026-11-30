import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Api, mensagemDeErro } from '../../core/api';
import { Acompanhamento, ETAPAS_ORDEM, rotuloEtapa } from '../../core/modelos';

@Component({
  selector: 'app-acompanhar',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './acompanhar.html',
  styleUrl: './acompanhar.css',
})
export class Acompanhar {
  private readonly api = inject(Api);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    codigo: ['', [Validators.required, Validators.pattern(/^\s*[Pp][Bb]-\d{4}\s*$/)]],
    final: ['', [Validators.required, Validators.pattern(/^\d{4}$/)]],
  });

  protected readonly resultado = signal<Acompanhamento | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly buscando = signal(false);
  protected readonly rotulo = rotuloEtapa;

  /** Etapas para a régua de progresso; "aguardando peça" só aparece se aconteceu. */
  protected readonly etapas = computed(() => {
    const r = this.resultado();
    if (!r) {
      return [];
    }
    const passou = new Set(r.historico.map((e) => e.status));
    const visiveis = ETAPAS_ORDEM.filter(
      (e) => e.status !== 'AGUARDANDO_PECA' || passou.has('AGUARDANDO_PECA'),
    );
    const atual = visiveis.findIndex((e) => e.status === r.status);
    return visiveis.map((e, i) => ({ ...e, feita: i < atual, atual: i === atual }));
  });

  protected buscar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { codigo, final } = this.form.getRawValue();
    this.buscando.set(true);
    this.erro.set(null);
    this.api.acompanhar(codigo.trim().toUpperCase(), final).subscribe({
      next: (r) => {
        this.resultado.set(r);
        this.buscando.set(false);
      },
      error: (e) => {
        this.resultado.set(null);
        this.erro.set(mensagemDeErro(e));
        this.buscando.set(false);
      },
    });
  }
}
