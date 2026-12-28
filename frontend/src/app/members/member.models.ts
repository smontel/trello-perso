import { WorkspaceRole } from '../workspaces/workspace.models';

export interface Member {
  membershipId: number;
  userId: number;
  username: string;
  firstName: string;
  lastName: string;
  role: WorkspaceRole;
}

export interface MemberAddRequest {
  username: string;
}

export interface MemberRoleUpdateRequest {
  role: WorkspaceRole;
}
