export interface NetworkReachability {
  readonly isConnected: boolean | null;
  readonly isInternetReachable: boolean | null;
}

export function resolveNetworkState(
  state: NetworkReachability,
): boolean | null {
  if (state.isConnected === false || state.isInternetReachable === false) {
    return false;
  }
  if (state.isConnected === true || state.isInternetReachable === true) {
    return true;
  }
  return null;
}
