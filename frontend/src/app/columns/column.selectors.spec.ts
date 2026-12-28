import { Column } from './column.models';
import { selectAllColumns } from './column.selectors';

function column(overrides: Partial<Column> = {}): Column {
  return {
    id: 1,
    boardId: 1,
    name: 'Colonne',
    position: 1000,
    version: 1,
    createdAt: '',
    updatedAt: '',
    ...overrides
  };
}

describe('selectAllColumns', () => {
  it('sorts columns by position regardless of entity-adapter insertion order', () => {
    const unsorted = [column({ id: 3, position: 3000 }), column({ id: 1, position: 1000 }), column({ id: 2, position: 2000 })];
    const sorted = selectAllColumns.projector(unsorted);
    expect(sorted.map((c) => c.id)).toEqual([1, 2, 3]);
  });

  it('does not mutate the array it was given', () => {
    const unsorted = [column({ id: 2, position: 2000 }), column({ id: 1, position: 1000 })];
    selectAllColumns.projector(unsorted);
    expect(unsorted.map((c) => c.id)).toEqual([2, 1]);
  });
});
