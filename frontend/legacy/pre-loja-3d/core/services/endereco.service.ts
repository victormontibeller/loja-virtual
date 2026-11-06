import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../models/api.model';
import { EnderecoDTO } from '../models/domain.model';

@Injectable({ providedIn: 'root' })
export class EnderecoService {
  private http = inject(HttpClient);
  private url  = `${environment.apiUrl}/enderecos`;

  listar(page = 0, size = 20): Observable<Page<EnderecoDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<EnderecoDTO>>(this.url, { params });
  }

  buscarPorId(id: number): Observable<EnderecoDTO> {
    return this.http.get<EnderecoDTO>(`${this.url}/${id}`);
  }

  criar(dto: EnderecoDTO): Observable<EnderecoDTO> {
    return this.http.post<EnderecoDTO>(this.url, dto);
  }

  atualizar(id: number, dto: EnderecoDTO): Observable<EnderecoDTO> {
    return this.http.put<EnderecoDTO>(`${this.url}/${id}`, dto);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

