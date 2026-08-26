export function parseServerAllowedActions<TAction extends string>(
  value: unknown,
  catalogue: readonly TAction[],
  label = "allowedActions",
): readonly TAction[] {
  if (value === undefined) return Object.freeze([]);
  if (!Array.isArray(value)) throw new TypeError(`${label} must be an array`);
  const allowed = new Set(catalogue);
  const result: TAction[] = [];
  for (const action of value) {
    if (typeof action !== "string" || !allowed.has(action as TAction)) {
      throw new TypeError(`${label} contains an unknown action`);
    }
    if (!result.includes(action as TAction)) result.push(action as TAction);
  }
  return Object.freeze(result);
}

export function permittedServerActions<TAction extends string>(
  serverAllowedActions: readonly TAction[],
  isAuthorized: (action: TAction) => boolean,
): readonly TAction[] {
  return Object.freeze(serverAllowedActions.filter(isAuthorized));
}

export function assertServerAllowsAction<TAction extends string>(
  serverAllowedActions: readonly TAction[],
  action: TAction,
): void {
  if (!serverAllowedActions.includes(action)) {
    throw new Error("The server did not allow this lifecycle action");
  }
}
