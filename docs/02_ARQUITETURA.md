# Arquitetura

## Componentes e limites

Backend monolítico em Java 21/Spring Boot 4.1.1 em `backend/`; frontend Angular 21.2/Node 24 em `frontend/`. Ambos compartilham o mesmo repositório e a documentação em `docs/`, mantendo builds e dependências próprios, conforme o [ADR 0006](adr/0006-monorepo.md). PostgreSQL 18 é usado em desenvolvimento, teste e produção. Flyway mantém o esquema; Hibernate apenas valida. A organização dos diretórios não altera API, banco ou comportamento.

```mermaid
flowchart LR
    UI["Angular: shell + features + componentes"] --> API["Controllers REST /api"]
    API --> S["Services e orquestradores"]
    S --> R["Repositories JPA"]
    R --> PG[("PostgreSQL 18")]
    S --> M["Mapper estático / records"]
    S --> G["PagamentoGateway / FreteGateway"]
    G --> MP["Mercado Pago"]
    G --> C["Correios"]
    J["Job de conciliação"] --> S
    S --> FS["Imagens em MEDIA_DIR"]
```

Controllers validam e traduzem HTTP; services aplicam regras, autorização e transações; repositories persistem; entidades não são contratos de entrada. Mapper não busca dados nem acessa repositories. Leituras usam transações `readOnly=true`; escritas são transacionais.

Orquestradores como checkout e pagamento chamam serviços de transação separados. HTTP aos provedores ocorre fora das transações para não manter locks enquanto aguarda rede. Cotação captura contexto, consulta frete e o checkout verifica novamente hashes, validade, estoque e propriedade no commit.

## Checkout

```mermaid
sequenceDiagram
    participant UI as Comprador
    participant API as CheckoutService
    participant TX as Serviços transacionais
    participant F as FreteGateway
    participant P as PagamentoGateway
    UI->>API: cotacaoId + enderecoId + itens + Idempotency-Key
    API->>TX: consultar repetição da chave
    alt compra nova
        API->>F: revalidar oferta fora da transação
        API->>TX: validar contexto e reservar atomicamente
        TX-->>API: pedido e tentativa persistidos
    end
    API->>TX: obter tentativa e lease para envio
    API->>P: criar ordem com referência/chave estáveis
    API->>TX: persistir resultado ou falha
    API-->>UI: pedido e URL de pagamento, quando disponível
```

Timeout não apaga a tentativa. Nova chamada com chave e conteúdo idênticos recupera a mesma compra; chave reutilizada com conteúdo diferente gera conflito. O job retoma tentativas persistidas.

## Confirmação financeira

```mermaid
sequenceDiagram
    participant MP as Provedor
    participant W as WebhookService
    participant DB as Eventos persistidos
    participant J as Conciliação
    participant TX as PagamentoTransacaoService
    MP->>W: notificação assinada
    W->>W: validar assinatura e timestamp
    W->>DB: registrar evento deduplicado
    J->>DB: carregar eventos e tentativas pendentes
    J->>MP: consultar Orders fora da transação
    MP-->>J: situação verificada
    J->>TX: aplicar referência, recebedor, moeda, valor e ambiente
    TX->>TX: locks tentativa → pedido → SKUs
    TX->>TX: confirmar ou recuperar reserva / colocar em revisão
```

O corpo cru do webhook e o retorno da página do provedor não alteram o pagamento. Eventos atrasados não regridem pagamento aprovado ou estornado. Reembolso usa chave persistida e só é concluído após consulta do provedor.

## Atendimento

```mermaid
flowchart TD
    P["Pagamento aprovado"] --> M{"Tem encomenda?"}
    M -->|Sim| A["Produção aguardando"]
    A --> B["Em produção"]
    B --> C["Produção concluída / liberar capacidade"]
    M -->|Não| D["Produção dispensada"]
    C --> E["Expedição com rastreamento"]
    D --> E
    E --> F["Entrega confirmada"]
    P -->|Antes do envio| R["Solicitação de reembolso"]
    R --> Q["Consulta confirma estorno e cancelamento"]
```

O diagrama resume a jornada; guards de estado em services continuam obrigatórios, inclusive em chamadas repetidas ou concorrentes.

## Frontend

O shell concentra cabeçalho, menu de famílias e navegação administrativa. Sob `frontend/src/app/`, páginas ficam em `features/`; `store/` mantém serviços de API, sessão, catálogo compartilhado, carrinho e modelos. Componentes visuais compartilhados não implementam autorização ou regras financeiras.

A URL é a fonte dos filtros do catálogo. A leitura de famílias é compartilhada; buscas em curso são canceladas quando o filtro muda. O token fica em `sessionStorage`, e o interceptor só o envia para a origem e o caminho da API. Guards e ocultação de ações ajudam a navegação; a autorização definitiva está no backend.
