import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../shared/ui/icon';
@Component({
  selector: 'app-ajuda',
  imports: [RouterLink, Icon],
  template: ` <nav class="breadcrumb" aria-label="Caminho da página">
      <a routerLink="/">Início</a><span aria-hidden="true">/</span><span>Central de ajuda</span>
    </nav>
    <section class="intro">
      <span class="eyebrow">COMPRE COM CLAREZA</span>
      <h1>Como podemos ajudar?</h1>
      <p>
        Da escolha da peça ao acompanhamento do pedido.<br />Encontre aqui as informações para cada
        etapa.
      </p>
    </section>
    <div class="help-grid">
      <section class="panel">
        <app-icon name="box" />
        <h2>Escolha sua peça</h2>
        <details>
          <summary>Pronta entrega ou sob encomenda?</summary>
          <p>
            Pronta entrega utiliza as unidades disponíveis em estoque. Peças sob encomenda entram em
            produção após a aprovação do pagamento. A modalidade e o prazo de preparação estão na
            opção escolhida.
          </p>
        </details>
        <details>
          <summary>Como escolher material, cor e tamanho?</summary>
          <p>
            Abra o produto e selecione uma das opções de compra cadastradas. Confira a
            disponibilidade, o preço, o acabamento e os cuidados antes de adicionar ao carrinho.
          </p>
        </details>
      </section>
      <section class="panel">
        <app-icon name="cart" />
        <h2>Compra e pagamento</h2>
        <details>
          <summary>O que preciso para finalizar?</summary>
          <p>
            Crie sua conta, preencha CPF e telefone e cadastre um endereço. No carrinho, selecione o
            endereço, calcule o frete e confira o total antes de continuar para o pagamento.
          </p>
          <a routerLink="/conta">Meus dados e endereços</a>
        </details>
        <details>
          <summary>Como o pagamento é confirmado?</summary>
          <p>
            Você continua a compra no Mercado Pago. O status do pedido é atualizado após a
            confirmação do pagamento. Se acabou de pagar e ainda aparece pendente, consulte o pedido
            novamente em instantes.
          </p>
        </details>
        <details>
          <summary>Minha cotação expirou. E agora?</summary>
          <p>
            Calcule o frete novamente para obter valores e prazos atualizados. A cotação vale por 15
            minutos. O prazo da reserva é informado nos detalhes do pedido enquanto ela estiver
            ativa.
          </p>
        </details>
      </section>
      <section class="panel">
        <app-icon name="truck" />
        <h2>Produção e entrega</h2>
        <details>
          <summary>Quando meu pedido será enviado?</summary>
          <p>
            O prazo apresentado reúne preparação e transporte. Pedidos com peças sob encomenda
            aguardam a conclusão da produção; pedidos mistos são enviados juntos. A estimativa não
            equivale a uma confirmação de postagem.
          </p>
        </details>
        <details>
          <summary>Onde acompanho o pedido?</summary>
          <p>
            Em Meus pedidos você encontra pagamento, produção e entrega em etapas separadas. O
            código de rastreamento aparece quando a expedição é registrada.
          </p>
          <a routerLink="/conta/pedidos">Acompanhar meus pedidos</a>
        </details>
      </section>
      <section class="panel">
        <app-icon name="support" />
        <h2>Precisa conferir algo?</h2>
        <details>
          <summary>O checkout está indisponível</summary>
          <p>
            Se as entregas ou os pagamentos estiverem temporariamente indisponíveis, não será
            possível finalizar. Seu carrinho permanece neste navegador para tentar novamente depois.
          </p>
        </details>
        <details>
          <summary>Cancelamento e reembolso</summary>
          <p>
            Consulte as ações disponíveis no seu pedido. Quando houver reembolso, o status será
            atualizado após a confirmação do processamento. Pedidos em revisão precisam de análise
            administrativa.
          </p>
          <a routerLink="/conta/pedidos">Ver meus pedidos</a>
        </details>
      </section>
    </div>`,
  styles: [
    `
      :host {
        display: block;
        max-width: 1100px;
        margin: auto;
      }
      .intro {
        margin: 16px 0 40px;
      }
      .intro p {
        color: var(--muted);
      }
      .help-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 24px;
      }
      .panel {
        margin: 0;
      }
      .panel > app-icon {
        color: var(--blue);
        font-size: 1.5rem;
        margin-bottom: 20px;
      }
      h2 {
        font-size: 1.3rem;
      }
      details {
        border-top: 1px solid var(--line);
        padding: 16px 0;
      }
      summary {
        font-size: 0.9rem;
        font-weight: 600;
        cursor: pointer;
        min-height: 32px;
      }
      details p {
        margin: 16px 0;
        color: var(--muted);
        font-size: 0.9rem;
      }
      details a {
        color: var(--blue);
        font-size: 0.85rem;
      }
      @media (max-width: 700px) {
        .help-grid {
          grid-template-columns: 1fr;
        }
      }
    `,
  ],
})
export class Ajuda {}
