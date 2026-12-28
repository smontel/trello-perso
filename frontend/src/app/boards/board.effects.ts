import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, of, switchMap } from 'rxjs';

import { httpErrorMessage } from '../shared/http-error';
import { BoardActions } from './board.actions';
import { BoardApiService } from './board.service';

@Injectable()
export class BoardEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(BoardApiService);

  loadBoards$ = createEffect(() =>
    this.actions$.pipe(
      ofType(BoardActions.loadBoards),
      switchMap(({ workspaceId }) =>
        this.api.listForWorkspace(workspaceId).pipe(
          map((boards) => BoardActions.loadBoardsSuccess({ boards })),
          catchError((error: unknown) => of(BoardActions.loadBoardsFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  createBoard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(BoardActions.createBoard),
      switchMap(({ workspaceId, request }) =>
        this.api.create(workspaceId, request).pipe(
          map((board) => BoardActions.createBoardSuccess({ board })),
          catchError((error: unknown) => of(BoardActions.createBoardFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );
}
