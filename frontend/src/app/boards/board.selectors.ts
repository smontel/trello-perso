import { boardFeature } from './board.reducer';
import { boardAdapter } from './board.state';

export const { selectStatus: selectBoardStatus, selectError: selectBoardError } = boardFeature;

export const { selectAll: selectAllBoards } = boardAdapter.getSelectors(boardFeature.selectBoardsState);
