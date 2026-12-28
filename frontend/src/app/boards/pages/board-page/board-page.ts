import { CdkDrag, CdkDragDrop, CdkDropList, moveItemInArray } from '@angular/cdk/drag-drop';
import { Component, computed, DestroyRef, effect, inject, input } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';

import { CardActions } from '../../../cards/card.actions';
import { ColumnActions } from '../../../columns/column.actions';
import { Column } from '../../../columns/column.models';
import { selectAllColumns, selectColumnError, selectColumnStatus, selectMovingColumnIds } from '../../../columns/column.selectors';
import { ColumnComponent } from '../../../columns/column/column';
import { BoardRealtimeService } from '../../../realtime/board-realtime.service';
import { WorkspaceActions } from '../../../workspaces/workspace.actions';
import { selectWorkspaceEntities } from '../../../workspaces/workspace.selectors';
import { selectBoardEntities } from '../../board.selectors';

@Component({
  selector: 'app-board-page',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule, ColumnComponent, CdkDropList, CdkDrag],
  templateUrl: './board-page.html',
  styleUrl: './board-page.scss'
})
export class BoardPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly destroyRef = inject(DestroyRef);
  private readonly realtime = inject(BoardRealtimeService);

  readonly id = input.required<string>();

  protected readonly boardIdNum = computed(() => Number(this.id()));

  private readonly boardEntities = this.store.selectSignal(selectBoardEntities);
  private readonly workspaceEntities = this.store.selectSignal(selectWorkspaceEntities);

  protected readonly board = computed(() => this.boardEntities()[this.boardIdNum()]);
  protected readonly workspace = computed(() => {
    const workspaceId = this.board()?.workspaceId;
    return workspaceId !== undefined ? this.workspaceEntities()[workspaceId] : undefined;
  });
  protected readonly canManageColumns = computed(() => {
    const role = this.workspace()?.role;
    return role === 'OWNER' || role === 'ADMIN';
  });

  protected readonly columns = this.store.selectSignal(selectAllColumns);
  protected readonly status = this.store.selectSignal(selectColumnStatus);
  protected readonly error = this.store.selectSignal(selectColumnError);
  protected readonly columnDropListIds = computed(() => this.columns().map((column) => `cards-${column.id}`));

  private readonly movingColumnIds = this.store.selectSignal(selectMovingColumnIds);
  protected isColumnMoving(id: number): boolean {
    return this.movingColumnIds().includes(id);
  }

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]]
  });

  constructor() {
    this.store.dispatch(WorkspaceActions.loadWorkspaces());

    effect(() => {
      const boardId = this.boardIdNum();
      this.store.dispatch(ColumnActions.clearColumns());
      this.store.dispatch(CardActions.clearCards());
      this.store.dispatch(ColumnActions.loadBoardColumns({ boardId }));
      this.realtime.connect(boardId);
    });

    this.destroyRef.onDestroy(() => {
      this.store.dispatch(ColumnActions.clearColumns());
      this.store.dispatch(CardActions.clearCards());
      this.realtime.disconnect();
    });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.store.dispatch(ColumnActions.createColumn({ boardId: this.boardIdNum(), request: this.form.getRawValue() }));
    this.form.reset({ name: '' });
  }

  protected onColumnDropped(event: CdkDragDrop<Column[]>): void {
    if (event.previousIndex === event.currentIndex) {
      return;
    }

    const movedColumn = event.item.data as Column;
    const reordered = [...event.container.data];
    moveItemInArray(reordered, event.previousIndex, event.currentIndex);

    const previousColumn = reordered[event.currentIndex - 1] as Column | undefined;
    const nextColumn = reordered[event.currentIndex + 1] as Column | undefined;
    const optimisticPosition = nextColumn
      ? ((previousColumn?.position ?? 0) + nextColumn.position) / 2
      : (previousColumn?.position ?? 0) + 1000;

    this.store.dispatch(
      ColumnActions.moveColumn({
        id: movedColumn.id,
        boardId: this.boardIdNum(),
        previous: movedColumn,
        optimisticPosition,
        request: { previousColumnId: previousColumn?.id, version: movedColumn.version }
      })
    );
  }
}
