import { Card } from '../cards/card.models';

export interface Column {
  id: number;
  boardId: number;
  name: string;
  position: number;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface ColumnWithCards extends Column {
  cards: Card[];
}

export interface ColumnCreateRequest {
  name: string;
}

export interface ColumnUpdateRequest {
  name: string;
  version: number;
}

export interface ColumnMoveRequest {
  previousColumnId?: number;
  version: number;
}

export interface ColumnMoveResult {
  movedColumn: Column;
  boardColumns: Column[];
}
