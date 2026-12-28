import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState, provideStore } from '@ngrx/store';
import { provideStoreDevtools } from '@ngrx/store-devtools';

import { resetStateMetaReducer } from './app.meta-reducers';
import { routes } from './app.routes';
import { AuthEffects } from './auth/auth.effects';
import { authInterceptor } from './auth/auth.interceptor';
import { authFeature } from './auth/auth.reducer';
import { BoardEffects } from './boards/board.effects';
import { boardFeature } from './boards/board.reducer';
import { WorkspaceEffects } from './workspaces/workspace.effects';
import { workspaceFeature } from './workspaces/workspace.reducer';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideAnimationsAsync(),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideStore({}, { metaReducers: [resetStateMetaReducer] }),
    provideState(authFeature),
    provideState(workspaceFeature),
    provideState(boardFeature),
    provideEffects(AuthEffects, WorkspaceEffects, BoardEffects),
    provideStoreDevtools({ maxAge: 25, logOnly: !isDevMode() })
  ]
};
