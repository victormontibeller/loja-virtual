# Homologação externa — pendente

A execução local e as respostas controladas dos testes não equivalem a homologação das contas Mercado Pago, Correios ou Resend. Nenhuma cobrança real, consulta contratual ou entrega real de recuperação de senha é comprovada por esta documentação. O domínio/remetente Resend ainda precisa ser configurado e verificado.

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

## Resend — recuperação de senha

1. Adicionar ao Resend um domínio ou subdomínio de envio de propriedade da loja. Publicar os registros DNS de verificação informados pelo painel e aguardar status verificado. Definir o remetente em `RESEND_FROM`; não usar endereço pessoal de provedor público como se pertencesse ao domínio.
2. Criar uma chave com permissão de envio e configurar `RESEND_API_KEY`, a chave AES independente `RECUPERACAO_EMAIL_CHAVE` (64 caracteres hexadecimais) e `FRONTEND_URL` HTTPS no ambiente do backend. Não publicar segredos nem coletá-los em capturas de tela ou evidências.
3. Desativar rastreamento de cliques e aberturas no domínio usado por emails de recuperação. Conferir no email recebido que o link aponta à origem configurada com `/redefinir-senha#token=...`, preservando o fragmento e sem reescrita pelo Resend.
4. Com uma conta de teste e uma caixa postal controlada, solicitar recuperação pela tela e registrar a chegada, o remetente e os estados de entrega no Resend. A resposta `202` e a aceitação pela API de envio não bastam para comprovar chegada na caixa postal. Conferir também a pasta de spam e os resultados de autenticação do domínio.
5. Abrir o link, verificar retirada do fragmento e definir a nova senha. Confirmar senha antiga rejeitada, nova aceita, JWT anterior revogado, aviso de alteração recebido e ausência de login automático. Repetir com ADMIN sem cliente associado, preservando mínimo de 12 caracteres.
6. Exercitar link expirado/usado, dois links recebidos fora de ordem e pedido repetido dentro dos limites. A primeira redefinição bem-sucedida invalida todos os links anteriores. Validar que carrinho e tentativa de checkout permanecem recuperáveis após novo login.
7. Exercitar falhas/retries em ambiente controlado, conferindo `Idempotency-Key` estável e ausência de duplicatas por retry. Não provocar indisponibilidade ou abuso no serviço real para verificar rate limiting. Confirmar códigos seguros e payloads removidos após conclusão/expiração, sem exportar o conteúdo da fila.
8. Registrar data, ambiente, versão, domínio/remetente, identificador do email no provedor e resultado de cada cenário. Redigir ou ocultar token e dados pessoais em qualquer evidência. Só declarar entrega real homologada após concluir este roteiro.

Fontes oficiais: [domínios verificados](https://resend.com/docs/dashboard/domains/introduction), [envio de email](https://resend.com/docs/api-reference/emails/send-email) e [idempotência](https://resend.com/docs/dashboard/emails/idempotency-keys).

## Registro de aceite

Registrar ambiente, data, serviços, tipos de pagamento, IDs de teste, evidências sem segredos e resultado de cada cenário. Até concluir este roteiro, classificar integrações como **implementadas e testadas com respostas controladas, não homologadas**.
