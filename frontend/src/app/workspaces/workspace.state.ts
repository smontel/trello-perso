import { createEntityAdapter, EntityState } from '@ngrx/entity';

import { Workspace } from './workspace.models';

export interface WorkspaceState extends EntityState<Workspace> {
  status: 'idle' | 'loading' | 'error';
  error: string | null;
}

export const workspaceAdapter = createEntityAdapter<Workspace>();

export const initialWorkspaceState: WorkspaceState = workspaceAdapter.getInitialState({
  status: 'idle',
  error: null
});
