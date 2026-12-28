import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatListModule } from '@angular/material/list';
import { RouterLink } from '@angular/router';
import { Actions, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';

import { ConfirmDialog, ConfirmDialogData } from '../../../shared/confirm-dialog/confirm-dialog';
import { WorkspaceActions } from '../../../workspaces/workspace.actions';
import { selectWorkspaceEntities } from '../../../workspaces/workspace.selectors';
import { BoardActions } from '../../board.actions';
import { Board } from '../../board.models';
import { selectAllBoards, selectBoardError, selectBoardStatus } from '../../board.selectors';

@Component({
  selector: 'app-boards-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatListModule,
    MatIconModule
  ],
  templateUrl: './boards-page.html',
  styleUrl: './boards-page.scss'
})
export class BoardsPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly actions$ = inject(Actions);
  private readonly dialog = inject(MatDialog);

  readonly workspaceId = input.required<string>();

  private readonly workspaceIdNum = computed(() => Number(this.workspaceId()));
  private readonly workspaceEntities = this.store.selectSignal(selectWorkspaceEntities);

  protected readonly workspace = computed(() => this.workspaceEntities()[this.workspaceIdNum()]);
  protected readonly canManage = computed(() => {
    const role = this.workspace()?.role;
    return role === 'OWNER' || role === 'ADMIN';
  });

  protected readonly boards = this.store.selectSignal(selectAllBoards);
  protected readonly status = this.store.selectSignal(selectBoardStatus);
  protected readonly error = this.store.selectSignal(selectBoardError);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]]
  });

  protected readonly editingId = signal<number | null>(null);
  protected readonly renameForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]]
  });

  constructor() {
    this.store.dispatch(WorkspaceActions.loadWorkspaces());

    effect(() => {
      this.store.dispatch(BoardActions.loadBoards({ workspaceId: this.workspaceIdNum() }));
    });

    this.actions$.pipe(ofType(BoardActions.createBoardSuccess), takeUntilDestroyed()).subscribe(() => {
      this.form.reset({ name: '' });
    });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.store.dispatch(BoardActions.createBoard({ workspaceId: this.workspaceIdNum(), request: this.form.getRawValue() }));
  }

  protected startRename(board: Board): void {
    this.renameForm.setValue({ name: board.name });
    this.editingId.set(board.id);
  }

  protected cancelRename(): void {
    this.editingId.set(null);
  }

  protected submitRename(board: Board): void {
    if (this.renameForm.invalid) {
      this.renameForm.markAllAsTouched();
      return;
    }
    this.store.dispatch(BoardActions.updateBoard({ id: board.id, request: this.renameForm.getRawValue() }));
    this.editingId.set(null);
  }

  protected deleteBoard(board: Board): void {
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, {
        data: {
          title: 'Supprimer le board',
          message: `Supprimer le board « ${board.name} » et tout son contenu (colonnes, cartes) ?`
        }
      })
      .afterClosed()
      .subscribe((confirmed) => {
        if (confirmed) {
          this.store.dispatch(BoardActions.deleteBoard({ id: board.id }));
        }
      });
  }
}
