import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Actions, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { map, take } from 'rxjs';

import { AuthActions } from './auth.actions';
import { selectIsAuthenticated } from './auth.selectors';

export const authGuard: CanActivateFn = () => {
  const store = inject(Store);
  const router = inject(Router);
  const actions$ = inject(Actions);

  if (store.selectSignal(selectIsAuthenticated)()) {
    return true;
  }

  store.dispatch(AuthActions.refresh());

  return actions$.pipe(
    ofType(AuthActions.refreshSuccess, AuthActions.refreshFailure),
    take(1),
    map((action) => (action.type === AuthActions.refreshSuccess.type ? true : router.createUrlTree(['/login'])))
  );
};
