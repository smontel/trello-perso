import { User } from './auth.models';

export interface AuthState {
  accessToken: string | null;
  expiresAt: number | null;
  user: User | null;
  status: 'idle' | 'loading' | 'authenticated' | 'error';
  error: string | null;
}

export const initialAuthState: AuthState = {
  accessToken: null,
  expiresAt: null,
  user: null,
  status: 'idle',
  error: null,
};
