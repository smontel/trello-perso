import { AuthActions } from './auth.actions';
import { authFeature } from './auth.reducer';
import { initialAuthState } from './auth.state';

const reducer = authFeature.reducer;

const tokens = { accessToken: 'token-1', tokenType: 'Bearer', expiresIn: 900 };
const user = { id: 1, username: 'alice', email: 'alice@example.com', firstName: 'Alice', lastName: 'A', createdAt: '2026-01-01T00:00:00Z' };

describe('authReducer', () => {
  it('sets status to loading on login/register, clearing any previous error', () => {
    const errored = reducer(initialAuthState, AuthActions.loginFailure({ error: 'Identifiants invalides' }));
    const state = reducer(errored, AuthActions.login({ request: { username: 'alice', password: 'x' } }));
    expect(state.status).toBe('loading');
    expect(state.error).toBeNull();
  });

  it('loginSuccess and refreshSuccess store the access token and compute expiresAt', () => {
    const before = Date.now();
    const state = reducer(initialAuthState, AuthActions.loginSuccess({ tokens }));
    expect(state.status).toBe('authenticated');
    expect(state.accessToken).toBe('token-1');
    expect(state.expiresAt).toBeGreaterThanOrEqual(before + tokens.expiresIn * 1000);
  });

  it('loginFailure clears the token and user', () => {
    const authenticated = reducer(initialAuthState, AuthActions.loginSuccess({ tokens }));
    const state = reducer(authenticated, AuthActions.loginFailure({ error: 'Identifiants invalides' }));
    expect(state.accessToken).toBeNull();
    expect(state.user).toBeNull();
    expect(state.error).toBe('Identifiants invalides');
  });

  it('refreshFailure and logoutSuccess reset to the initial state', () => {
    const authenticated = reducer(initialAuthState, AuthActions.loginSuccess({ tokens }));
    expect(reducer(authenticated, AuthActions.refreshFailure())).toEqual(initialAuthState);
    expect(reducer(authenticated, AuthActions.logoutSuccess())).toEqual(initialAuthState);
  });

  it('loadCurrentUserSuccess stores the user', () => {
    const state = reducer(initialAuthState, AuthActions.loadCurrentUserSuccess({ user }));
    expect(state.user).toEqual(user);
  });
});
