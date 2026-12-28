import { boardFeature } from './board.reducer';
import { boardAdapter } from './board.state';

export const { selectStatus: selectBoardStatus, selectError: selectBoardError } = boardFeature;

export const { selectAll: selectAllBoards, selectEntities: selectBoardEntities } = boardAdapter.getSelectors(
  boardFeature.selectBoardsState
);
