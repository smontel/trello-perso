import { ColumnActions } from '../columns/column.actions';
import { CardActions } from './card.actions';
import { Card } from './card.models';
import { cardFeature } from './card.reducer';
import { initialCardState } from './card.state';

const reducer = cardFeature.reducer;

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 1,
    columnId: 10,
    name: 'Carte',
    description: null,
    position: 1000,
    priority: null,
    version: 1,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides
  };
}

describe('cardReducer', () => {
  it('sets status to loading on loadBoardColumns, then idle + all cards on success', () => {
    const loading = reducer(initialCardState, ColumnActions.loadBoardColumns({ boardId: 1 }));
    expect(loading.status).toBe('loading');

    const loaded = reducer(loading, ColumnActions.loadBoardColumnsSuccess({ columns: [], cards: [card(), card({ id: 2 })] }));
    expect(loaded.status).toBe('idle');
    expect(loaded.ids).toEqual([1, 2]);
  });

  it('upserts a card on createCardSuccess', () => {
    const state = reducer(initialCardState, CardActions.createCardSuccess({ card: card() }));
    expect(state.entities[1]).toEqual(card());
  });

  it('ignores updateCardSuccess when the incoming version is the same (duplicate)', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card({ version: 3, name: 'Avant' }) }));
    const state = reducer(initial, CardActions.updateCardSuccess({ card: card({ version: 3, name: 'Dupliqué' }) }));
    expect(state.entities[1]?.name).toBe('Avant');
  });

  it('ignores updateCardSuccess when the incoming version is older than local', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card({ version: 5, name: 'Récent' }) }));
    const state = reducer(initial, CardActions.updateCardSuccess({ card: card({ version: 4, name: 'Périmé' }) }));
    expect(state.entities[1]?.name).toBe('Récent');
    expect(state.entities[1]?.version).toBe(5);
  });

  it('applies updateCardSuccess when the incoming version is newer', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card({ version: 3 }) }));
    const state = reducer(initial, CardActions.updateCardSuccess({ card: card({ version: 4, name: 'Nouveau' }) }));
    expect(state.entities[1]?.name).toBe('Nouveau');
  });

  it('deleteCardSuccess removes the card, and is a no-op if already absent', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card() }));
    const removed = reducer(initial, CardActions.deleteCardSuccess({ id: 1 }));
    expect(removed.entities[1]).toBeUndefined();

    const removedAgain = reducer(removed, CardActions.deleteCardSuccess({ id: 1 }));
    expect(removedAgain.entities[1]).toBeUndefined();
  });

  it('moveCard applies the optimistic position/column and tracks the id as moving', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card({ columnId: 10, position: 1000, version: 3 }) }));
    const state = reducer(
      initial,
      CardActions.moveCard({
        id: 1,
        boardId: 1,
        previous: card({ columnId: 10, position: 1000, version: 3 }),
        optimisticPosition: 1500,
        request: { targetColumnId: 20, version: 3 }
      })
    );
    expect(state.entities[1]?.columnId).toBe(20);
    expect(state.entities[1]?.position).toBe(1500);
    expect(state.movingIds).toContain(1);
  });

  it('moveCardSuccess applies the authoritative result and clears the moving flag', () => {
    const moved = card({ columnId: 20, position: 2000, version: 4 });
    const sibling = card({ id: 2, columnId: 20, position: 1000, version: 1 });
    const withMoving = { ...initialCardState, movingIds: [1] };

    const state = reducer(withMoving, CardActions.moveCardSuccess({ movedCard: moved, columnCards: [moved, sibling] }));

    expect(state.entities[1]).toEqual(moved);
    expect(state.entities[2]).toEqual(sibling);
    expect(state.movingIds).not.toContain(1);
  });

  it('moveCardSuccess ignores stale entries within the bulk update', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card({ id: 2, version: 9, name: 'Local plus récent' }) }));
    const staleSibling = card({ id: 2, version: 2, name: 'Périmé' });
    const moved = card({ id: 1, version: 1, columnId: 20 });

    const state = reducer(initial, CardActions.moveCardSuccess({ movedCard: moved, columnCards: [moved, staleSibling] }));

    expect(state.entities[2]?.name).toBe('Local plus récent');
  });

  it('moveCardFailure restores the previous card and clears the moving flag', () => {
    const previous = card({ columnId: 10, position: 1000, version: 3 });
    const optimistic = reducer(
      initialCardState,
      CardActions.moveCard({
        id: 1,
        boardId: 1,
        previous,
        optimisticPosition: 1500,
        request: { targetColumnId: 20, version: 3 }
      })
    );

    const rolledBack = reducer(optimistic, CardActions.moveCardFailure({ previous }));

    expect(rolledBack.entities[1]).toEqual(previous);
    expect(rolledBack.movingIds).not.toContain(1);
  });

  it('clearCards resets to the initial state', () => {
    const initial = reducer(initialCardState, CardActions.createCardSuccess({ card: card() }));
    const cleared = reducer(initial, CardActions.clearCards());
    expect(cleared).toEqual(initialCardState);
  });
});
