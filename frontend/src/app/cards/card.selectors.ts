import { createSelector } from '@ngrx/store';

import { cardFeature } from './card.reducer';
import { cardAdapter } from './card.state';
import { Card } from './card.models';

export const { selectMovingIds: selectMovingCardIds } = cardFeature;

export const { selectAll: selectAllCardsUnsorted } = cardAdapter.getSelectors(cardFeature.selectCardsState);

export const selectAllCards = createSelector(selectAllCardsUnsorted, (cards) =>
  [...cards].sort((a, b) => a.position - b.position)
);

export const selectCardsByColumn = createSelector(selectAllCards, (cards) => {
  const map: Record<number, Card[]> = {};
  for (const card of cards) {
    (map[card.columnId] ??= []).push(card);
  }
  return map;
});
