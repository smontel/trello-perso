import { createFeature, createReducer, on } from '@ngrx/store';

import { ColumnActions } from '../columns/column.actions';
import { upsertIfNewer, upsertManyIfNewer } from '../shared/entity-version-guard';
import { CardActions } from './card.actions';
import { cardAdapter, CardState, initialCardState } from './card.state';

export const cardFeature = createFeature({
  name: 'cards',
  reducer: createReducer(
    initialCardState,

    on(ColumnActions.loadBoardColumns, (state): CardState => ({ ...state, status: 'loading', error: null })),
    on(ColumnActions.loadBoardColumnsSuccess, (state, { cards }): CardState =>
      cardAdapter.setAll(cards, { ...state, status: 'idle', error: null })
    ),
    on(ColumnActions.loadBoardColumnsFailure, (state, { error }): CardState => ({ ...state, status: 'error', error })),

    on(ColumnActions.deleteColumnSuccess, (state, { id }): CardState =>
      cardAdapter.removeMany((card) => card.columnId === id, state)
    ),

    on(CardActions.createCardSuccess, (state, { card }): CardState => upsertIfNewer(cardAdapter, card, state)),
    on(CardActions.updateCardSuccess, (state, { card }): CardState => upsertIfNewer(cardAdapter, card, state)),
    on(CardActions.loadCardSuccess, (state, { card }): CardState => cardAdapter.upsertOne(card, state)),
    on(CardActions.deleteCardSuccess, (state, { id }): CardState => cardAdapter.removeOne(id, state)),

    on(CardActions.moveCard, (state, { id, request, optimisticPosition }): CardState =>
      cardAdapter.updateOne(
        { id, changes: { columnId: request.targetColumnId, position: optimisticPosition } },
        { ...state, movingIds: [...state.movingIds, id] }
      )
    ),
    on(CardActions.moveCardSuccess, (state, { movedCard, columnCards }): CardState =>
      upsertManyIfNewer(cardAdapter, [movedCard, ...columnCards], {
        ...state,
        movingIds: state.movingIds.filter((movingId) => movingId !== movedCard.id)
      })
    ),
    on(CardActions.moveCardFailure, (state, { previous }): CardState =>
      cardAdapter.upsertOne(previous, {
        ...state,
        movingIds: state.movingIds.filter((movingId) => movingId !== previous.id)
      })
    ),

    on(CardActions.clearCards, (): CardState => initialCardState)
  )
});
