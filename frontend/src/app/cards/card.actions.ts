import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { Card, CardCreateRequest, CardUpdateRequest } from './card.models';

export const CardActions = createActionGroup({
  source: 'Card',
  events: {
    'Create Card': props<{ columnId: number; request: CardCreateRequest }>(),
    'Create Card Success': props<{ card: Card }>(),
    'Create Card Failure': props<{ error: string }>(),

    'Update Card': props<{ id: number; request: CardUpdateRequest }>(),
    'Update Card Success': props<{ card: Card }>(),
    'Update Card Failure': props<{ error: string }>(),

    'Load Card': props<{ id: number }>(),
    'Load Card Success': props<{ card: Card }>(),
    'Load Card Failure': props<{ error: string }>(),

    'Delete Card': props<{ id: number }>(),
    'Delete Card Success': props<{ id: number }>(),
    'Delete Card Failure': props<{ error: string }>(),

    'Clear Cards': emptyProps()
  }
});
