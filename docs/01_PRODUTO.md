# Produto

## Objetivo e público

A Loja 3D vende peças de impressão 3D disponíveis no catálogo, prontas ou produzidas sob encomenda. A jornada atende visitantes que exploram produtos, compradores que gerenciam suas próprias compras e administradores que mantêm catálogo e atendimento.

O visual adota uma apresentação premium com azul, imagens legíveis, navegação lateral por famílias e ações de conta, suporte e carrinho no cabeçalho. A referência Fast Shop orienta a hierarquia de busca e navegação; marca, textos e ativos continuam próprios da Loja 3D.

## Jornada de compra

1. Encontrar produtos ativos por nome, família, modalidade e disponibilidade. Ordenar por nome e compartilhar os filtros pela URL.
2. Escolher uma variação por material, cor e tamanho. A ficha exibe suas fotos e medidas reais quando cadastradas. O cliente pode copiar ou compartilhar um link que abre a mesma opção.
3. Antes de entrar na conta, informar o CEP para estimar frete, preparação e entrega da quantidade selecionada.
4. Adicionar ao carrinho, entrar na conta e completar CPF, telefone e endereço próprio na etapa de entrega. O endereço criado ou editado fica selecionado.
5. Cotar a entrega do carrinho completo e conferir subtotal, frete, prazo e total calculados pela API.
6. Criar o checkout idempotente, seguir ao provedor e acompanhar o pedido.
7. Abrir o último pedido em Minha conta, conferir o próximo passo e consultar separadamente pagamento, produção e entrega. O retorno do navegador não comprova pagamento.

A estimativa por CEP consulta os serviços disponíveis para aquela variação e quantidade. O checkout usa a cotação vinculada ao endereço e aos itens da compra. Carrinho não reserva estoque. A cotação dura 15 minutos e a reserva começa no checkout, com duração inicial padrão de 30 minutos. Alterações no endereço ou carrinho invalidam a cotação. Cotações expiradas ou alteradas exigem novo cálculo explícito.

## Catálogo e atendimento

| Modalidade | Disponibilidade | Após pagamento |
| --- | --- | --- |
| `PRONTA_ENTREGA` | Estoque físico menos reservado | Baixa física; produção dispensada |
| `ENCOMENDA` | Limite de unidades pendentes menos pendentes atuais | Produção pode iniciar; capacidade é liberada ao concluir ou cancelar |

Cada SKU pode ter até oito fotos próprias e três medidas da peça sem embalagem. A primeira foto da galeria representa a variação no compartilhamento. Uma opção sem fotos próprias usa a galeria geral do produto. A loja conserva as medidas embaladas separadamente para o cálculo do frete.

Modalidade do SKU é imutável. Falta de estoque não transforma pronta entrega em encomenda. Produtos sem opção vendável continuam informativos quando retornados pela API, com compra indisponível.

Pedidos guardam snapshots de preços, itens, endereço e prazos. Edições posteriores no cadastro não reescrevem a compra. Pedidos mistos só podem ser expedidos após pagamento aprovado e produção concluída ou dispensada. A expedição e o registro de rastreamento são operacionais.

Cancelamento de pedido ainda não pago libera a reserva de forma idempotente. Pedido pago segue solicitação e reembolso administrativo integral antes do envio; o provedor confirma o resultado. Pagamento tardio recupera todos os itens atomicamente ou fica em revisão para reembolso.

## Rotina da loja

O administrador entra pelo painel de pendências. Cada total abre os pedidos correspondentes, inclusive os acumulados em dias anteriores. A produção reúne encomendas pagas em fila ou em andamento. A expedição reúne pedidos liberados para envio. A análise reúne pagamentos em revisão e pedidos pagos com cancelamento solicitado. Após uma ação, o operador pode voltar à fila e à página que estava consultando.

## Recuperação de acesso

Clientes e administradores podem usar “Esqueci minha senha” no login. A solicitação informa a mesma mensagem para qualquer email válido, sem revelar se existe uma conta. Quando há uma conta e o envio está configurado, ela recebe pelo Resend um link de uso único, válido por 30 minutos. A confirmação exige nova senha e sua repetição; administradores mantêm o mínimo de 12 caracteres, clientes de 10, ambos limitados a 72 bytes UTF-8.

Concluir a troca invalida os demais links de recuperação e as sessões anteriores. O usuário volta a entrar com a nova senha e recebe um aviso de alteração por email. Carrinho e tentativas de checkout são preservados. Recarregar a página de redefinição exige reabrir o link recebido, pois o token fica somente na memória da tela.

Sem configuração de envio, o fluxo informa indisponibilidade. A aceitação da solicitação não comprova entrega na caixa postal. Domínio/remetente e entrega real pelo Resend precisam da [homologação externa](homologacao.md).

## Limites desta versão

Suporte em `/ajuda` explica os fluxos existentes. Não anunciar telefone, horário, chat, garantia comercial ou prazo de atendimento ainda não definidos. Imagens ausentes usam placeholder explícito; não inventar fotografias, avaliações, descontos ou quantidades de clientes.

Ficam fora desta versão: upload de STL pelo comprador, orçamento livre, subcategorias na navegação, cupons, avaliações, chat, emissão fiscal, reembolso parcial, devolução após entrega e compra automática de etiquetas. A homologação externa e a publicação em Linux/Hermes são entregas separadas.
