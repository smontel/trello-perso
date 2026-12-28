import { createFeature, createReducer, on } from '@ngrx/store';

import { AuthActions } from './auth.actions';
import { AuthState, initialAuthState } from './auth.state';

export const authFeature = createFeature({
  name: 'auth',
  reducer: createReducer(
    initialAuthState,

    on(AuthActions.register, AuthActions.login, (state): AuthState => ({
      ...state,
      status: 'loading',
      error: null,
    })),

    on(AuthActions.registerSuccess, (state): AuthState => ({ ...state, status: 'idle' })),
    on(AuthActions.registerFailure, (state, { error }): AuthState => ({ ...state, status: 'error', error })),

    on(AuthActions.loginSuccess, AuthActions.refreshSuccess, (state, { tokens }): AuthState => ({
      ...state,
      status: 'authenticated',
      accessToken: tokens.accessToken,
      expiresAt: Date.now() + tokens.expiresIn * 1000,
      error: null,
    })),

    on(AuthActions.loginFailure, (state, { error }): AuthState => ({
      ...state,
      status: 'error',
      error,
      accessToken: null,
      expiresAt: null,
      user: null,
    })),

    on(AuthActions.refreshFailure, (): AuthState => ({ ...initialAuthState })),

    on(AuthActions.loadCurrentUserSuccess, (state, { user }): AuthState => ({ ...state, user })),
    on(AuthActions.loadCurrentUserFailure, (state, { error }): AuthState => ({ ...state, error })),

    on(AuthActions.logoutSuccess, (): AuthState => ({ ...initialAuthState })),
  ),
});
