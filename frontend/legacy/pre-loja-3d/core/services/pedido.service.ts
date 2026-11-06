import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../models/api.model';
import { PedidoDTO, StatusPedido } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class PedidoService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/pedidos`;

  listar(page = 0, size = 20): Observable<Page<PedidoDTO>> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'dataPedido');
    return this.http.get<Page<PedidoDTO>>(this.url, { params });
  }

  buscarPorId(id: number): Observable<PedidoDTO> {
    return this.http.get<PedidoDTO>(`${this.url}/${id}`);
  }

  buscarPorCliente(clienteId: number): Observable<PedidoDTO[]> {
    return this.http.get<PedidoDTO[]>(`${this.url}/cliente/${clienteId}`);
  }

  criar(dto: PedidoDTO): Observable<PedidoDTO> {
    return this.http.post<PedidoDTO>(this.url, dto);
  }

  atualizarStatus(id: number, status: StatusPedido): Observable<PedidoDTO> {
    const params = new HttpParams().set('status', status);
    return this.http.patch<PedidoDTO>(`${this.url}/${id}/status`, null, { params });
  }

  cancelar(id: number): Observable<PedidoDTO> {
    return this.http.patch<PedidoDTO>(`${this.url}/${id}/cancelar`, null);
  }
}

