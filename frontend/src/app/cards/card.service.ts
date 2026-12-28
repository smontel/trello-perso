import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Card, CardCreateRequest, CardMoveRequest, CardMoveResult, CardUpdateRequest } from './card.models';

@Injectable({ providedIn: 'root' })
export class CardApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  create(columnId: number, request: CardCreateRequest): Observable<Card> {
    return this.http.post<Card>(`${this.apiUrl}/columns/${columnId}/cards`, request);
  }

  get(id: number): Observable<Card> {
    return this.http.get<Card>(`${this.apiUrl}/cards/${id}`);
  }

  update(id: number, request: CardUpdateRequest): Observable<Card> {
    return this.http.patch<Card>(`${this.apiUrl}/cards/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/cards/${id}`);
  }

  move(id: number, request: CardMoveRequest): Observable<CardMoveResult> {
    return this.http.patch<CardMoveResult>(`${this.apiUrl}/cards/${id}/move`, request);
  }
}
