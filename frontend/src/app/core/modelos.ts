// Tipos devolvidos pelos microsserviços (espelham os records e entidades Java).

export interface Servico {
  id: number;
  nome: string;
  descricao: string;
  categoria: string;
  preco: number;
  duracaoMinutos: number;
}

export type StatusOrcamento = 'NOVO' | 'RESPONDIDO' | 'APROVADO' | 'RECUSADO';

export interface Orcamento {
  id: number;
  nome: string;
  contato: string;
  bicicleta: string;
  descricao: string;
  servicosIds: number[];
  valorEstimado: number | null;
  valorFinal: number | null;
  status: StatusOrcamento;
  criadoEm: string;
}

export interface NovoOrcamento {
  nome: string;
  contato: string;
  bicicleta: string;
  descricao: string;
  servicosIds: number[];
}

export interface Horario {
  hora: string;
  vagas: number;
}

export interface Disponibilidade {
  data: string;
  aberto: boolean;
  horarios: Horario[];
}

export interface NovoAgendamento {
  data: string;
  hora: string;
  nome: string;
  telefone: string;
  servico: string;
}

export interface Agendamento extends NovoAgendamento {
  id: number;
}

export type StatusOrdem =
  'RECEBIDA' | 'EM_DIAGNOSTICO' | 'AGUARDANDO_PECA' | 'EM_REPARO' | 'PRONTA' | 'ENTREGUE';

export interface EventoOrdem {
  id: number;
  status: StatusOrdem;
  observacao: string | null;
  momento: string;
}

export interface Acompanhamento {
  codigo: string;
  bicicleta: string;
  status: StatusOrdem;
  previsao: string | null;
  historico: EventoOrdem[];
}

export interface OrdemServico {
  id: number;
  codigo: string;
  clienteNome: string;
  bicicleta: string;
  problema: string;
  status: StatusOrdem;
  previsao: string | null;
  atualizadaEm: string;
}

export interface Peca {
  id: number;
  sku: string;
  nome: string;
  categoria: string;
  quantidade: number;
  minimo: number;
  precoUnitario: number;
}

export interface Cliente {
  id: number;
  nome: string;
  telefone: string;
  email: string | null;
}

export interface Bicicleta {
  id: number;
  marca: string;
  modelo: string;
  tipo: string;
  aro: number | null;
  cor: string | null;
}

export interface ClienteDetalhe {
  cliente: Cliente;
  bicicletas: Bicicleta[];
}

export interface ErroApi {
  status: number;
  erro: string;
  mensagem: string;
}

/** Etapas do reparo na ordem em que acontecem, com rótulos para a tela. */
export const ETAPAS_ORDEM: { status: StatusOrdem; rotulo: string }[] = [
  { status: 'RECEBIDA', rotulo: 'Recebida' },
  { status: 'EM_DIAGNOSTICO', rotulo: 'Em diagnóstico' },
  { status: 'AGUARDANDO_PECA', rotulo: 'Aguardando peça' },
  { status: 'EM_REPARO', rotulo: 'Em reparo' },
  { status: 'PRONTA', rotulo: 'Pronta para retirar' },
  { status: 'ENTREGUE', rotulo: 'Entregue' },
];

export const PROXIMAS_ETAPAS: Record<StatusOrdem, StatusOrdem[]> = {
  RECEBIDA: ['EM_DIAGNOSTICO'],
  EM_DIAGNOSTICO: ['AGUARDANDO_PECA', 'EM_REPARO'],
  AGUARDANDO_PECA: ['EM_REPARO'],
  EM_REPARO: ['AGUARDANDO_PECA', 'PRONTA'],
  PRONTA: ['ENTREGUE'],
  ENTREGUE: [],
};

export function rotuloEtapa(status: StatusOrdem): string {
  return ETAPAS_ORDEM.find((e) => e.status === status)?.rotulo ?? status;
}
