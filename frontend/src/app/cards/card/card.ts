import { Component, inject, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { Store } from '@ngrx/store';

import { CardActions } from '../card.actions';
import { Card, CardUpdateRequest, PRIORITY_LABELS } from '../card.models';
import { CardDialog, CardDialogData } from '../card-dialog/card-dialog';

@Component({
  selector: 'app-card',
  imports: [MatCardModule, MatButtonModule, MatIconModule],
  templateUrl: './card.html',
  styleUrl: './card.scss'
})
export class CardComponent {
  private readonly store = inject(Store);
  private readonly dialog = inject(MatDialog);

  readonly card = input.required<Card>();

  protected readonly priorityLabels = PRIORITY_LABELS;

  protected edit(): void {
    this.dialog
      .open<CardDialog, CardDialogData, CardUpdateRequest | undefined>(CardDialog, { data: { card: this.card() } })
      .afterClosed()
      .subscribe((result) => {
        if (result) {
          this.store.dispatch(CardActions.updateCard({ id: this.card().id, request: result }));
        }
      });
  }

  protected delete(): void {
    if (confirm('Supprimer cette carte ?')) {
      this.store.dispatch(CardActions.deleteCard({ id: this.card().id }));
    }
  }
}
