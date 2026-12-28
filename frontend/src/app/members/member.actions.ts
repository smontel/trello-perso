import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { Member, MemberAddRequest, MemberRoleUpdateRequest } from './member.models';

export const MemberActions = createActionGroup({
  source: 'Member',
  events: {
    'Load Members': props<{ workspaceId: number }>(),
    'Load Members Success': props<{ members: Member[] }>(),
    'Load Members Failure': props<{ error: string }>(),

    'Add Member': props<{ workspaceId: number; request: MemberAddRequest }>(),
    'Add Member Success': props<{ member: Member }>(),
    'Add Member Failure': props<{ error: string }>(),

    'Update Member Role': props<{ workspaceId: number; membershipId: number; request: MemberRoleUpdateRequest }>(),
    'Update Member Role Success': props<{ member: Member }>(),
    'Update Member Role Failure': props<{ error: string }>(),

    'Remove Member': props<{ workspaceId: number; membershipId: number }>(),
    'Remove Member Success': props<{ membershipId: number }>(),
    'Remove Member Failure': props<{ error: string }>(),

    'Clear Members': emptyProps()
  }
});
