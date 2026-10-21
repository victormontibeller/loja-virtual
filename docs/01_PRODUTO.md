# Produto

## Objetivo e público

A Loja 3D vende peças de impressão 3D disponíveis no catálogo, prontas ou produzidas sob encomenda. A jornada atende visitantes que exploram produtos, compradores que gerenciam suas próprias compras e administradores que mantêm catálogo e atendimento.

O visual adota uma apresentação premium com azul, imagens legíveis, navegação lateral por famílias e ações de conta, suporte e carrinho no cabeçalho. A referência Fast Shop orienta a hierarquia de busca e navegação; marca, textos e ativos continuam próprios da Loja 3D.

## Jornada de compra

1. Explorar famílias e produtos ativos, buscar e compartilhar os filtros pela URL.
2. Escolher um SKU com material, cor, tamanho, preço e modalidade explícitos.
3. Adicionar ao carrinho; autenticar; completar CPF, telefone e endereço próprio.
4. Cotar entrega e conferir subtotal, frete, prazo e total calculados pela API.
5. Criar checkout idempotente; seguir ao provedor e acompanhar o pedido.
6. Consultar separadamente pagamento, produção e entrega. O retorno do navegador não comprova pagamento.

Carrinho não reserva estoque. A cotação dura 15 minutos e a reserva começa no checkout, com duração inicial padrão de 30 minutos. Alterações no endereço ou carrinho invalidam a cotação. Cotações expiradas ou alteradas exigem novo cálculo explícito.

## Catálogo e atendimento

| Modalidade | Disponibilidade | Após pagamento |
| --- | --- | --- |
| `PRONTA_ENTREGA` | Estoque físico menos reservado | Baixa física; produção dispensada |
| `ENCOMENDA` | Limite de unidades pendentes menos pendentes atuais | Produção pode iniciar; capacidade é liberada ao concluir ou cancelar |

Modalidade do SKU é imutável. Falta de estoque não transforma pronta entrega em encomenda. Produtos sem opção vendável continuam informativos quando retornados pela API, com compra indisponível.

Pedidos guardam snapshots de preços, itens, endereço e prazos. Edições posteriores no cadastro não reescrevem a compra. Pedidos mistos só podem ser expedidos após pagamento aprovado e produção concluída ou dispensada. A expedição e o registro de rastreamento são operacionais.

Cancelamento de pedido ainda não pago libera a reserva de forma idempotente. Pedido pago segue solicitação e reembolso administrativo integral antes do envio; o provedor confirma o resultado. Pagamento tardio recupera todos os itens atomicamente ou fica em revisão para reembolso.

## Limites desta versão

Suporte em `/ajuda` explica os fluxos existentes. Não anunciar telefone, horário, chat, garantia comercial ou prazo de atendimento ainda não definidos. Imagens ausentes usam placeholder explícito; não inventar fotografias, avaliações, descontos ou quantidades de clientes.

Ficam fora desta versão: upload de STL pelo comprador, orçamento livre, subcategorias na navegação, cupons, avaliações, chat, emissão fiscal, recuperação de senha por email, reembolso parcial, devolução após entrega e compra automática de etiquetas. A homologação externa e a publicação em Linux/Hermes são entregas separadas.
