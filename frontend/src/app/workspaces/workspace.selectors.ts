import { workspaceFeature } from './workspace.reducer';
import { workspaceAdapter } from './workspace.state';

export const { selectStatus: selectWorkspaceStatus, selectError: selectWorkspaceError } = workspaceFeature;

export const { selectAll: selectAllWorkspaces, selectEntities: selectWorkspaceEntities } = workspaceAdapter.getSelectors(
  workspaceFeature.selectWorkspacesState
);
