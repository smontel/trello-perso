import { MemberActions } from './member.actions';
import { Member } from './member.models';
import { memberFeature } from './member.reducer';
import { initialMemberState } from './member.state';

const reducer = memberFeature.reducer;

function member(overrides: Partial<Member> = {}): Member {
  return {
    membershipId: 1,
    userId: 10,
    username: 'bob',
    firstName: 'Bob',
    lastName: 'B',
    role: 'MEMBER',
    ...overrides
  };
}

describe('memberReducer', () => {
  it('sets status to loading on loadMembers, then idle + all members on success', () => {
    const loading = reducer(initialMemberState, MemberActions.loadMembers({ workspaceId: 100 }));
    expect(loading.status).toBe('loading');

    const loaded = reducer(loading, MemberActions.loadMembersSuccess({ members: [member(), member({ membershipId: 2 })] }));
    expect(loaded.status).toBe('idle');
    expect(loaded.ids).toEqual([1, 2]);
  });

  it('addMemberSuccess upserts by membershipId', () => {
    const state = reducer(initialMemberState, MemberActions.addMemberSuccess({ member: member() }));
    expect(state.entities[1]).toEqual(member());
  });

  it('updateMemberRoleSuccess updates the role in place', () => {
    const initial = reducer(initialMemberState, MemberActions.addMemberSuccess({ member: member({ role: 'MEMBER' }) }));
    const state = reducer(initial, MemberActions.updateMemberRoleSuccess({ member: member({ role: 'ADMIN' }) }));
    expect(state.entities[1]?.role).toBe('ADMIN');
  });

  it('removeMemberSuccess removes the member and is a no-op if already absent', () => {
    const initial = reducer(initialMemberState, MemberActions.addMemberSuccess({ member: member() }));
    const removed = reducer(initial, MemberActions.removeMemberSuccess({ membershipId: 1 }));
    expect(removed.entities[1]).toBeUndefined();
    expect(reducer(removed, MemberActions.removeMemberSuccess({ membershipId: 1 })).entities[1]).toBeUndefined();
  });

  it('clearMembers resets to the initial state', () => {
    const initial = reducer(initialMemberState, MemberActions.addMemberSuccess({ member: member() }));
    expect(reducer(initial, MemberActions.clearMembers())).toEqual(initialMemberState);
  });
});
