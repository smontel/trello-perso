import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, computed, effect, inject, input } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatListModule } from '@angular/material/list';
import { RouterLink } from '@angular/router';
import { Actions, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';

import { selectWorkspaceEntities } from '../../../workspaces/workspace.selectors';
import { WorkspaceActions } from '../../../workspaces/workspace.actions';
import { BoardActions } from '../../board.actions';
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
    MatListModule
  ],
  templateUrl: './boards-page.html',
  styleUrl: './boards-page.scss'
})
export class BoardsPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly actions$ = inject(Actions);

  readonly workspaceId = input.required<string>();

  private readonly workspaceIdNum = computed(() => Number(this.workspaceId()));
  private readonly workspaceEntities = this.store.selectSignal(selectWorkspaceEntities);

  protected readonly workspace = computed(() => this.workspaceEntities()[this.workspaceIdNum()]);
  protected readonly canCreateBoard = computed(() => {
    const role = this.workspace()?.role;
    return role === 'OWNER' || role === 'ADMIN';
  });

  protected readonly boards = this.store.selectSignal(selectAllBoards);
  protected readonly status = this.store.selectSignal(selectBoardStatus);
  protected readonly error = this.store.selectSignal(selectBoardError);

  protected readonly form = this.fb.nonNullable.group({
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
}
