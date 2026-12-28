import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { Card } from '../cards/card.models';
import { Column, ColumnCreateRequest, ColumnMoveRequest, ColumnMoveResult, ColumnUpdateRequest } from './column.models';

export const ColumnActions = createActionGroup({
  source: 'Column',
  events: {
    'Load Board Columns': props<{ boardId: number }>(),
    'Load Board Columns Success': props<{ columns: Column[]; cards: Card[] }>(),
    'Load Board Columns Failure': props<{ error: string }>(),

    'Create Column': props<{ boardId: number; request: ColumnCreateRequest }>(),
    'Create Column Success': props<{ column: Column }>(),
    'Create Column Failure': props<{ error: string }>(),

    'Update Column': props<{ boardId: number; id: number; request: ColumnUpdateRequest }>(),
    'Update Column Success': props<{ column: Column }>(),
    'Update Column Failure': props<{ error: string }>(),

    'Delete Column': props<{ id: number }>(),
    'Delete Column Success': props<{ id: number }>(),
    'Delete Column Failure': props<{ error: string }>(),

    'Move Column': props<{
      id: number;
      boardId: number;
      previous: Column;
      optimisticPosition: number;
      request: ColumnMoveRequest;
    }>(),
    'Move Column Success': props<ColumnMoveResult>(),
    'Move Column Failure': props<{ previous: Column }>(),

    'Clear Columns': emptyProps()
  }
});
