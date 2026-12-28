export interface Board {
  id: number;
  workspaceId: number;
  name: string;
  createdAt: string;
  updatedAt: string;
}

export interface BoardCreateRequest {
  name: string;
}
