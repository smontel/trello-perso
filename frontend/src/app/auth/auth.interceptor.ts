import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Store } from '@ngrx/store';
import { Observable, Subject, catchError, switchMap, take, throwError } from 'rxjs';

import { AuthActions } from './auth.actions';
import { selectAccessToken } from './auth.selectors';
import { AuthApiService } from './auth.service';

@Injectable({ providedIn: 'root' })
class AuthRefreshCoordinator {
  private refreshing = false;
  private readonly tokenRefreshed$ = new Subject<string | null>();

  get isRefreshing(): boolean {
    return this.refreshing;
  }

  start(): void {
    this.refreshing = true;
  }

  complete(token: string | null): void {
    this.refreshing = false;
    this.tokenRefreshed$.next(token);
  }

  waitForToken(): Observable<string | null> {
    return this.tokenRefreshed$.pipe(take(1));
  }
}

function withBearer(req: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const store = inject(Store);
  const authApi = inject(AuthApiService);
  const coordinator = inject(AuthRefreshCoordinator);

  const isAuthRequest = req.url.includes('/auth/');
  const token = store.selectSignal(selectAccessToken)();
  const authReq = token && !isAuthRequest ? withBearer(req, token) : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (isAuthRequest || !(error instanceof HttpErrorResponse) || error.status !== 401) {
        return throwError(() => error);
      }

      if (coordinator.isRefreshing) {
        return coordinator
          .waitForToken()
          .pipe(switchMap((newToken) => (newToken ? next(withBearer(req, newToken)) : throwError(() => error))));
      }

      coordinator.start();
      return authApi.refresh().pipe(
        switchMap((tokens) => {
          store.dispatch(AuthActions.refreshSuccess({ tokens }));
          coordinator.complete(tokens.accessToken);
          return next(withBearer(req, tokens.accessToken));
        }),
        catchError((refreshError: unknown) => {
          store.dispatch(AuthActions.refreshFailure());
          coordinator.complete(null);
          return throwError(() => refreshError);
        }),
      );
    }),
  );
};
