import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { Workspace, WorkspaceCreateRequest, WorkspaceUpdateRequest } from './workspace.models';

export const WorkspaceActions = createActionGroup({
  source: 'Workspace',
  events: {
    'Load Workspaces': emptyProps(),
    'Load Workspaces Success': props<{ workspaces: Workspace[] }>(),
    'Load Workspaces Failure': props<{ error: string }>(),

    'Create Workspace': props<{ request: WorkspaceCreateRequest }>(),
    'Create Workspace Success': props<{ workspace: Workspace }>(),
    'Create Workspace Failure': props<{ error: string }>(),

    'Update Workspace': props<{ id: number; request: WorkspaceUpdateRequest }>(),
    'Update Workspace Success': props<{ workspace: Workspace }>(),
    'Update Workspace Failure': props<{ error: string }>(),

    'Delete Workspace': props<{ id: number }>(),
    'Delete Workspace Success': props<{ id: number }>(),
    'Delete Workspace Failure': props<{ error: string }>()
  }
});
