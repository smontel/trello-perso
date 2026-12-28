import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, mergeMap, of } from 'rxjs';

import { httpErrorMessage } from '../shared/http-error';
import { NotificationService } from '../shared/notification.service';
import { MemberActions } from './member.actions';
import { MemberApiService } from './member.service';

@Injectable()
export class MemberEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(MemberApiService);
  private readonly notifications = inject(NotificationService);

  loadMembers$ = createEffect(() =>
    this.actions$.pipe(
      ofType(MemberActions.loadMembers),
      mergeMap(({ workspaceId }) =>
        this.api.list(workspaceId).pipe(
          map((members) => MemberActions.loadMembersSuccess({ members })),
          catchError((error: unknown) => of(MemberActions.loadMembersFailure({ error: httpErrorMessage(error) })))
        )
      )
    )
  );

  addMember$ = createEffect(() =>
    this.actions$.pipe(
      ofType(MemberActions.addMember),
      mergeMap(({ workspaceId, request }) =>
        this.api.add(workspaceId, request).pipe(
          map((member) => MemberActions.addMemberSuccess({ member })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(MemberActions.addMemberFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  updateMemberRole$ = createEffect(() =>
    this.actions$.pipe(
      ofType(MemberActions.updateMemberRole),
      mergeMap(({ workspaceId, membershipId, request }) =>
        this.api.updateRole(workspaceId, membershipId, request).pipe(
          map((member) => MemberActions.updateMemberRoleSuccess({ member })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(MemberActions.updateMemberRoleFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );

  removeMember$ = createEffect(() =>
    this.actions$.pipe(
      ofType(MemberActions.removeMember),
      mergeMap(({ workspaceId, membershipId }) =>
        this.api.remove(workspaceId, membershipId).pipe(
          map(() => MemberActions.removeMemberSuccess({ membershipId })),
          catchError((error: unknown) => {
            this.notifications.error(httpErrorMessage(error));
            return of(MemberActions.removeMemberFailure({ error: httpErrorMessage(error) }));
          })
        )
      )
    )
  );
}
