import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../models/api.model';
import { ProdutoDTO } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class ProdutoService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/produtos`;

  listar(page = 0, size = 20): Observable<Page<ProdutoDTO>> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'descricao');
    return this.http.get<Page<ProdutoDTO>>(this.url, { params });
  }

  buscarPorId(id: number): Observable<ProdutoDTO> {
    return this.http.get<ProdutoDTO>(`${this.url}/${id}`);
  }

  criar(dto: ProdutoDTO): Observable<ProdutoDTO> {
    return this.http.post<ProdutoDTO>(this.url, dto);
  }

  atualizar(id: number, dto: ProdutoDTO): Observable<ProdutoDTO> {
    return this.http.put<ProdutoDTO>(`${this.url}/${id}`, dto);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

