import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Member, MemberAddRequest, MemberRoleUpdateRequest } from './member.models';

@Injectable({ providedIn: 'root' })
export class MemberApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  list(workspaceId: number): Observable<Member[]> {
    return this.http.get<Member[]>(`${this.apiUrl}/workspaces/${workspaceId}/members`);
  }

  add(workspaceId: number, request: MemberAddRequest): Observable<Member> {
    return this.http.post<Member>(`${this.apiUrl}/workspaces/${workspaceId}/members`, request);
  }

  updateRole(workspaceId: number, membershipId: number, request: MemberRoleUpdateRequest): Observable<Member> {
    return this.http.patch<Member>(`${this.apiUrl}/workspaces/${workspaceId}/members/${membershipId}`, request);
  }

  remove(workspaceId: number, membershipId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/workspaces/${workspaceId}/members/${membershipId}`);
  }
}
