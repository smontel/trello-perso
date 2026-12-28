import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, of, switchMap } from 'rxjs';

import { AuthActions } from './auth.actions';
import { AuthApiService } from './auth.service';

function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const body = error.error as { detail?: string; title?: string } | null;
    return body?.detail ?? body?.title ?? 'Erreur réseau';
  }
  return 'Erreur inconnue';
}

@Injectable()
export class AuthEffects {
  private readonly actions$ = inject(Actions);
  private readonly authApi = inject(AuthApiService);
  private readonly router = inject(Router);

  register$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.register),
      switchMap(({ request }) =>
        this.authApi.register(request).pipe(
          map((user) => AuthActions.registerSuccess({ user })),
          catchError((error: unknown) => of(AuthActions.registerFailure({ error: errorMessage(error) }))),
        ),
      ),
    ),
  );

  login$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.login),
      switchMap(({ request }) =>
        this.authApi.login(request).pipe(
          map((tokens) => AuthActions.loginSuccess({ tokens })),
          catchError((error: unknown) => of(AuthActions.loginFailure({ error: errorMessage(error) }))),
        ),
      ),
    ),
  );

  refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.refresh),
      switchMap(() =>
        this.authApi.refresh().pipe(
          map((tokens) => AuthActions.refreshSuccess({ tokens })),
          catchError(() => of(AuthActions.refreshFailure())),
        ),
      ),
    ),
  );

  loadUserAfterAuth$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.loginSuccess, AuthActions.refreshSuccess),
      map(() => AuthActions.loadCurrentUser()),
    ),
  );

  loadCurrentUser$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.loadCurrentUser),
      switchMap(() =>
        this.authApi.me().pipe(
          map((user) => AuthActions.loadCurrentUserSuccess({ user })),
          catchError((error: unknown) => of(AuthActions.loadCurrentUserFailure({ error: errorMessage(error) }))),
        ),
      ),
    ),
  );

  logout$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.logout),
      switchMap(() =>
        this.authApi.logout().pipe(
          map(() => AuthActions.logoutSuccess()),
          catchError(() => of(AuthActions.logoutSuccess())),
        ),
      ),
    ),
  );

  redirectOnSignedOut$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.logoutSuccess, AuthActions.refreshFailure),
        map(() => {
          void this.router.navigateByUrl('/login');
        }),
      ),
    { dispatch: false },
  );
}
