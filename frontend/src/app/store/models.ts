export interface Pagina<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface Familia {
  id: number;
  codigo: string;
  descricao: string;
  ativo: boolean;
}
export interface Sku {
  id: number;
  versao: number;
  codigo: string;
  material: string;
  cor: string;
  tamanho: string;
  preco: number;
  modalidade: 'PRONTA_ENTREGA' | 'ENCOMENDA';
  ativo: boolean;
  disponivel: number;
  estoque: number;
  reservado: number;
  pendentes: number;
  limitePendentes: number;
  limitePorPedido: number;
  prazoProducao: number;
  pesoGramas: number;
  comprimentoCm: number;
  larguraCm: number;
  alturaCm: number;
  imagens: string[];
  comprimentoPecaCm: number | null;
  larguraPecaCm: number | null;
  alturaPecaCm: number | null;
}
export interface Produto {
  id: number;
  versao: number;
  codigo: string;
  slug: string;
  nome: string;
  descricao: string;
  cuidados: string;
  acabamento: string;
  familiaId: number;
  familia: string;
  ativo: boolean;
  imagens: string[];
  skus: Sku[];
}
export interface Perfil {
  id: number;
  nome: string;
  email: string;
  cpf: string | null;
  telefone: string | null;
}
export interface DadosCompraInput {
  cpf: string;
  telefone: string;
}
export interface Endereco {
  id: number;
  logradouro: string;
  numero: string;
  complemento: string;
  bairro: string;
  cidade: string;
  estado: string;
  cep: string;
}
export interface Cotacao {
  referencia: string;
  subtotal: number;
  total: number;
  servico: string;
  valor: number;
  prazoDias: number;
  prazoPreparacao: number;
  entregaEstimada: string;
  expiraEm: string;
}
export interface Item {
  skuId: number;
  descricao: string;
  modalidade: string;
  quantidade: number;
  precoUnitario: number;
  subtotal: number;
}
export interface Pedido {
  id: number;
  codigo: string;
  enderecoSnapshot: string;
  subtotal: number;
  frete: number;
  total: number;
  servicoFrete: string;
  prazoPreparacao: number;
  prazoTransito: number;
  entregaEstimada: string;
  criadoEm: string;
  expiraEm: string;
  reservaAtiva: boolean;
  pagamento: string;
  producao: string;
  entrega: string;
  cancelado: boolean;
  cancelamentoSolicitado: boolean;
  rastreamento: string | null;
  checkoutUrl: string | null;
  itens: Item[];
  historico: { acao: string; criadoEm: string }[];
}
export interface Token {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  role: 'ADMIN' | 'USER';
  clienteId: number | null;
}
export interface RecuperacaoSenhaInput {
  email: string;
}
export interface RecuperacaoSenhaResponse {
  message: string;
}
export interface RedefinicaoSenhaInput {
  token: string;
  password: string;
}
export interface LinhaCarrinho {
  imagem?: string;
  skuId: number;
  slug: string;
  nome: string;
  opcao: string;
  preco: number;
  modalidade: string;
  quantidade: number;
  limite: number;
}
