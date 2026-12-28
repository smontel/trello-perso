import { createEntityAdapter, EntityState } from '@ngrx/entity';

import { Card } from './card.models';

export interface CardState extends EntityState<Card> {
  status: 'idle' | 'loading' | 'error';
  error: string | null;
}

export const cardAdapter = createEntityAdapter<Card>();

export const initialCardState: CardState = cardAdapter.getInitialState({
  status: 'idle',
  error: null
});
