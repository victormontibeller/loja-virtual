import { Component, inject, Inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormControl,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { NgTemplateOutlet } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { Api, erro } from '../../../store/api';
import { Produto, Familia } from '../../../store/models';
import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
@Component({
  selector: 'app-produto-form-dialog',
  styleUrls: ['../../../shared/ui/forms.scss', './produto-form-dialog.component.scss'],
  imports: [ReactiveFormsModule, MatDialogModule, NgTemplateOutlet],
  template: `<h2 mat-dialog-title>{{ data ? 'Editar produto' : 'Novo produto' }}</h2>
    <mat-dialog-content
      ><form [formGroup]="form" class="editor" [attr.aria-busy]="busy()">
        <p class="muted editor-description">
          Defina as características da peça e suas opções de compra. Cada opção mantém sua
          modalidade após o cadastro.
        </p>
        <fieldset>
          <legend>Identificação da peça</legend>
          <div class="two-columns">
            <label>Código<input formControlName="codigo" /></label
            ><label>Slug<input formControlName="slug" placeholder="nome-da-peca" /></label>
          </div>
          <label>Nome<input formControlName="nome" /></label
          ><label>Descrição<textarea formControlName="descricao" rows="3"></textarea></label>
          <div class="two-columns">
            <label
              >Família<select formControlName="familiaId">
                <option [ngValue]="0">Selecione uma família</option>
                @for (f of familias(); track f.id) {
                  <option [ngValue]="f.id">{{ f.descricao }}</option>
                }
              </select></label
            ><label class="check"
              ><input type="checkbox" formControlName="ativo" />Produto ativo</label
            >
          </div>
          <label>Acabamento<input formControlName="acabamento" /></label
          ><label>Cuidados<input formControlName="cuidados" /></label>
        </fieldset>
        <ng-template #galeria let-controle let-titulo="titulo">
          <label
            >{{ titulo }} (PNG ou JPEG, até 5 MB por foto)
            <input
              type="file"
              accept="image/png,image/jpeg"
              [disabled]="busy() || controle.value.length >= 8"
              (change)="upload($event, controle)"
            />
          </label>
          @if (controle.value.length) {
            <ol class="thumbnails" [attr.aria-label]="titulo">
              @for (img of controle.value; track $index; let posicao = $index) {
                <li>
                  <img
                    [src]="api.image(img, 'miniatura')"
                    [alt]="titulo + ', foto ' + (posicao + 1)"
                  />
                  @if (posicao > 0) {
                    <button
                      type="button"
                      class="link"
                      [disabled]="busy()"
                      [attr.aria-label]="'Mover foto ' + (posicao + 1) + ' para a posição anterior'"
                      (click)="adiantarImagem(controle, posicao)"
                    >
                      Mover antes
                    </button>
                  }
                  <button
                    type="button"
                    class="link"
                    [disabled]="busy()"
                    [attr.aria-label]="'Remover foto ' + (posicao + 1) + ' de ' + titulo"
                    (click)="removerImagem(controle, posicao)"
                  >
                    Remover
                  </button>
                </li>
              }
            </ol>
          }
        </ng-template>
        <fieldset>
          <legend>Galeria do produto</legend>
          <ng-container
            *ngTemplateOutlet="
              galeria;
              context: {
                $implicit: form.controls.imagens,
                titulo: 'Fotos gerais do produto',
              }
            "
          />
        </fieldset>
        <h3>Opções de compra / SKUs</h3>
        <div formArrayName="skus">
          @for (s of skus.controls; track s; let i = $index) {
            <details
              [formGroupName]="i"
              class="sku-editor"
              [open]="i === 0 || !s.controls.id.value"
            >
              <summary>
                Opção {{ i + 1
                }}{{ s.controls.codigo.value ? ' · ' + s.controls.codigo.value : '' }}
              </summary>
              <fieldset>
                <legend>Variação e preço</legend>
                <div class="two-columns">
                  <label>Código<input formControlName="codigo" /></label
                  ><label
                    >Modalidade<select formControlName="modalidade">
                      <option value="PRONTA_ENTREGA">Pronta entrega</option>
                      <option value="ENCOMENDA">Sob encomenda</option>
                    </select></label
                  ><label>Material<input formControlName="material" /></label
                  ><label>Cor<input formControlName="cor" /></label
                  ><label>Tamanho da opção<input formControlName="tamanho" /></label
                  ><label
                    >Preço (R$)<input type="number" step="0.01" formControlName="preco"
                  /></label>
                </div>
                <label class="check"
                  ><input type="checkbox" formControlName="ativo" />Opção ativa</label
                >
              </fieldset>
              <fieldset>
                <legend>Disponibilidade</legend>
                <div class="two-columns">
                  @if (s.controls.modalidade.value === 'PRONTA_ENTREGA') {
                    <label>Saldo físico<input type="number" formControlName="estoque" /></label>
                  } @else {
                    <label
                      >Capacidade pendente<input type="number" formControlName="limitePendentes"
                    /></label>
                    <label
                      >Produção (dias úteis)<input type="number" formControlName="prazoProducao"
                    /></label>
                  }
                  <label
                    >Limite por pedido<input type="number" formControlName="limitePorPedido"
                  /></label>
                </div>
              </fieldset>
              <fieldset>
                <legend>Embalagem para frete</legend>
                <div class="two-columns">
                  <label
                    >Peso embalado (g)<input type="number" formControlName="pesoGramas" /></label
                  ><label
                    >Comprimento embalado (cm)<input
                      type="number"
                      formControlName="comprimentoCm" /></label
                  ><label
                    >Largura embalada (cm)<input type="number" formControlName="larguraCm" /></label
                  ><label
                    >Altura embalada (cm)<input type="number" formControlName="alturaCm"
                  /></label>
                </div>
              </fieldset>
              <fieldset>
                <legend>Medidas da peça sem embalagem (opcionais)</legend>
                <div class="two-columns">
                  <label
                    >Comprimento (cm)<input
                      type="number"
                      min="0.01"
                      max="9999.99"
                      step="0.01"
                      formControlName="comprimentoPecaCm"
                  /></label>
                  <label
                    >Largura (cm)<input
                      type="number"
                      min="0.01"
                      max="9999.99"
                      step="0.01"
                      formControlName="larguraPecaCm"
                  /></label>
                  <label
                    >Altura (cm)<input
                      type="number"
                      min="0.01"
                      max="9999.99"
                      step="0.01"
                      formControlName="alturaPecaCm"
                  /></label>
                </div>
                @if (s.hasError('medidasIncompletas')) {
                  <p class="notice">Informe as três medidas ou deixe todas em branco.</p>
                }
              </fieldset>
              <fieldset>
                <legend>Galeria da variação</legend>
                <ng-container
                  *ngTemplateOutlet="
                    galeria;
                    context: {
                      $implicit: s.controls.imagens,
                      titulo: 'Fotos da opção ' + (i + 1),
                    }
                  "
                />
                <p class="muted">Sem fotos próprias, esta opção usa as fotos gerais do produto.</p>
              </fieldset>
              <button
                type="button"
                class="link"
                [disabled]="busy()"
                (click)="skus.removeAt(i)"
                [attr.aria-label]="'Remover opção ' + (i + 1)"
              >
                Remover opção
              </button>
            </details>
          }
        </div>
        <button
          type="button"
          class="secondary"
          [disabled]="busy() || skus.length >= 30"
          (click)="adicionar()"
        >
          Adicionar opção
        </button>
        @if (form.invalid && form.dirty) {
          <p class="notice">
            Preencha os campos obrigatórios e confira os valores das opções para salvar.
          </p>
        }
        @if (busy()) {
          <p role="status">Aguarde a conclusão da gravação antes de fechar.</p>
        }
      </form></mat-dialog-content
    ><mat-dialog-actions align="end"
      ><p class="error" role="alert">{{ error() }}</p>
      <button class="secondary" mat-dialog-close [disabled]="busy()">Cancelar</button
      ><button
        (click)="salvar()"
        [disabled]="busy() || conflito() || form.invalid || skus.length === 0"
      >
        {{ busy() ? 'Salvando…' : 'Salvar produto' }}
      </button></mat-dialog-actions
    >`,
})
export class ProdutoFormDialogComponent {
  api = inject(Api);
  fb = inject(FormBuilder);
  ref = inject(MatDialogRef<ProdutoFormDialogComponent>);
  familias = signal<Familia[]>([]);
  busy = signal(false);
  conflito = signal(false);
  error = signal('');
  form = this.fb.group({
    versao: [null as number | null],
    codigo: ['', Validators.required],
    slug: ['', [Validators.required, Validators.pattern('[a-z0-9]+(?:-[a-z0-9]+)*')]],
    nome: ['', Validators.required],
    descricao: ['', Validators.required],
    familiaId: [0, Validators.min(1)],
    ativo: [true],
    acabamento: [''],
    cuidados: [''],
    imagens: this.fb.nonNullable.control<string[]>([]),
    skus: this.fb.array<ReturnType<ProdutoFormDialogComponent['grupo']>>([]),
  });
  get skus() {
    return this.form.controls.skus;
  }
  constructor(@Inject(MAT_DIALOG_DATA) public data: Produto | null) {
    this.api
      .get<Familia[]>('/admin/familias')
      .subscribe({ next: (f) => this.familias.set(f), error: (e) => this.error.set(erro(e)) });
    if (data) {
      this.form.patchValue(data);
      data.skus.forEach((s) => {
        const g = this.grupo();
        g.patchValue(s);
        g.controls.modalidade.disable();
        this.skus.push(g);
      });
    } else this.adicionar();
  }
  grupo() {
    return this.fb.group(
      {
        id: [null as number | null],
        versao: [null as number | null],
        codigo: ['', Validators.required],
        material: ['PLA', Validators.required],
        cor: ['', Validators.required],
        tamanho: ['', Validators.required],
        preco: [1, [Validators.required, Validators.min(0.01)]],
        modalidade: ['PRONTA_ENTREGA'],
        ativo: [true],
        estoque: [0, Validators.min(0)],
        limitePendentes: [20, Validators.min(0)],
        limitePorPedido: [5, [Validators.min(1), Validators.max(100)]],
        prazoProducao: [5, [Validators.min(0), Validators.max(90)]],
        pesoGramas: [250, [Validators.min(1), Validators.max(30000)]],
        comprimentoCm: [18, [Validators.min(1), Validators.max(100)]],
        larguraCm: [18, [Validators.min(1), Validators.max(100)]],
        alturaCm: [15, [Validators.min(1), Validators.max(100)]],
        imagens: this.fb.nonNullable.control<string[]>([]),
        comprimentoPecaCm: this.medida(),
        larguraPecaCm: this.medida(),
        alturaPecaCm: this.medida(),
      },
      { validators: medidasCompletas },
    );
  }
  private medida() {
    return this.fb.control<number | null>(null, [
      Validators.min(0.01),
      Validators.max(9999.99),
      Validators.pattern(/^\d+(\.\d{1,2})?$/),
    ]);
  }
  adicionar() {
    if (this.skus.length < 30) this.skus.push(this.grupo());
  }
  removerImagem(controle: FormControl<string[]>, posicao: number) {
    if (this.busy()) return;
    controle.setValue(controle.value.filter((_, i) => i !== posicao));
    controle.markAsDirty();
  }
  adiantarImagem(controle: FormControl<string[]>, posicao: number) {
    if (this.busy() || posicao < 1 || posicao >= controle.value.length) return;
    const fotos = [...controle.value];
    [fotos[posicao - 1], fotos[posicao]] = [fotos[posicao], fotos[posicao - 1]];
    controle.setValue(fotos);
    controle.markAsDirty();
  }
  upload(event: Event, controle: FormControl<string[]>) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || this.busy()) return;
    this.error.set('');
    if (!['image/png', 'image/jpeg'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      this.error.set('Escolha uma imagem PNG ou JPEG de até 5 MB.');
      return;
    }
    if (controle.value.length >= 8) {
      this.error.set('Use até 8 imagens.');
      return;
    }
    const d = new FormData();
    d.append('arquivo', file);
    this.ocupar(true);
    this.api.post<{ url: string }>('/admin/imagens', d).subscribe({
      next: (r) => {
        controle.setValue([...controle.value, r.url]);
        controle.markAsDirty();
        this.ocupar(false);
      },
      error: (e) => {
        this.error.set(erro(e));
        this.ocupar(false);
      },
    });
  }
  salvar() {
    if (this.form.invalid || !this.skus.length || this.busy() || this.conflito()) return;
    this.error.set('');
    this.ocupar(true);
    const { versao, skus, ...campos } = this.form.getRawValue();
    const d = {
      ...campos,
      ...(this.data ? { versao } : {}),
      skus: skus.map(({ versao, ...sku }) => ({ ...sku, ...(sku.id ? { versao } : {}) })),
    };
    (this.data
      ? this.api.put('/admin/produtos/' + this.data.id, d)
      : this.api.post('/admin/produtos', d)
    ).subscribe({
      next: () => {
        this.ocupar(false);
        this.ref.close(true);
      },
      error: (e) => {
        this.ocupar(false);
        this.conflito.set(
          e instanceof HttpErrorResponse && e.error?.code === 'EDICAO_DESATUALIZADA',
        );
        this.error.set(
          this.conflito()
            ? 'Este produto ou seu estoque mudou. Feche o formulário, atualize a lista e reabra o produto antes de salvar.'
            : erro(e),
        );
      },
    });
  }
  private ocupar(ocupado: boolean) {
    this.busy.set(ocupado);
    this.ref.disableClose = ocupado;
  }
}

function medidasCompletas(grupo: AbstractControl) {
  const valores = ['comprimentoPecaCm', 'larguraPecaCm', 'alturaPecaCm'].map(
    (campo) => grupo.get(campo)?.value,
  );
  return valores.every((v) => v == null) || valores.every((v) => v != null)
    ? null
    : { medidasIncompletas: true };
}
