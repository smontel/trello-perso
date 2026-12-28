import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Column, ColumnCreateRequest, ColumnMoveRequest, ColumnMoveResult, ColumnUpdateRequest } from './column.models';

@Injectable({ providedIn: 'root' })
export class ColumnApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  create(boardId: number, request: ColumnCreateRequest): Observable<Column> {
    return this.http.post<Column>(`${this.apiUrl}/boards/${boardId}/columns`, request);
  }

  update(id: number, request: ColumnUpdateRequest): Observable<Column> {
    return this.http.patch<Column>(`${this.apiUrl}/columns/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/columns/${id}`);
  }

  move(id: number, request: ColumnMoveRequest): Observable<ColumnMoveResult> {
    return this.http.patch<ColumnMoveResult>(`${this.apiUrl}/columns/${id}/move`, request);
  }
}
