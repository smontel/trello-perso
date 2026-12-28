import { createActionGroup, props } from '@ngrx/store';

import { Board, BoardCreateRequest, BoardUpdateRequest } from './board.models';

export const BoardActions = createActionGroup({
  source: 'Board',
  events: {
    'Load Boards': props<{ workspaceId: number }>(),
    'Load Boards Success': props<{ boards: Board[] }>(),
    'Load Boards Failure': props<{ error: string }>(),

    'Create Board': props<{ workspaceId: number; request: BoardCreateRequest }>(),
    'Create Board Success': props<{ board: Board }>(),
    'Create Board Failure': props<{ error: string }>(),

    'Update Board': props<{ id: number; request: BoardUpdateRequest }>(),
    'Update Board Success': props<{ board: Board }>(),
    'Update Board Failure': props<{ error: string }>(),

    'Delete Board': props<{ id: number }>(),
    'Delete Board Success': props<{ id: number }>(),
    'Delete Board Failure': props<{ error: string }>(),

    'Load Board Detail Success': props<{ board: Board }>()
  }
});
