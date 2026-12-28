import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Workspace, WorkspaceCreateRequest, WorkspaceUpdateRequest } from './workspace.models';

@Injectable({ providedIn: 'root' })
export class WorkspaceApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/workspaces`;

  list(): Observable<Workspace[]> {
    return this.http.get<Workspace[]>(this.baseUrl);
  }

  create(request: WorkspaceCreateRequest): Observable<Workspace> {
    return this.http.post<Workspace>(this.baseUrl, request);
  }

  update(id: number, request: WorkspaceUpdateRequest): Observable<Workspace> {
    return this.http.patch<Workspace>(`${this.baseUrl}/${id}`, request);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
