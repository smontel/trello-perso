import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Board, BoardCreateRequest, BoardDetail } from './board.models';

@Injectable({ providedIn: 'root' })
export class BoardApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  listForWorkspace(workspaceId: number): Observable<Board[]> {
    return this.http.get<Board[]>(`${this.apiUrl}/workspaces/${workspaceId}/boards`);
  }

  create(workspaceId: number, request: BoardCreateRequest): Observable<Board> {
    return this.http.post<Board>(`${this.apiUrl}/workspaces/${workspaceId}/boards`, request);
  }

  get(id: number): Observable<BoardDetail> {
    return this.http.get<BoardDetail>(`${this.apiUrl}/boards/${id}`);
  }
}
