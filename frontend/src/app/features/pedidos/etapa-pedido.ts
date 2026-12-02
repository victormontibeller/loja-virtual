import { Pedido } from '../../store/models';

export function reservaVigente(pedido: Pedido, agora = Date.now()): boolean {
  return pedido.reservaAtiva && Date.parse(pedido.expiraEm) > agora;
}

export function proximaEtapaPedido(pedido: Pedido, agora = Date.now()): string {
  if (pedido.pagamento === 'ESTORNADO') return 'Reembolso integral confirmado.';
  if (pedido.pagamento === 'REEMBOLSANDO') return 'Aguarde a confirmação do reembolso.';
  if (pedido.cancelamentoSolicitado) return 'A loja está analisando o cancelamento solicitado.';
  if (pedido.pagamento === 'REVISAO') return 'A loja está revisando o pagamento.';
  if (pedido.cancelado || pedido.pagamento === 'CANCELADO') return 'O pedido foi cancelado.';
  if (pedido.pagamento === 'EXPIRADO') return 'O prazo para pagar este pedido terminou.';
  if (pedido.pagamento === 'RECUSADO') return 'O pagamento foi recusado.';
  if (pedido.pagamento === 'PENDENTE') {
    if (!reservaVigente(pedido, agora))
      return 'A reserva terminou. Atualize o pedido para consultar o pagamento.';
    return pedido.checkoutUrl
      ? 'Conclua o pagamento enquanto a reserva está ativa.'
      : 'Aguarde a atualização do pagamento.';
  }
  if (pedido.entrega === 'ENTREGUE') return 'Entrega concluída.';
  if (pedido.entrega === 'ENVIADO') return 'Acompanhe o envio pelo código de rastreamento.';
  if (pedido.pagamento === 'APROVADO') {
    if (pedido.producao === 'EM_PRODUCAO') return 'Sua peça está em produção.';
    if (pedido.producao === 'AGUARDANDO') return 'Sua peça está na fila de produção.';
    if (['CONCLUIDA', 'NAO_NECESSARIA'].includes(pedido.producao))
      return 'Aguarde a expedição do pedido.';
  }
  return 'Consulte o histórico do pedido.';
}
