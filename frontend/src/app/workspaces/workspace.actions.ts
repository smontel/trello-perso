import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { Workspace, WorkspaceCreateRequest } from './workspace.models';

export const WorkspaceActions = createActionGroup({
  source: 'Workspace',
  events: {
    'Load Workspaces': emptyProps(),
    'Load Workspaces Success': props<{ workspaces: Workspace[] }>(),
    'Load Workspaces Failure': props<{ error: string }>(),

    'Create Workspace': props<{ request: WorkspaceCreateRequest }>(),
    'Create Workspace Success': props<{ workspace: Workspace }>(),
    'Create Workspace Failure': props<{ error: string }>()
  }
});
