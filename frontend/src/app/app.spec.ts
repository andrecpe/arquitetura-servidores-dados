import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [App], providers: [provideRouter([])] });
  });

  it('mostra a marca e os links principais', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.marca')?.textContent).toContain('Pedal de Bairro');
    const links = [...el.querySelectorAll('nav a')].map((a) => a.textContent?.trim());
    expect(links).toEqual(['Início', 'Orçamento', 'Agendar', 'Acompanhar reparo', 'Oficina']);
  });

  it('abre e fecha o menu no celular', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const botao = el.querySelector<HTMLButtonElement>('.menu-botao')!;
    botao.click();
    await fixture.whenStable();
    expect(el.querySelector('nav')?.classList).toContain('aberto');
    expect(botao.getAttribute('aria-expanded')).toBe('true');
    el.querySelector<HTMLAnchorElement>('nav a')!.click();
    await fixture.whenStable();
    expect(el.querySelector('nav')?.classList).not.toContain('aberto');
  });
});
