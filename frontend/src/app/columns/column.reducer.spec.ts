import { ColumnActions } from './column.actions';
import { Column } from './column.models';
import { columnFeature } from './column.reducer';
import { initialColumnState } from './column.state';

const reducer = columnFeature.reducer;

function column(overrides: Partial<Column> = {}): Column {
  return {
    id: 1,
    boardId: 100,
    name: 'À faire',
    position: 1000,
    version: 1,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides
  };
}

describe('columnReducer', () => {
  it('sets status to loading on loadBoardColumns, then idle + all columns on success', () => {
    const loading = reducer(initialColumnState, ColumnActions.loadBoardColumns({ boardId: 100 }));
    expect(loading.status).toBe('loading');

    const loaded = reducer(loading, ColumnActions.loadBoardColumnsSuccess({ columns: [column(), column({ id: 2 })], cards: [] }));
    expect(loaded.status).toBe('idle');
    expect(loaded.ids).toEqual([1, 2]);
  });

  it('loadBoardColumnsFailure records the error', () => {
    const state = reducer(initialColumnState, ColumnActions.loadBoardColumnsFailure({ error: 'Erreur réseau' }));
    expect(state.status).toBe('error');
    expect(state.error).toBe('Erreur réseau');
  });

  it('ignores createColumnSuccess if an equal-or-older version already exists (duplicate STOMP echo)', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column({ version: 2, name: 'Original' }) }));
    const state = reducer(initial, ColumnActions.createColumnSuccess({ column: column({ version: 2, name: 'Doublon' }) }));
    expect(state.entities[1]?.name).toBe('Original');
  });

  it('applies updateColumnSuccess when strictly newer', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column({ version: 1 }) }));
    const state = reducer(initial, ColumnActions.updateColumnSuccess({ column: column({ version: 2, name: 'Renommée' }) }));
    expect(state.entities[1]?.name).toBe('Renommée');
  });

  it('deleteColumnSuccess removes the column and is a no-op if already absent', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column() }));
    const removed = reducer(initial, ColumnActions.deleteColumnSuccess({ id: 1 }));
    expect(removed.entities[1]).toBeUndefined();
    expect(reducer(removed, ColumnActions.deleteColumnSuccess({ id: 1 })).entities[1]).toBeUndefined();
  });

  it('moveColumn applies the optimistic position and tracks the id as moving', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column({ position: 1000, version: 2 }) }));
    const state = reducer(
      initial,
      ColumnActions.moveColumn({
        id: 1,
        boardId: 100,
        previous: column({ position: 1000, version: 2 }),
        optimisticPosition: 1500,
        request: { version: 2 }
      })
    );
    expect(state.entities[1]?.position).toBe(1500);
    expect(state.movingIds).toContain(1);
  });

  it('moveColumnSuccess applies the authoritative result and ignores stale siblings', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column({ id: 2, version: 9, name: 'Local plus récent' }) }));
    const moved = column({ id: 1, version: 3, position: 2000 });
    const staleSibling = column({ id: 2, version: 1, name: 'Périmé' });

    const state = reducer(initial, ColumnActions.moveColumnSuccess({ movedColumn: moved, boardColumns: [staleSibling, moved] }));

    expect(state.entities[1]).toEqual(moved);
    expect(state.entities[2]?.name).toBe('Local plus récent');
    expect(state.movingIds).not.toContain(1);
  });

  it('moveColumnFailure restores the previous column and clears the moving flag', () => {
    const previous = column({ position: 1000, version: 2 });
    const optimistic = reducer(
      initialColumnState,
      ColumnActions.moveColumn({ id: 1, boardId: 100, previous, optimisticPosition: 1500, request: { version: 2 } })
    );

    const rolledBack = reducer(optimistic, ColumnActions.moveColumnFailure({ previous }));

    expect(rolledBack.entities[1]).toEqual(previous);
    expect(rolledBack.movingIds).not.toContain(1);
  });

  it('clearColumns resets to the initial state', () => {
    const initial = reducer(initialColumnState, ColumnActions.createColumnSuccess({ column: column() }));
    expect(reducer(initial, ColumnActions.clearColumns())).toEqual(initialColumnState);
  });
});
