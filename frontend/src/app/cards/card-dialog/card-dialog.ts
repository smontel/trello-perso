import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

import { Card, CardPriority, CardUpdateRequest, PRIORITY_LABELS } from '../card.models';

export interface CardDialogData {
  card: Card;
}

@Component({
  selector: 'app-card-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  templateUrl: './card-dialog.html'
})
export class CardDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<CardDialog, CardUpdateRequest | undefined>);
  protected readonly data = inject<CardDialogData>(MAT_DIALOG_DATA);

  protected readonly priorities: CardPriority[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];
  protected readonly priorityLabels = PRIORITY_LABELS;

  protected readonly form = this.fb.nonNullable.group({
    name: [this.data.card.name, [Validators.required, Validators.maxLength(200)]],
    description: [this.data.card.description ?? '', [Validators.maxLength(10000)]],
    priority: this.fb.control<CardPriority | null>(this.data.card.priority)
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, description, priority } = this.form.getRawValue();
    this.dialogRef.close({
      name,
      description: description || undefined,
      priority: priority ?? undefined,
      version: this.data.card.version
    });
  }

  protected cancel(): void {
    this.dialogRef.close(undefined);
  }
}
