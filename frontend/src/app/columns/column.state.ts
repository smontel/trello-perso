import { createEntityAdapter, EntityState } from '@ngrx/entity';

import { Column } from './column.models';

export interface ColumnState extends EntityState<Column> {
  status: 'idle' | 'loading' | 'error';
  error: string | null;
  movingIds: number[];
}

export const columnAdapter = createEntityAdapter<Column>();

export const initialColumnState: ColumnState = columnAdapter.getInitialState({
  status: 'idle',
  error: null,
  movingIds: []
});
