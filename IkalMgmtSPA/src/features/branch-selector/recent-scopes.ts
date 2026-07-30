const RECENT_BRANCH_SCOPES_KEY = "ikal-ifm.preference.recent-branch-scopes";
const MAX_RECENT_SCOPES = 5;
const OPAQUE_ID_PATTERN =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

export interface RecentBranchScope {
  readonly outletId: string;
  readonly kitchenId: string | null;
}

export function writeRecentBranchScope(
  next: RecentBranchScope,
  previous: readonly RecentBranchScope[],
  storage: Pick<Storage, "setItem"> = localStorage,
): readonly RecentBranchScope[] {
  if (
    !OPAQUE_ID_PATTERN.test(next.outletId) ||
    (next.kitchenId !== null && !OPAQUE_ID_PATTERN.test(next.kitchenId))
  ) {
    throw new TypeError("Recent scope choices require opaque UUID identifiers");
  }
  const unique = [
    next,
    ...previous.filter(
      (item) =>
        item.outletId !== next.outletId || item.kitchenId !== next.kitchenId,
    ),
  ].slice(0, MAX_RECENT_SCOPES);
  storage.setItem(RECENT_BRANCH_SCOPES_KEY, JSON.stringify(unique));
  return Object.freeze(unique.map((item) => Object.freeze({ ...item })));
}
