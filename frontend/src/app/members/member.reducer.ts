import { createFeature, createReducer, on } from '@ngrx/store';

import { MemberActions } from './member.actions';
import { initialMemberState, memberAdapter, MemberState } from './member.state';

export const memberFeature = createFeature({
  name: 'members',
  reducer: createReducer(
    initialMemberState,

    on(MemberActions.loadMembers, (state): MemberState => ({ ...state, status: 'loading', error: null })),
    on(MemberActions.loadMembersSuccess, (state, { members }): MemberState =>
      memberAdapter.setAll(members, { ...state, status: 'idle', error: null })
    ),
    on(MemberActions.loadMembersFailure, (state, { error }): MemberState => ({ ...state, status: 'error', error })),

    on(MemberActions.addMemberSuccess, (state, { member }): MemberState => memberAdapter.upsertOne(member, state)),
    on(MemberActions.updateMemberRoleSuccess, (state, { member }): MemberState => memberAdapter.upsertOne(member, state)),
    on(MemberActions.removeMemberSuccess, (state, { membershipId }): MemberState =>
      memberAdapter.removeOne(membershipId, state)
    ),

    on(MemberActions.clearMembers, (): MemberState => initialMemberState)
  )
});
