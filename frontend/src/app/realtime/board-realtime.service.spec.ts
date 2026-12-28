import { TestBed } from '@angular/core/testing';
import { IMessage } from '@stomp/stompjs';
import { provideState, provideStore, Store } from '@ngrx/store';

import { CardActions } from '../cards/card.actions';
import { Card } from '../cards/card.models';
import { cardFeature } from '../cards/card.reducer';
import { selectAllCards } from '../cards/card.selectors';
import { BoardRealtimeService } from './board-realtime.service';

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 1,
    columnId: 10,
    name: 'Carte',
    description: null,
    position: 1000,
    priority: null,
    version: 3,
    createdAt: '',
    updatedAt: '',
    ...overrides
  };
}

function message(type: string, payload: unknown): IMessage {
  return { body: JSON.stringify({ type, payload }) } as IMessage;
}

describe('BoardRealtimeService', () => {
  let service: BoardRealtimeService;
  let store: Store;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideStore(), provideState(cardFeature)]
    });

    service = TestBed.inject(BoardRealtimeService);
    store = TestBed.inject(Store);
    store.dispatch(CardActions.createCardSuccess({ card: card({ version: 3, name: 'Local' }) }));
  });

  function handle(type: string, payload: unknown): void {
    (service as unknown as { handleMessage: (m: IMessage) => void }).handleMessage(message(type, payload));
  }

  function localCard(): Card | undefined {
    return store.selectSignal(selectAllCards)().find((c) => c.id === 1);
  }

  it('ignores a duplicate CARD_UPDATED event (same version as the author already applied)', () => {
    handle('CARD_UPDATED', card({ version: 3, name: 'Écho en double' }));
    expect(localCard()?.name).toBe('Local');
  });

  it('ignores a CARD_UPDATED event older than the local version (reordered on the network)', () => {
    store.dispatch(CardActions.updateCardSuccess({ card: card({ version: 5, name: 'Plus récent' }) }));

    handle('CARD_UPDATED', card({ version: 4, name: 'Message en retard' }));

    expect(localCard()?.name).toBe('Plus récent');
    expect(localCard()?.version).toBe(5);
  });

  it('applies a genuinely newer CARD_UPDATED event received from another client', () => {
    handle('CARD_UPDATED', card({ version: 4, name: "Modifié par un autre client" }));
    expect(localCard()?.name).toBe("Modifié par un autre client");
  });

  it('applies CARD_DELETED regardless of version', () => {
    handle('CARD_DELETED', 1);
    expect(localCard()).toBeUndefined();
  });
});
