import { Component, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Logo } from './compartilhado/logo';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Logo],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly menuAberto = signal(false);

  protected readonly links = [
    { caminho: '/', rotulo: 'Início', exato: true },
    { caminho: '/orcamento', rotulo: 'Orçamento', exato: false },
    { caminho: '/agendar', rotulo: 'Agendar', exato: false },
    { caminho: '/acompanhar', rotulo: 'Acompanhar reparo', exato: false },
  ];

  protected alternarMenu(): void {
    this.menuAberto.update((aberto) => !aberto);
  }

  protected fecharMenu(): void {
    this.menuAberto.set(false);
  }
}
