import { ColumnWithCards } from '../columns/column.models';

export interface Board {
  id: number;
  workspaceId: number;
  name: string;
  createdAt: string;
  updatedAt: string;
}

export interface BoardDetail extends Board {
  columns: ColumnWithCards[];
}

export interface BoardCreateRequest {
  name: string;
}

export interface BoardUpdateRequest {
  name: string;
}
