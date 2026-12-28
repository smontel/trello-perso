import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of, switchMap } from 'rxjs';

import { httpErrorMessage } from '../shared/http-error';
import { NotificationService } from '../shared/notification.service';
import { BoardActions } from './board.actions';
import { BoardApiService } from './board.service';

@Injectable()
export class BoardEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(BoardApiService);
  private readonly notifications = inject(NotificationService);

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

  updateBoard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(BoardActions.updateBoard),
      mergeMap(({ id, request }) =>
        this.api.update(id, request).pipe(
          map((board) => BoardActions.updateBoardSuccess({ board })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(BoardActions.updateBoardFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  deleteBoard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(BoardActions.deleteBoard),
      mergeMap(({ id }) =>
        this.api.remove(id).pipe(
          map(() => BoardActions.deleteBoardSuccess({ id })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(BoardActions.deleteBoardFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );
}
