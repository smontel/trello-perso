import { createSelector } from '@ngrx/store';

import { authFeature } from './auth.reducer';

export const { selectAccessToken, selectUser, selectStatus, selectError } = authFeature;

export const selectIsAuthenticated = createSelector(selectAccessToken, (token): boolean => token !== null);
