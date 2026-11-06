import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../models/api.model';
import { FamiliaDTO } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class FamiliaService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/familias`;

  listar(page = 0, size = 20): Observable<Page<FamiliaDTO>> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'descricao');
    return this.http.get<Page<FamiliaDTO>>(this.url, { params });
  }

  buscarPorId(id: number): Observable<FamiliaDTO> {
    return this.http.get<FamiliaDTO>(`${this.url}/${id}`);
  }

  criar(dto: FamiliaDTO): Observable<FamiliaDTO> {
    return this.http.post<FamiliaDTO>(this.url, dto);
  }

  atualizar(id: number, dto: FamiliaDTO): Observable<FamiliaDTO> {
    return this.http.put<FamiliaDTO>(`${this.url}/${id}`, dto);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

