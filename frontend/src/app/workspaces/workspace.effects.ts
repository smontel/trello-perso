import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of, switchMap } from 'rxjs';

import { httpErrorMessage } from '../shared/http-error';
import { NotificationService } from '../shared/notification.service';
import { WorkspaceActions } from './workspace.actions';
import { WorkspaceApiService } from './workspace.service';

@Injectable()
export class WorkspaceEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(WorkspaceApiService);
  private readonly notifications = inject(NotificationService);

  loadWorkspaces$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WorkspaceActions.loadWorkspaces),
      switchMap(() =>
        this.api.list().pipe(
          map((workspaces) => WorkspaceActions.loadWorkspacesSuccess({ workspaces })),
          catchError((error: unknown) => of(WorkspaceActions.loadWorkspacesFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  createWorkspace$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WorkspaceActions.createWorkspace),
      switchMap(({ request }) =>
        this.api.create(request).pipe(
          map((workspace) => WorkspaceActions.createWorkspaceSuccess({ workspace })),
          catchError((error: unknown) => of(WorkspaceActions.createWorkspaceFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  updateWorkspace$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WorkspaceActions.updateWorkspace),
      mergeMap(({ id, request }) =>
        this.api.update(id, request).pipe(
          map((workspace) => WorkspaceActions.updateWorkspaceSuccess({ workspace })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(WorkspaceActions.updateWorkspaceFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  deleteWorkspace$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WorkspaceActions.deleteWorkspace),
      mergeMap(({ id }) =>
        this.api.remove(id).pipe(
          map(() => WorkspaceActions.deleteWorkspaceSuccess({ id })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(WorkspaceActions.deleteWorkspaceFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );
}
