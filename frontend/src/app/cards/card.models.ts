export type CardPriority = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW';

export const PRIORITY_LABELS: Record<CardPriority, string> = {
  CRITICAL: 'Critique',
  HIGH: 'Haute',
  MEDIUM: 'Moyenne',
  LOW: 'Basse'
};

export interface Card {
  id: number;
  columnId: number;
  name: string;
  description: string | null;
  position: number;
  priority: CardPriority | null;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface CardCreateRequest {
  name: string;
  description?: string;
  priority?: CardPriority;
}

export interface CardUpdateRequest {
  name: string;
  description?: string;
  priority?: CardPriority;
  version: number;
}

export interface CardMoveRequest {
  targetColumnId: number;
  previousCardId?: number;
  version: number;
}

export interface CardMoveResult {
  movedCard: Card;
  columnCards: Card[];
}
