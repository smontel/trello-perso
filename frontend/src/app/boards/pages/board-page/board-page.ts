import { Component, effect, inject, input, signal } from '@angular/core';
import { MatCardModule } from '@angular/material/card';

import { Board } from '../../board.models';
import { BoardApiService } from '../../board.service';

@Component({
  selector: 'app-board-page',
  imports: [MatCardModule],
  templateUrl: './board-page.html'
})
export class BoardPage {
  private readonly api = inject(BoardApiService);

  readonly id = input.required<string>();

  protected readonly board = signal<Board | null>(null);

  constructor() {
    effect(() => {
      const boardId = Number(this.id());
      this.api.get(boardId).subscribe((board) => this.board.set(board));
    });
  }
}
