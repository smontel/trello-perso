import { createEntityAdapter, EntityState } from '@ngrx/entity';

import { Board } from './board.models';

export interface BoardState extends EntityState<Board> {
  status: 'idle' | 'loading' | 'error';
  error: string | null;
}

export const boardAdapter = createEntityAdapter<Board>();

export const initialBoardState: BoardState = boardAdapter.getInitialState({
  status: 'idle',
  error: null
});
