import { BoardActions } from './board.actions';
import { Board } from './board.models';
import { boardFeature } from './board.reducer';
import { initialBoardState } from './board.state';

const reducer = boardFeature.reducer;

function board(overrides: Partial<Board> = {}): Board {
  return {
    id: 1,
    workspaceId: 100,
    name: 'Board',
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides
  };
}

describe('boardReducer', () => {
  it('sets status to loading on loadBoards, then idle + all boards on success', () => {
    const loading = reducer(initialBoardState, BoardActions.loadBoards({ workspaceId: 100 }));
    expect(loading.status).toBe('loading');

    const loaded = reducer(loading, BoardActions.loadBoardsSuccess({ boards: [board(), board({ id: 2 })] }));
    expect(loaded.status).toBe('idle');
    expect(loaded.ids).toEqual([1, 2]);
  });

  it('createBoardSuccess adds the board', () => {
    const state = reducer(initialBoardState, BoardActions.createBoardSuccess({ board: board() }));
    expect(state.entities[1]).toEqual(board());
  });

  it('loadBoardDetailSuccess upserts the board summary (used when opening a board directly)', () => {
    const state = reducer(initialBoardState, BoardActions.loadBoardDetailSuccess({ board: board({ name: 'Depuis le détail' }) }));
    expect(state.entities[1]?.name).toBe('Depuis le détail');
  });
});
