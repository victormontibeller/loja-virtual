import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../models/api.model';
import { ClienteDTO } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class ClienteService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/clientes`;

  listar(page = 0, size = 20): Observable<Page<ClienteDTO>> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'nome');
    return this.http.get<Page<ClienteDTO>>(this.url, { params });
  }

  buscarPorId(id: number): Observable<ClienteDTO> {
    return this.http.get<ClienteDTO>(`${this.url}/${id}`);
  }

  criar(dto: ClienteDTO): Observable<ClienteDTO> {
    return this.http.post<ClienteDTO>(this.url, dto);
  }

  atualizar(id: number, dto: ClienteDTO): Observable<ClienteDTO> {
    return this.http.put<ClienteDTO>(`${this.url}/${id}`, dto);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

