import { createFeature, createReducer, on } from '@ngrx/store';

import { BoardActions } from './board.actions';
import { boardAdapter, BoardState, initialBoardState } from './board.state';

export const boardFeature = createFeature({
  name: 'boards',
  reducer: createReducer(
    initialBoardState,

    on(BoardActions.loadBoards, (state): BoardState => ({ ...state, status: 'loading', error: null })),
    on(BoardActions.loadBoardsSuccess, (state, { boards }): BoardState =>
      boardAdapter.setAll(boards, { ...state, status: 'idle', error: null })
    ),
    on(BoardActions.loadBoardsFailure, (state, { error }): BoardState => ({ ...state, status: 'error', error })),

    on(BoardActions.createBoard, (state): BoardState => ({ ...state, status: 'loading', error: null })),
    on(BoardActions.createBoardSuccess, (state, { board }): BoardState =>
      boardAdapter.addOne(board, { ...state, status: 'idle', error: null })
    ),
    on(BoardActions.createBoardFailure, (state, { error }): BoardState => ({ ...state, status: 'error', error })),

    on(BoardActions.loadBoardDetailSuccess, (state, { board }): BoardState => boardAdapter.upsertOne(board, state)),

    on(BoardActions.updateBoardSuccess, (state, { board }): BoardState => boardAdapter.upsertOne(board, state)),
    on(BoardActions.deleteBoardSuccess, (state, { id }): BoardState => boardAdapter.removeOne(id, state))
  )
});
