import { Component, computed, DestroyRef, effect, inject, input } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';

import { selectBoardEntities } from '../../board.selectors';
import { selectAllColumns, selectColumnError, selectColumnStatus } from '../../../columns/column.selectors';
import { ColumnActions } from '../../../columns/column.actions';
import { ColumnComponent } from '../../../columns/column/column';
import { CardActions } from '../../../cards/card.actions';
import { selectWorkspaceEntities } from '../../../workspaces/workspace.selectors';
import { WorkspaceActions } from '../../../workspaces/workspace.actions';

@Component({
  selector: 'app-board-page',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule, ColumnComponent],
  templateUrl: './board-page.html',
  styleUrl: './board-page.scss'
})
export class BoardPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly destroyRef = inject(DestroyRef);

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
    });

    this.destroyRef.onDestroy(() => {
      this.store.dispatch(ColumnActions.clearColumns());
      this.store.dispatch(CardActions.clearCards());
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
}
