import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of, switchMap } from 'rxjs';

import { BoardActions } from '../boards/board.actions';
import { BoardApiService } from '../boards/board.service';
import { httpErrorMessage } from '../shared/http-error';
import { NotificationService } from '../shared/notification.service';
import { ColumnActions } from './column.actions';
import { ColumnApiService } from './column.service';

@Injectable()
export class ColumnEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ColumnApiService);
  private readonly boardApi = inject(BoardApiService);
  private readonly notifications = inject(NotificationService);

  loadBoardColumns$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ColumnActions.loadBoardColumns),
      switchMap(({ boardId }) =>
        this.boardApi.get(boardId).pipe(
          mergeMap((detail) => {
            const columns = detail.columns.map(({ cards, ...column }) => column);
            const cards = detail.columns.flatMap((column) => column.cards);
            const { columns: _columns, ...board } = detail;
            return [ColumnActions.loadBoardColumnsSuccess({ columns, cards }), BoardActions.loadBoardDetailSuccess({ board })];
          }),
          catchError((error: unknown) => of(ColumnActions.loadBoardColumnsFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  createColumn$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ColumnActions.createColumn),
      mergeMap(({ boardId, request }) =>
        this.api.create(boardId, request).pipe(
          map((column) => ColumnActions.createColumnSuccess({ column })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(ColumnActions.createColumnFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  updateColumn$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ColumnActions.updateColumn),
      mergeMap(({ boardId, id, request }) =>
        this.api.update(id, request).pipe(
          map((column) => ColumnActions.updateColumnSuccess({ column })),
          catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse && error.status === 409) {
              this.notifications.error('Cette colonne a été modifiée entre-temps. Board rechargé.');
              return of(ColumnActions.loadBoardColumns({ boardId }));
            }
            this.notifications.error(httpErrorMessage(error));
            return of(ColumnActions.updateColumnFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  deleteColumn$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ColumnActions.deleteColumn),
      mergeMap(({ id }) =>
        this.api.delete(id).pipe(
          map(() => ColumnActions.deleteColumnSuccess({ id })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(ColumnActions.deleteColumnFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  moveColumn$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ColumnActions.moveColumn),
      mergeMap(({ id, boardId, previous, request }) =>
        this.api.move(id, request).pipe(
          map(({ movedColumn, boardColumns }) => ColumnActions.moveColumnSuccess({ movedColumn, boardColumns })),
          catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse && error.status === 409) {
              this.notifications.error('Conflit de version pendant le déplacement de la colonne. Board rechargé.');
              return of(ColumnActions.moveColumnFailure({ previous }), ColumnActions.loadBoardColumns({ boardId }));
            }
            this.notifications.error(httpErrorMessage(error));
            return of(ColumnActions.moveColumnFailure({ previous }));
          })
        )
      )
    )
  );
}
