import { createFeature, createReducer, on } from '@ngrx/store';

import { upsertIfNewer, upsertManyIfNewer } from '../shared/entity-version-guard';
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

    on(ColumnActions.createColumnSuccess, (state, { column }): ColumnState => upsertIfNewer(columnAdapter, column, state)),
    on(ColumnActions.updateColumnSuccess, (state, { column }): ColumnState => upsertIfNewer(columnAdapter, column, state)),
    on(ColumnActions.deleteColumnSuccess, (state, { id }): ColumnState => columnAdapter.removeOne(id, state)),

    on(ColumnActions.moveColumn, (state, { id, optimisticPosition }): ColumnState =>
      columnAdapter.updateOne(
        { id, changes: { position: optimisticPosition } },
        { ...state, movingIds: [...state.movingIds, id] }
      )
    ),
    on(ColumnActions.moveColumnSuccess, (state, { movedColumn, boardColumns }): ColumnState =>
      upsertManyIfNewer(columnAdapter, [movedColumn, ...boardColumns], {
        ...state,
        movingIds: state.movingIds.filter((movingId) => movingId !== movedColumn.id)
      })
    ),
    on(ColumnActions.moveColumnFailure, (state, { previous }): ColumnState =>
      columnAdapter.upsertOne(previous, {
        ...state,
        movingIds: state.movingIds.filter((movingId) => movingId !== previous.id)
      })
    ),

    on(ColumnActions.clearColumns, (): ColumnState => initialColumnState)
  )
});
