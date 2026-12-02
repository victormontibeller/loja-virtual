import { Component, DestroyRef, inject, input, linkedSignal, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Api, erro } from '../../store/api';
import { DadosCompraInput, Endereco, Perfil } from '../../store/models';

@Component({
  selector: 'app-form-perfil',
  imports: [FormsModule],
  styleUrls: ['../../shared/ui/forms.scss', './dados-compra.scss'],
  template: `<form #form="ngForm" (ngSubmit)="form.valid && salvar()" [attr.aria-busy]="enviando()">
    <fieldset [disabled]="bloqueado() || enviando()">
      <legend class="sr-only">Dados pessoais</legend>
      @if (!paraCompra()) {
        <label
          >Nome<input
            name="nome"
            [(ngModel)]="campos().nome"
            required
            minlength="3"
            maxlength="100"
            autocomplete="name"
        /></label>
        <label
          >Email<input type="email" [value]="perfil().email" readonly autocomplete="email"
        /></label>
      }
      <label
        >CPF<input
          name="cpf"
          [(ngModel)]="campos().cpf"
          [required]="paraCompra()"
          #cpf="ngModel"
          [pattern]="formatoCpf"
          [attr.aria-invalid]="(cpf.invalid && (cpf.dirty || cpf.touched)) || null"
          [attr.aria-describedby]="cpf.invalid && (cpf.dirty || cpf.touched) ? 'cpf-erro' : null"
          inputmode="numeric"
          placeholder="000.000.000-00"
      /></label>
      @if (cpf.invalid && (cpf.dirty || cpf.touched)) {
        <p id="cpf-erro" class="field-error">Informe os 11 dígitos do CPF, com ou sem pontuação.</p>
      }
      <label
        >Telefone<input
          name="telefone"
          [(ngModel)]="campos().telefone"
          [required]="paraCompra()"
          #telefone="ngModel"
          [pattern]="formatoTelefone"
          [attr.aria-invalid]="(telefone.invalid && (telefone.dirty || telefone.touched)) || null"
          [attr.aria-describedby]="
            telefone.invalid && (telefone.dirty || telefone.touched) ? 'telefone-erro' : null
          "
          type="tel"
          autocomplete="tel"
          placeholder="DDD e número"
      /></label>
      @if (telefone.invalid && (telefone.dirty || telefone.touched)) {
        <p id="telefone-erro" class="field-error">Informe de 10 a 15 dígitos, incluindo o DDD.</p>
      }
      @if (!paraCompra()) {
        <p class="muted">CPF e telefone são necessários antes de finalizar a compra.</p>
      }
      <p class="error" role="alert">{{ falha() }}</p>
      <button [disabled]="form.invalid || bloqueado() || enviando()">
        {{ enviando() ? 'Salvando…' : 'Salvar dados' }}
      </button>
    </fieldset>
  </form>`,
})
export class FormPerfil {
  readonly formatoCpf = '(?:[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2})';
  readonly formatoTelefone = '(?=(?:\\D*\\d){10,15}\\D*$)\\+?[0-9\\(\\) \\-]+';
  perfil = input.required<Perfil>();
  paraCompra = input(false);
  bloqueado = input(false);
  ocupado = output<boolean>();
  salvo = output<Perfil>();
  campos = linkedSignal(() => {
    const { nome, cpf, telefone } = this.perfil();
    return { nome, cpf, telefone };
  });
  enviando = signal(false);
  falha = signal('');
  private api = inject(Api);
  private destroyRef = inject(DestroyRef);

  salvar() {
    if (this.enviando() || this.bloqueado()) return;
    this.enviando.set(true);
    this.ocupado.emit(true);
    this.falha.set('');
    const { nome, cpf, telefone } = this.campos();
    const contato: DadosCompraInput = {
      cpf: (cpf ?? '').replace(/\D/g, ''),
      telefone: (telefone ?? '').replace(/\D/g, ''),
    };
    const requisicao = this.paraCompra()
      ? this.api.put<Perfil>('/me/dados-compra', contato)
      : this.api.put<Perfil>('/me', {
          nome,
          cpf: contato.cpf || null,
          telefone: contato.telefone || null,
        });
    requisicao.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (perfil) => {
        this.enviando.set(false);
        this.ocupado.emit(false);
        this.salvo.emit(perfil);
      },
      error: (e) => {
        this.enviando.set(false);
        this.ocupado.emit(false);
        this.falha.set(erro(e));
      },
    });
  }
}

function camposEndereco(endereco: Endereco | null) {
  if (endereco) {
    const { logradouro, numero, complemento, bairro, cidade, estado, cep } = endereco;
    return { logradouro, numero, complemento, bairro, cidade, estado, cep };
  }
  return {
    logradouro: '',
    numero: '',
    complemento: '',
    bairro: '',
    cidade: '',
    estado: '',
    cep: '',
  };
}

@Component({
  selector: 'app-form-endereco',
  imports: [FormsModule],
  styleUrls: ['../../shared/ui/forms.scss', './dados-compra.scss'],
  template: `<form #form="ngForm" (ngSubmit)="form.valid && salvar()" [attr.aria-busy]="enviando()">
    <fieldset [disabled]="bloqueado() || enviando()">
      <legend class="sr-only">Endereço de entrega</legend>
      <label
        >CEP<input
          name="cep"
          [(ngModel)]="campos().cep"
          required
          #cep="ngModel"
          [pattern]="formatoCep"
          [attr.aria-invalid]="(cep.invalid && (cep.dirty || cep.touched)) || null"
          [attr.aria-describedby]="cep.invalid && (cep.dirty || cep.touched) ? 'cep-erro' : null"
          inputmode="numeric"
          autocomplete="postal-code"
      /></label>
      @if (cep.invalid && (cep.dirty || cep.touched)) {
        <p id="cep-erro" class="field-error">Informe os oito dígitos do CEP, com ou sem hífen.</p>
      }
      <label
        >Logradouro<input
          name="logradouro"
          [(ngModel)]="campos().logradouro"
          required
          maxlength="150"
      /></label>
      <div class="two-columns">
        <label
          >Número<input name="numero" [(ngModel)]="campos().numero" required maxlength="10"
        /></label>
        <label
          >Complemento<input name="complemento" [(ngModel)]="campos().complemento" maxlength="100"
        /></label>
      </div>
      <label
        >Bairro<input name="bairro" [(ngModel)]="campos().bairro" required maxlength="100"
      /></label>
      <div class="two-columns">
        <label
          >Cidade<input
            name="cidade"
            [(ngModel)]="campos().cidade"
            required
            maxlength="100"
            autocomplete="address-level2"
        /></label>
        <label
          >Estado (UF)<input
            name="estado"
            [(ngModel)]="campos().estado"
            required
            pattern="[A-Z]{2}"
            autocapitalize="characters"
            maxlength="2"
            autocomplete="address-level1"
        /></label>
      </div>
      <p class="error" role="alert">{{ falha() }}</p>
      <div class="actions">
        <button [disabled]="form.invalid || bloqueado() || enviando()">
          {{ enviando() ? 'Salvando…' : 'Salvar endereço' }}
        </button>
        @if (podeCancelar()) {
          <button type="button" class="secondary" (click)="cancelado.emit()">
            Cancelar edição
          </button>
        }
      </div>
    </fieldset>
  </form>`,
})
export class FormEndereco {
  readonly formatoCep = '[0-9]{5}-?[0-9]{3}';
  endereco = input<Endereco | null>(null);
  podeCancelar = input(false);
  bloqueado = input(false);
  ocupado = output<boolean>();
  salvo = output<Endereco>();
  cancelado = output<void>();
  campos = linkedSignal(() => camposEndereco(this.endereco()));
  falha = signal('');
  enviando = signal(false);
  private api = inject(Api);
  private destroyRef = inject(DestroyRef);

  salvar() {
    if (this.enviando() || this.bloqueado()) return;
    this.enviando.set(true);
    this.ocupado.emit(true);
    this.falha.set('');
    const atual = this.endereco();
    const dados = { ...this.campos(), cep: this.campos().cep.replace('-', '') };
    const req = atual
      ? this.api.put<Endereco>('/me/enderecos/' + atual.id, dados)
      : this.api.post<Endereco>('/me/enderecos', dados);
    req.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (e) => {
        this.campos.set(camposEndereco(null));
        this.enviando.set(false);
        this.ocupado.emit(false);
        this.salvo.emit(e);
      },
      error: (e) => {
        this.enviando.set(false);
        this.ocupado.emit(false);
        this.falha.set(erro(e));
      },
    });
  }
}
