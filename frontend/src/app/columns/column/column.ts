import { Component, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Store } from '@ngrx/store';

import { CardActions } from '../../cards/card.actions';
import { selectCardsByColumn } from '../../cards/card.selectors';
import { CardComponent } from '../../cards/card/card';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog/confirm-dialog';
import { ColumnActions } from '../column.actions';
import { Column } from '../column.models';

@Component({
  selector: 'app-column',
  imports: [ReactiveFormsModule, MatCardModule, MatButtonModule, MatIconModule, MatFormFieldModule, MatInputModule, CardComponent],
  templateUrl: './column.html',
  styleUrl: './column.scss'
})
export class ColumnComponent {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly dialog = inject(MatDialog);

  readonly column = input.required<Column>();
  readonly boardId = input.required<number>();
  readonly canManage = input.required<boolean>();

  private readonly cardsByColumn = this.store.selectSignal(selectCardsByColumn);
  protected readonly cards = computed(() => this.cardsByColumn()[this.column().id] ?? []);

  protected readonly editing = signal(false);

  protected readonly renameForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]]
  });

  protected readonly cardForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(200)]]
  });

  protected startRename(): void {
    this.renameForm.setValue({ name: this.column().name });
    this.editing.set(true);
  }

  protected cancelRename(): void {
    this.editing.set(false);
  }

  protected submitRename(): void {
    if (this.renameForm.invalid) {
      this.renameForm.markAllAsTouched();
      return;
    }
    this.store.dispatch(
      ColumnActions.updateColumn({
        boardId: this.boardId(),
        id: this.column().id,
        request: { name: this.renameForm.getRawValue().name, version: this.column().version }
      })
    );
    this.editing.set(false);
  }

  protected deleteColumn(): void {
    const count = this.cards().length;
    const message =
      count > 0
        ? `Supprimer la colonne « ${this.column().name} » et ses ${count} carte(s) ?`
        : `Supprimer la colonne « ${this.column().name} » ?`;
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, {
        data: { title: 'Supprimer la colonne', message }
      })
      .afterClosed()
      .subscribe((confirmed) => {
        if (confirmed) {
          this.store.dispatch(ColumnActions.deleteColumn({ id: this.column().id }));
        }
      });
  }

  protected submitCard(): void {
    if (this.cardForm.invalid) {
      this.cardForm.markAllAsTouched();
      return;
    }
    this.store.dispatch(CardActions.createCard({ columnId: this.column().id, request: this.cardForm.getRawValue() }));
    this.cardForm.reset({ name: '' });
  }
}
