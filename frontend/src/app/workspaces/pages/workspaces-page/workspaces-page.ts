import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, inject, signal } from '@angular/core';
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
import { WorkspaceActions } from '../../workspace.actions';
import { Workspace } from '../../workspace.models';
import { selectAllWorkspaces, selectWorkspaceError, selectWorkspaceStatus } from '../../workspace.selectors';

@Component({
  selector: 'app-workspaces-page',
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
  templateUrl: './workspaces-page.html',
  styleUrl: './workspaces-page.scss'
})
export class WorkspacesPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly actions$ = inject(Actions);
  private readonly dialog = inject(MatDialog);

  protected readonly workspaces = this.store.selectSignal(selectAllWorkspaces);
  protected readonly status = this.store.selectSignal(selectWorkspaceStatus);
  protected readonly error = this.store.selectSignal(selectWorkspaceError);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(255)]]
  });

  protected readonly editingId = signal<number | null>(null);
  protected readonly renameForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(255)]]
  });

  constructor() {
    this.store.dispatch(WorkspaceActions.loadWorkspaces());

    this.actions$.pipe(ofType(WorkspaceActions.createWorkspaceSuccess), takeUntilDestroyed()).subscribe(() => {
      this.form.reset({ name: '', description: '' });
    });
  }

  protected canManage(workspace: Workspace): boolean {
    return workspace.role === 'OWNER' || workspace.role === 'ADMIN';
  }

  protected canDelete(workspace: Workspace): boolean {
    return workspace.role === 'OWNER';
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, description } = this.form.getRawValue();
    this.store.dispatch(WorkspaceActions.createWorkspace({ request: { name, description: description || undefined } }));
  }

  protected startRename(workspace: Workspace): void {
    this.renameForm.setValue({ name: workspace.name, description: workspace.description ?? '' });
    this.editingId.set(workspace.id);
  }

  protected cancelRename(): void {
    this.editingId.set(null);
  }

  protected submitRename(workspace: Workspace): void {
    if (this.renameForm.invalid) {
      this.renameForm.markAllAsTouched();
      return;
    }
    const { name, description } = this.renameForm.getRawValue();
    this.store.dispatch(WorkspaceActions.updateWorkspace({ id: workspace.id, request: { name, description: description || undefined } }));
    this.editingId.set(null);
  }

  protected deleteWorkspace(workspace: Workspace): void {
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, {
        data: {
          title: 'Supprimer le workspace',
          message: `Supprimer le workspace « ${workspace.name} » et tout son contenu (boards, colonnes, cartes) ?`
        }
      })
      .afterClosed()
      .subscribe((confirmed) => {
        if (confirmed) {
          this.store.dispatch(WorkspaceActions.deleteWorkspace({ id: workspace.id }));
        }
      });
  }
}
