import { AuthActions } from './auth.actions';
import { authFeature } from './auth.reducer';
import { selectIsAuthenticated } from './auth.selectors';
import { initialAuthState } from './auth.state';

describe('selectIsAuthenticated', () => {
  it('is false when there is no access token', () => {
    expect(selectIsAuthenticated.projector(initialAuthState.accessToken)).toBe(false);
  });

  it('is true once a token is present', () => {
    const state = authFeature.reducer(
      initialAuthState,
      AuthActions.loginSuccess({ tokens: { accessToken: 'token-1', tokenType: 'Bearer', expiresIn: 900 } })
    );
    expect(selectIsAuthenticated.projector(state.accessToken)).toBe(true);
  });

  it('is false again after logout', () => {
    const authenticated = authFeature.reducer(
      initialAuthState,
      AuthActions.loginSuccess({ tokens: { accessToken: 'token-1', tokenType: 'Bearer', expiresIn: 900 } })
    );
    const loggedOut = authFeature.reducer(authenticated, AuthActions.logoutSuccess());
    expect(selectIsAuthenticated.projector(loggedOut.accessToken)).toBe(false);
  });
});
