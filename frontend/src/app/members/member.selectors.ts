import { memberFeature } from './member.reducer';
import { memberAdapter } from './member.state';

export const { selectStatus: selectMemberStatus, selectError: selectMemberError } = memberFeature;

export const { selectAll: selectAllMembers } = memberAdapter.getSelectors(memberFeature.selectMembersState);
