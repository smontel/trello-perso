import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideMockActions } from '@ngrx/effects/testing';
import { Observable, Subject, of, throwError } from 'rxjs';

import { ColumnActions } from '../columns/column.actions';
import { NotificationService } from '../shared/notification.service';
import { CardActions } from './card.actions';
import { CardEffects } from './card.effects';
import { Card, CardMoveResult } from './card.models';
import { CardApiService } from './card.service';

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 1,
    columnId: 10,
    name: 'Carte',
    description: null,
    position: 1000,
    priority: null,
    version: 3,
    createdAt: '',
    updatedAt: '',
    ...overrides
  };
}

describe('CardEffects.moveCard$', () => {
  let actions$: Subject<unknown>;
  let move: (id: number, request: unknown) => Observable<CardMoveResult>;
  let notifyError: (message: string) => void;
  let effects: CardEffects;

  beforeEach(() => {
    actions$ = new Subject();
    move = () => of({} as CardMoveResult);
    notifyError = () => undefined;

    TestBed.configureTestingModule({
      providers: [
        CardEffects,
        provideMockActions(() => actions$),
        { provide: CardApiService, useValue: { move: (id: number, request: unknown) => move(id, request) } },
        { provide: NotificationService, useValue: { error: (m: string) => notifyError(m), info: () => undefined } }
      ]
    });

    effects = TestBed.inject(CardEffects);
  });

  it('on success, dispatches moveCardSuccess carrying the server-confirmed version', () => {
    const previous = card({ version: 3 });
    const moved = card({ position: 1500, version: 4 });
    move = () => of({ movedCard: moved, columnCards: [moved] });

    const results: unknown[] = [];
    effects.moveCard$.subscribe((action) => results.push(action));

    actions$.next(
      CardActions.moveCard({
        id: 1,
        boardId: 99,
        previous,
        optimisticPosition: 1250,
        request: { targetColumnId: 10, version: 3 }
      })
    );

    expect(results).toEqual([CardActions.moveCardSuccess({ movedCard: moved, columnCards: [moved] })]);
  });

  it('on 409, rolls back to the previous card, reloads the board, and notifies the user', () => {
    const previous = card({ version: 3 });
    const notified: string[] = [];
    notifyError = (message) => notified.push(message);
    move = () => throwError(() => new HttpErrorResponse({ status: 409, error: { detail: 'Version périmée' } }));

    const results: unknown[] = [];
    effects.moveCard$.subscribe((action) => results.push(action));

    actions$.next(
      CardActions.moveCard({
        id: 1,
        boardId: 99,
        previous,
        optimisticPosition: 1250,
        request: { targetColumnId: 10, version: 3 }
      })
    );

    expect(results).toEqual([CardActions.moveCardFailure({ previous }), ColumnActions.loadBoardColumns({ boardId: 99 })]);
    expect(notified).toHaveLength(1);
    expect(notified[0]).toContain('Conflit de version');
  });

  it('on a non-409 error, rolls back but does not reload the board', () => {
    const previous = card({ version: 3 });
    move = () => throwError(() => new HttpErrorResponse({ status: 403, error: { detail: 'Droits insuffisants' } }));

    const results: unknown[] = [];
    effects.moveCard$.subscribe((action) => results.push(action));

    actions$.next(
      CardActions.moveCard({
        id: 1,
        boardId: 99,
        previous,
        optimisticPosition: 1250,
        request: { targetColumnId: 10, version: 3 }
      })
    );

    expect(results).toEqual([CardActions.moveCardFailure({ previous })]);
  });
});
