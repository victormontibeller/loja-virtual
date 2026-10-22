import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { ProdutoFormDialogComponent } from '../catalogo/produtos/produto-form-dialog.component';
import { API } from '../../store/api';

describe('AUDITORIA: dialogo de produto durante gravacao', () => {
  it('permite cancelar visualmente enquanto o PUT continua sem notificar sucesso ao consumidor', async () => {
    TestBed.configureTestingModule({
      imports: [ProdutoFormDialogComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const dialog = TestBed.inject(MatDialog);
    const http = TestBed.inject(HttpTestingController);
    const ref = dialog.open(ProdutoFormDialogComponent, {data: {
      id: 1, codigo: 'P1', slug: 'peca', nome: 'Peca', descricao: 'Descricao', familiaId: 1,
      familia: 'Decoracao', ativo: true, imagens: [], acabamento: '', cuidados: '', skus: [{
        id: 1, codigo: 'S1', material: 'PLA', cor: 'Azul', tamanho: '10cm', preco: 20,
        modalidade: 'PRONTA_ENTREGA', ativo: true, estoque: 10, limitePendentes: 20,
        limitePorPedido: 5, prazoProducao: 5, pesoGramas: 200, comprimentoCm: 18, larguraCm: 18, alturaCm: 15,
      }],
    }});
    http.expectOne(API + '/admin/familias').flush([{id:1, descricao:'Decoracao', ativo:true}]);
    const component=ref.componentInstance;
    expect(component.form.valid).toBe(true);
    component.salvar();
    const req=http.expectOne(API + '/admin/produtos/1');
    expect(component.busy()).toBe(true);
    expect(ref.disableClose).toBe(false);
    const closed: unknown[]=[];
    ref.afterClosed().subscribe(result=>closed.push(result));
    ref.close();
    await new Promise(resolve=>setTimeout(resolve, 200));
    expect(closed).toEqual([undefined]);
    expect(req.cancelled).toBe(false);
    req.flush({id:1});
    expect(closed).toEqual([undefined]);
    http.verify();
  });
});
