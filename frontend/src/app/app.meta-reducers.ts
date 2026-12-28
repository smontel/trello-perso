import { ActionReducer } from '@ngrx/store';

import { AuthActions } from './auth/auth.actions';

export function resetStateMetaReducer<T>(reducer: ActionReducer<T>): ActionReducer<T> {
  return (state, action) => {
    if (action.type === AuthActions.logoutSuccess.type || action.type === AuthActions.refreshFailure.type) {
      return reducer(undefined, action);
    }
    return reducer(state, action);
  };
}
