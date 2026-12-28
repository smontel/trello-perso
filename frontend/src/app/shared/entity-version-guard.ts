import { EntityAdapter, EntityState } from '@ngrx/entity';

interface Versioned {
  id: number;
  version: number;
}

/**
 * Applique une entité versionnée seulement si elle est plus récente que celle déjà en state.
 * Protège contre un événement STOMP en double (même version) ou arrivé en retard (version plus
 * ancienne, réordonnancement réseau) : dans ces deux cas, le state ne doit pas régresser.
 */
export function upsertIfNewer<T extends Versioned, S extends EntityState<T>>(
  adapter: EntityAdapter<T>,
  entity: T,
  state: S
): S {
  const existing = state.entities[entity.id];
  if (existing && entity.version <= existing.version) {
    return state;
  }
  return adapter.upsertOne(entity, state);
}

export function upsertManyIfNewer<T extends Versioned, S extends EntityState<T>>(
  adapter: EntityAdapter<T>,
  entities: T[],
  state: S
): S {
  const toApply = entities.filter((entity) => {
    const existing = state.entities[entity.id];
    return !existing || entity.version > existing.version;
  });
  return adapter.upsertMany(toApply, state);
}
