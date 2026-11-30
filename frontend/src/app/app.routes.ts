import { Routes } from '@angular/router';

// Cada página é carregada sob demanda (lazy loading), deixando o pacote inicial pequeno.
export const routes: Routes = [
  {
    path: '',
    title: 'Pedal de Bairro · Oficina de bicicletas',
    loadComponent: () => import('./paginas/inicio/inicio').then((m) => m.Inicio),
  },
  {
    path: 'orcamento',
    title: 'Pedir orçamento · Pedal de Bairro',
    loadComponent: () => import('./paginas/orcamento/orcamento').then((m) => m.OrcamentoPagina),
  },
  {
    path: 'agendar',
    title: 'Agendar horário · Pedal de Bairro',
    loadComponent: () => import('./paginas/agendar/agendar').then((m) => m.Agendar),
  },
  {
    path: 'acompanhar',
    title: 'Acompanhar reparo · Pedal de Bairro',
    loadComponent: () => import('./paginas/acompanhar/acompanhar').then((m) => m.Acompanhar),
  },
  {
    path: 'oficina',
    title: 'Painel da oficina · Pedal de Bairro',
    loadComponent: () => import('./paginas/oficina/oficina').then((m) => m.Oficina),
  },
  { path: '**', redirectTo: '' },
];
