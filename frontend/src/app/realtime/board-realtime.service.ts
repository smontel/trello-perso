import { inject, Injectable } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import { Store } from '@ngrx/store';

import { CardActions } from '../cards/card.actions';
import { Card, CardMoveResult } from '../cards/card.models';
import { selectAccessToken } from '../auth/auth.selectors';
import { ColumnActions } from '../columns/column.actions';
import { Column, ColumnMoveResult } from '../columns/column.models';
import { environment } from '../../environments/environment';

interface BoardRealtimeMessage {
  type: string;
  payload: unknown;
}

@Injectable({ providedIn: 'root' })
export class BoardRealtimeService {
  private readonly store = inject(Store);

  private client: Client | null = null;
  private subscription: StompSubscription | null = null;

  connect(boardId: number): void {
    this.disconnect();

    const client = new Client({
      brokerURL: environment.wsUrl,
      reconnectDelay: 5000,
      beforeConnect: () => {
        const token = this.store.selectSignal(selectAccessToken)();
        client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
      },
      onConnect: () => {
        this.subscription = client.subscribe(`/topic/boards/${boardId}`, (message) => this.handleMessage(message));
      }
    });

    this.client = client;
    client.activate();
  }

  disconnect(): void {
    this.subscription?.unsubscribe();
    this.subscription = null;

    const client = this.client;
    this.client = null;
    if (client) {
      void client.deactivate();
    }
  }

  private handleMessage(message: IMessage): void {
    const { type, payload } = JSON.parse(message.body) as BoardRealtimeMessage;

    switch (type) {
      case 'CARD_CREATED':
        this.store.dispatch(CardActions.createCardSuccess({ card: payload as Card }));
        break;
      case 'CARD_UPDATED':
        this.store.dispatch(CardActions.updateCardSuccess({ card: payload as Card }));
        break;
      case 'CARD_DELETED':
        this.store.dispatch(CardActions.deleteCardSuccess({ id: payload as number }));
        break;
      case 'CARD_MOVED':
        this.store.dispatch(CardActions.moveCardSuccess(payload as CardMoveResult));
        break;
      case 'COLUMN_CREATED':
        this.store.dispatch(ColumnActions.createColumnSuccess({ column: payload as Column }));
        break;
      case 'COLUMN_UPDATED':
        this.store.dispatch(ColumnActions.updateColumnSuccess({ column: payload as Column }));
        break;
      case 'COLUMN_DELETED':
        this.store.dispatch(ColumnActions.deleteColumnSuccess({ id: payload as number }));
        break;
      case 'COLUMN_MOVED':
        this.store.dispatch(ColumnActions.moveColumnSuccess(payload as ColumnMoveResult));
        break;
    }
  }
}
