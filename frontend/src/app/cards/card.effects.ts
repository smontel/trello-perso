import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of } from 'rxjs';

import { ColumnActions } from '../columns/column.actions';
import { NotificationService } from '../shared/notification.service';
import { httpErrorMessage } from '../shared/http-error';
import { CardActions } from './card.actions';
import { CardApiService } from './card.service';

@Injectable()
export class CardEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(CardApiService);
  private readonly notifications = inject(NotificationService);

  createCard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(CardActions.createCard),
      mergeMap(({ columnId, request }) =>
        this.api.create(columnId, request).pipe(
          map((card) => CardActions.createCardSuccess({ card })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(CardActions.createCardFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  updateCard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(CardActions.updateCard),
      mergeMap(({ id, request }) =>
        this.api.update(id, request).pipe(
          map((card) => CardActions.updateCardSuccess({ card })),
          catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse && error.status === 409) {
              this.notifications.error('Cette carte a été modifiée entre-temps. Dernière version rechargée.');
              return of(CardActions.loadCard({ id }));
            }
            this.notifications.error(httpErrorMessage(error));
            return of(CardActions.updateCardFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  loadCard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(CardActions.loadCard),
      mergeMap(({ id }) =>
        this.api.get(id).pipe(
          map((card) => CardActions.loadCardSuccess({ card })),
          catchError((error: unknown) => of(CardActions.loadCardFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  deleteCard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(CardActions.deleteCard),
      mergeMap(({ id }) =>
        this.api.delete(id).pipe(
          map(() => CardActions.deleteCardSuccess({ id })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(CardActions.deleteCardFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  moveCard$ = createEffect(() =>
    this.actions$.pipe(
      ofType(CardActions.moveCard),
      mergeMap(({ id, boardId, previous, request }) =>
        this.api.move(id, request).pipe(
          map(({ movedCard, columnCards }) => CardActions.moveCardSuccess({ movedCard, columnCards })),
          catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse && error.status === 409) {
              this.notifications.error('Conflit de version pendant le déplacement de la carte. Board rechargé.');
              return of(CardActions.moveCardFailure({ previous }), ColumnActions.loadBoardColumns({ boardId }));
            }
            this.notifications.error(httpErrorMessage(error));
            return of(CardActions.moveCardFailure({ previous }));
          })
        )
      )
    )
  );
}
