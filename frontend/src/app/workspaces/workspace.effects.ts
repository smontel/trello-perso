import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, of, switchMap } from 'rxjs';

import { httpErrorMessage } from '../shared/http-error';
import { WorkspaceActions } from './workspace.actions';
import { WorkspaceApiService } from './workspace.service';

@Injectable()
export class WorkspaceEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(WorkspaceApiService);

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
}
