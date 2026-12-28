import { createEntityAdapter, EntityState } from '@ngrx/entity';

import { Member } from './member.models';

export interface MemberState extends EntityState<Member> {
  status: 'idle' | 'loading' | 'error';
  error: string | null;
}

export const memberAdapter = createEntityAdapter<Member>({
  selectId: (member) => member.membershipId
});

export const initialMemberState: MemberState = memberAdapter.getInitialState({
  status: 'idle',
  error: null
});
