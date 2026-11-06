import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PagamentoDTO } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class PagamentoService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/pagamentos`;

  buscarPorPedido(pedidoId: number): Observable<PagamentoDTO> {
    return this.http.get<PagamentoDTO>(`${this.url}/pedido/${pedidoId}`);
  }

  registrar(dto: PagamentoDTO): Observable<PagamentoDTO> {
    return this.http.post<PagamentoDTO>(this.url, dto);
  }

  estornar(pedidoId: number): Observable<PagamentoDTO> {
    return this.http.patch<PagamentoDTO>(`${this.url}/pedido/${pedidoId}/estornar`, null);
  }
}

