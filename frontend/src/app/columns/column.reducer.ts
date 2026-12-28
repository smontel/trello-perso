import { createFeature, createReducer, on } from '@ngrx/store';

import { ColumnActions } from './column.actions';
import { columnAdapter, ColumnState, initialColumnState } from './column.state';

export const columnFeature = createFeature({
  name: 'columns',
  reducer: createReducer(
    initialColumnState,

    on(ColumnActions.loadBoardColumns, (state): ColumnState => ({ ...state, status: 'loading', error: null })),
    on(ColumnActions.loadBoardColumnsSuccess, (state, { columns }): ColumnState =>
      columnAdapter.setAll(columns, { ...state, status: 'idle', error: null })
    ),
    on(ColumnActions.loadBoardColumnsFailure, (state, { error }): ColumnState => ({ ...state, status: 'error', error })),

    on(ColumnActions.createColumnSuccess, (state, { column }): ColumnState => columnAdapter.upsertOne(column, state)),
    on(ColumnActions.updateColumnSuccess, (state, { column }): ColumnState => columnAdapter.upsertOne(column, state)),
    on(ColumnActions.deleteColumnSuccess, (state, { id }): ColumnState => columnAdapter.removeOne(id, state)),

    on(ColumnActions.clearColumns, (): ColumnState => initialColumnState)
  )
});
