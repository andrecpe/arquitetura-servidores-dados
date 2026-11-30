import { Component, input } from '@angular/core';

/** Marca da oficina: uma bicicleta em traço contínuo. */
@Component({
  selector: 'app-logo',
  template: `
    <svg
      [attr.width]="tamanho()"
      [attr.height]="tamanho() * 0.62"
      viewBox="0 0 64 40"
      aria-hidden="true"
    >
      <g
        fill="none"
        stroke="currentColor"
        stroke-width="3.2"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <circle cx="13" cy="27" r="10" />
        <circle cx="51" cy="27" r="10" />
        <path d="M13 27 24 10h17l10 17M24 10l8 17 9-17M20 5h8M41 10l-2-5h6" />
      </g>
      <circle cx="32" cy="27" r="3" fill="var(--amarelo)" stroke="currentColor" stroke-width="2" />
    </svg>
  `,
  styles: `
    :host {
      display: inline-flex;
      color: var(--tinta);
    }
  `,
})
export class Logo {
  readonly tamanho = input(44);
}
