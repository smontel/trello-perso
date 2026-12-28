import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { AuthTokens, LoginRequest, RegisterRequest, User } from './auth.models';

export const AuthActions = createActionGroup({
  source: 'Auth',
  events: {
    Register: props<{ request: RegisterRequest }>(),
    'Register Success': props<{ user: User }>(),
    'Register Failure': props<{ error: string }>(),

    Login: props<{ request: LoginRequest }>(),
    'Login Success': props<{ tokens: AuthTokens }>(),
    'Login Failure': props<{ error: string }>(),

    'Load Current User': emptyProps(),
    'Load Current User Success': props<{ user: User }>(),
    'Load Current User Failure': props<{ error: string }>(),

    Refresh: emptyProps(),
    'Refresh Success': props<{ tokens: AuthTokens }>(),
    'Refresh Failure': emptyProps(),

    Logout: emptyProps(),
    'Logout Success': emptyProps(),
  },
});
