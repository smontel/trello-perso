import { createSelector } from '@ngrx/store';

import { columnFeature } from './column.reducer';
import { columnAdapter } from './column.state';

export const {
  selectStatus: selectColumnStatus,
  selectError: selectColumnError,
  selectMovingIds: selectMovingColumnIds
} = columnFeature;

export const { selectAll: selectAllColumnsUnsorted } = columnAdapter.getSelectors(columnFeature.selectColumnsState);

export const selectAllColumns = createSelector(selectAllColumnsUnsorted, (columns) =>
  [...columns].sort((a, b) => a.position - b.position)
);
