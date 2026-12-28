import { Card } from './card.models';
import { selectAllCards, selectCardsByColumn } from './card.selectors';

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 1,
    columnId: 1,
    name: 'Carte',
    description: null,
    position: 1000,
    priority: null,
    version: 1,
    createdAt: '',
    updatedAt: '',
    ...overrides
  };
}

describe('selectAllCards', () => {
  it('sorts cards by position', () => {
    const unsorted = [card({ id: 2, position: 2000 }), card({ id: 1, position: 1000 })];
    expect(selectAllCards.projector(unsorted).map((c) => c.id)).toEqual([1, 2]);
  });
});

describe('selectCardsByColumn', () => {
  it('groups sorted cards by columnId', () => {
    const cards = [
      card({ id: 1, columnId: 10, position: 2000 }),
      card({ id: 2, columnId: 10, position: 1000 }),
      card({ id: 3, columnId: 20, position: 1000 })
    ];

    const grouped = selectCardsByColumn.projector(selectAllCards.projector(cards));

    expect(grouped[10].map((c) => c.id)).toEqual([2, 1]);
    expect(grouped[20].map((c) => c.id)).toEqual([3]);
  });

  it('returns an empty map when there are no cards', () => {
    expect(selectCardsByColumn.projector([])).toEqual({});
  });
});
