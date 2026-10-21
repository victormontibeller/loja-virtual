# Homologação externa — pendente

A execução local e as respostas controladas dos testes não equivalem a homologação das contas Mercado Pago e Correios. Nenhuma cobrança real ou consulta contratual foi efetuada nesta implementação.

## Mercado Pago

1. Configurar credenciais de teste, recebedor, ambiente, URL HTTPS de retorno e webhook no painel. O adaptador usa **Checkout Pro Orders** (`POST/GET /v1/orders`), nunca mistura Preferences/Payments.
2. Criar pedido por Pix e cartão. Conferir total incluindo frete, itens, referência e validade. Métodos não desejados são excluídos na configuração da ordem; verificar os efetivamente ofertados para a conta.
3. Validar notificações assinadas `x-signature`, `x-request-id`, `data.id`; tolerância de timestamp 10 minutos. Confirmar campos `user_id`, `currency`, `total_amount`, `total_paid_amount`, `status` da conta/versão contratada. IDs ORDTST identificam ambiente de teste quando `live_mode` não é retornado.
4. Exercitar aprovação, rejeição, retorno antes do webhook, repetição, atraso e reembolso integral. URL de retorno nunca confirma pagamento.
5. Confirmar aceitação de `expiration_time=PT30M`. O payload de criação é estável nas repetições; o vencimento local absoluto não é prorrogado. Um retry remoto tardio pode produzir validade remota posterior; a confirmação tardia sempre passa pela recuperação atômica ou revisão administrativa.
6. Conferir que reembolso consultado resulta em `refunded`. Estados/formatos inesperados não devem ser tratados como aprovação. Se a API contratada diferir, adaptar os parsers antes de habilitar vendas.

Fontes oficiais: [criar ordem](https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-orders/create-order), [notificações](https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-orders/notifications), [reembolsos](https://www.mercadopago.com.br/developers/pt/docs/checkout-pro-orders/refunds-cancellations).

## Correios

1. Confirmar habilitação de preço e prazo no contrato, serviços, token/subdelegação e CEP de origem. O token é fornecido por ambiente; renovação é operacional nesta versão.
2. Validar as bases configuráveis de homologação/produção. Manuais e contratos podem habilitar versões distintas dos endpoints.
3. Conferir peso e dimensões já embalados de cada SKU. Cada unidade é um volume separado; o custo é somado de forma conservadora. Não há algoritmo de encaixe.
4. Comparar valores/prazos do adaptador com o portal contratual, incluindo múltiplos volumes, CEP não atendido, indisponibilidade e alteração de preço na revalidação.
5. Postar operacionalmente e registrar o rastreamento. Etiquetas automáticas não estão implementadas.

Fontes oficiais: [preço](https://www.correios.com.br/atendimento/developers/manuais/manual-api-preco-1), [prazo](https://www.correios.com.br/atendimento/developers/manuais/manual-api-prazo).

## Registro de aceite

Registrar ambiente, data, serviços, tipos de pagamento, IDs de teste, evidências sem segredos e resultado de cada cenário. Até concluir este roteiro, classificar integrações como **implementadas e testadas com respostas controladas, não homologadas**.
