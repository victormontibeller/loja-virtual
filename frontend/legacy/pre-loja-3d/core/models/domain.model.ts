export type Status = 'ATIVO' | 'INATIVO' | 'BLOQUEADO';
export type TipoEndereco = 'ENTREGA' | 'COBRANCA';
export type StatusPedido = 'PENDENTE' | 'CONFIRMADO' | 'ENVIADO' | 'ENTREGUE' | 'CANCELADO';
export type StatusPagamento = 'PENDENTE' | 'APROVADO' | 'RECUSADO' | 'ESTORNADO';
export type FormaPagamento = 'CARTAO_CREDITO' | 'CARTAO_DEBITO' | 'BOLETO' | 'PIX';

export interface EnderecoDTO {
  id?: number;
  logradouro: string;
  numero: string;
  complemento?: string;
  bairro: string;
  cidade: string;
  estado: string;
  cep: string;
  dataCadastro?: string;
  status: Status;
  tipo: TipoEndereco;
  clienteId: number;
}

export interface ClienteDTO {
  id?: number;
  nome: string;
  cpfCnpj: string;
  email: string;
  telefone: string;
  dataCadastro?: string;
  dataNascimento: string;
  status: Status;
  enderecos?: EnderecoDTO[];
}

export interface FamiliaDTO {
  id?: number;
  codigo: string;
  descricao: string;
  dataCadastro?: string;
  status: Status;
  paiId?: number | null;
  filhos?: FamiliaDTO[];
}

export interface ProdutoDTO {
  id?: number;
  codigo: string;
  descricao: string;
  preco: number;
  dataCadastro?: string;
  status: Status;
  familiaId: number;
}

export interface ItemPedidoDTO {
  id?: number;
  produtoId: number;
  descricaoProduto?: string;
  quantidade: number;
  precoUnitario?: number;
  subtotal?: number;
}

export interface PedidoDTO {
  id?: number;
  codigo?: string;
  clienteId: number;
  nomeCliente?: string;
  enderecoEntregaId: number;
  itens: ItemPedidoDTO[];
  statusPedido?: StatusPedido;
  dataPedido?: string;
  valorTotal?: number;
  observacao?: string;
}

export interface PagamentoDTO {
  id?: number;
  pedidoId: number;
  formaPagamento: FormaPagamento;
  statusPagamento?: StatusPagamento;
  valor?: number;
  dataPagamento?: string;
}

