import { Component, inject, Inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { Api, erro } from '../../../store/api';
import { Produto, Familia } from '../../../store/models';
import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
@Component({
  selector: 'app-produto-form-dialog',
  styleUrls: ['../../../shared/ui/forms.scss', './produto-form-dialog.component.scss'],
  imports: [ReactiveFormsModule, MatDialogModule],
  template: `<h2 mat-dialog-title>{{ data ? 'Editar produto' : 'Novo produto' }}</h2>
    <mat-dialog-content
      ><form [formGroup]="form" class="editor" [attr.aria-busy]="busy()">
        <p class="muted editor-description">
          Defina as características da peça e suas opções de compra. Cada opção mantém sua
          modalidade após o cadastro.
        </p>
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
        ><label>Cuidados<input formControlName="cuidados" /></label
        ><label
          >Galeria (PNG ou JPEG, até 5 MB)<input
            type="file"
            accept="image/png,image/jpeg"
            (change)="upload($event)"
        /></label>
        <div class="thumbnails">
          @for (img of imagens(); track img) {
            <div>
              <img [src]="api.image(img)" alt="Imagem cadastrada do produto" /><button
                type="button"
                class="link"
                (click)="removerImagem(img)"
              >
                Remover
              </button>
            </div>
          }
        </div>
        <h3>Opções de compra / SKUs</h3>
        <div formArrayName="skus">
          @for (s of skus.controls; track s; let i = $index) {
            <fieldset [formGroupName]="i">
              <legend>Opção {{ i + 1 }}</legend>
              <div class="two-columns">
                <label>Código<input formControlName="codigo" /></label
                ><label
                  >Modalidade<select formControlName="modalidade">
                    <option value="PRONTA_ENTREGA">Pronta entrega</option>
                    <option value="ENCOMENDA">Sob encomenda</option>
                  </select></label
                ><label>Material<input formControlName="material" /></label
                ><label>Cor<input formControlName="cor" /></label
                ><label>Dimensões da peça<input formControlName="tamanho" /></label
                ><label>Preço (R$)<input type="number" step="0.01" formControlName="preco" /></label
                ><label>Saldo físico<input type="number" formControlName="estoque" /></label
                ><label
                  >Limite por pedido<input type="number" formControlName="limitePorPedido" /></label
                ><label
                  >Capacidade pendente<input
                    type="number"
                    formControlName="limitePendentes" /></label
                ><label
                  >Produção (dias úteis)<input
                    type="number"
                    formControlName="prazoProducao" /></label
                ><label>Peso embalado (g)<input type="number" formControlName="pesoGramas" /></label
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
              <label class="check"
                ><input type="checkbox" formControlName="ativo" />Opção ativa</label
              ><button
                type="button"
                class="link"
                [disabled]="busy()"
                (click)="skus.removeAt(i)"
                [attr.aria-label]="'Remover opção ' + (i + 1)"
              >
                Remover opção
              </button>
            </fieldset>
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
        <p class="error" role="alert">{{ error() }}</p>
      </form></mat-dialog-content
    ><mat-dialog-actions align="end"
      ><button class="secondary" mat-dialog-close [disabled]="busy()">Cancelar</button
      ><button (click)="salvar()" [disabled]="busy() || form.invalid || skus.length === 0">
        {{ busy() ? 'Salvando…' : 'Salvar produto' }}
      </button></mat-dialog-actions
    >`,
})
export class ProdutoFormDialogComponent {
  api = inject(Api);
  fb = inject(FormBuilder);
  ref = inject(MatDialogRef<ProdutoFormDialogComponent>);
  familias = signal<Familia[]>([]);
  imagens = signal<string[]>([]);
  busy = signal(false);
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
      this.imagens.set([...data.imagens]);
      data.skus.forEach((s) => {
        const g = this.grupo();
        g.patchValue(s);
        g.controls.modalidade.disable();
        this.skus.push(g);
      });
    } else this.adicionar();
  }
  grupo() {
    return this.fb.group({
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
    });
  }
  adicionar() {
    if (this.skus.length < 30) this.skus.push(this.grupo());
  }
  removerImagem(img: string) {
    if (this.busy()) return;
    this.imagens.update((a) => a.filter((v) => v !== img));
  }
  upload(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file || this.busy()) return;
    this.error.set('');
    if (!['image/png', 'image/jpeg'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      this.error.set('Escolha uma imagem PNG ou JPEG de até 5 MB.');
      return;
    }
    if (this.imagens().length >= 8) {
      this.error.set('Use até 8 imagens.');
      return;
    }
    const d = new FormData();
    d.append('arquivo', file);
    this.ocupar(true);
    this.api.post<{ url: string }>('/admin/imagens', d).subscribe({
      next: (r) => {
        this.imagens.update((a) => [...a, r.url]);
        this.ocupar(false);
      },
      error: (e) => {
        this.error.set(erro(e));
        this.ocupar(false);
      },
    });
  }
  salvar() {
    if (this.form.invalid || !this.skus.length || this.busy()) return;
    this.error.set('');
    this.ocupar(true);
    const { versao, skus, ...campos } = this.form.getRawValue();
    const d = {
      ...campos,
      ...(this.data ? { versao } : {}),
      imagens: this.imagens(),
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
        this.error.set(
          e instanceof HttpErrorResponse && e.error?.code === 'EDICAO_DESATUALIZADA'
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
