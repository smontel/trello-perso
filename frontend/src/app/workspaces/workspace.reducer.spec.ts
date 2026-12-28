import { WorkspaceActions } from './workspace.actions';
import { Workspace } from './workspace.models';
import { workspaceFeature } from './workspace.reducer';
import { initialWorkspaceState } from './workspace.state';

const reducer = workspaceFeature.reducer;

function workspace(overrides: Partial<Workspace> = {}): Workspace {
  return {
    id: 1,
    name: 'Workspace',
    description: null,
    role: 'OWNER',
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides
  };
}

describe('workspaceReducer', () => {
  it('sets status to loading on loadWorkspaces, then idle + all workspaces on success', () => {
    const loading = reducer(initialWorkspaceState, WorkspaceActions.loadWorkspaces());
    expect(loading.status).toBe('loading');

    const loaded = reducer(loading, WorkspaceActions.loadWorkspacesSuccess({ workspaces: [workspace(), workspace({ id: 2 })] }));
    expect(loaded.status).toBe('idle');
    expect(loaded.ids).toEqual([1, 2]);
  });

  it('loadWorkspacesFailure records the error', () => {
    const state = reducer(initialWorkspaceState, WorkspaceActions.loadWorkspacesFailure({ error: 'Erreur réseau' }));
    expect(state.status).toBe('error');
    expect(state.error).toBe('Erreur réseau');
  });

  it('createWorkspaceSuccess adds the workspace', () => {
    const state = reducer(initialWorkspaceState, WorkspaceActions.createWorkspaceSuccess({ workspace: workspace() }));
    expect(state.entities[1]).toEqual(workspace());
  });
});
