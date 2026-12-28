import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { AuthTokens, LoginRequest, RegisterRequest, User } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly http = inject(HttpClient);
  private readonly authUrl = `${environment.apiUrl}/auth`;

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.authUrl}/register`, request);
  }

  login(request: LoginRequest): Observable<AuthTokens> {
    return this.http.post<AuthTokens>(`${this.authUrl}/login`, request, { withCredentials: true });
  }

  refresh(): Observable<AuthTokens> {
    return this.http.post<AuthTokens>(`${this.authUrl}/refresh`, {}, { withCredentials: true });
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${this.authUrl}/logout`, {}, { withCredentials: true });
  }

  me(): Observable<User> {
    return this.http.get<User>(`${environment.apiUrl}/users/me`);
  }
}
