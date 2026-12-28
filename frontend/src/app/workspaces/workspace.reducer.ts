import { createFeature, createReducer, on } from '@ngrx/store';

import { WorkspaceActions } from './workspace.actions';
import { initialWorkspaceState, workspaceAdapter, WorkspaceState } from './workspace.state';

export const workspaceFeature = createFeature({
  name: 'workspaces',
  reducer: createReducer(
    initialWorkspaceState,

    on(WorkspaceActions.loadWorkspaces, (state): WorkspaceState => ({ ...state, status: 'loading', error: null })),
    on(WorkspaceActions.loadWorkspacesSuccess, (state, { workspaces }): WorkspaceState =>
      workspaceAdapter.setAll(workspaces, { ...state, status: 'idle', error: null })
    ),
    on(WorkspaceActions.loadWorkspacesFailure, (state, { error }): WorkspaceState => ({ ...state, status: 'error', error })),

    on(WorkspaceActions.createWorkspace, (state): WorkspaceState => ({ ...state, status: 'loading', error: null })),
    on(WorkspaceActions.createWorkspaceSuccess, (state, { workspace }): WorkspaceState =>
      workspaceAdapter.addOne(workspace, { ...state, status: 'idle', error: null })
    ),
    on(WorkspaceActions.createWorkspaceFailure, (state, { error }): WorkspaceState => ({ ...state, status: 'error', error })),

    on(WorkspaceActions.updateWorkspaceSuccess, (state, { workspace }): WorkspaceState =>
      workspaceAdapter.upsertOne(workspace, state)
    ),
    on(WorkspaceActions.deleteWorkspaceSuccess, (state, { id }): WorkspaceState => workspaceAdapter.removeOne(id, state))
  )
});
