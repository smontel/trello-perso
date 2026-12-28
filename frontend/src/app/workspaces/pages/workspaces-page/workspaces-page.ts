import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatListModule } from '@angular/material/list';
import { RouterLink } from '@angular/router';
import { Actions, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';

import { selectAllWorkspaces, selectWorkspaceError, selectWorkspaceStatus } from '../../workspace.selectors';
import { WorkspaceActions } from '../../workspace.actions';

@Component({
  selector: 'app-workspaces-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatListModule
  ],
  templateUrl: './workspaces-page.html',
  styleUrl: './workspaces-page.scss'
})
export class WorkspacesPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly actions$ = inject(Actions);

  protected readonly workspaces = this.store.selectSignal(selectAllWorkspaces);
  protected readonly status = this.store.selectSignal(selectWorkspaceStatus);
  protected readonly error = this.store.selectSignal(selectWorkspaceError);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(255)]]
  });

  constructor() {
    this.store.dispatch(WorkspaceActions.loadWorkspaces());

    this.actions$.pipe(ofType(WorkspaceActions.createWorkspaceSuccess), takeUntilDestroyed()).subscribe(() => {
      this.form.reset({ name: '', description: '' });
    });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, description } = this.form.getRawValue();
    this.store.dispatch(WorkspaceActions.createWorkspace({ request: { name, description: description || undefined } }));
  }
}
