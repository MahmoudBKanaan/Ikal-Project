import {
  afterEach,
  beforeEach,
  describe,
  expect,
  it,
  jest,
} from '@jest/globals';
import NetInfo, { type NetInfoState } from '@react-native-community/netinfo';
import { onlineManager, useQueryClient } from '@tanstack/react-query';
import { act, render, screen } from '@testing-library/react-native';
import type { PropsWithChildren } from 'react';
import { Text } from 'react-native';
import { ConnectivityProvider } from './ConnectivityProvider';

jest.mock('@react-native-community/netinfo', () => ({
  __esModule: true,
  default: { addEventListener: jest.fn() },
}));
jest.mock('@tanstack/react-query', () => ({
  onlineManager: { setOnline: jest.fn() },
  useQueryClient: jest.fn(),
}));
jest.mock('expo-router', () => ({ usePathname: () => '/menu' }));
jest.mock('react-native-safe-area-context', () => ({
  useSafeAreaInsets: () => ({ top: 0, right: 0, bottom: 0, left: 0 }),
}));

describe('ConnectivityProvider', () => {
  let emit: (state: NetInfoState) => void;
  const invalidateQueries = jest.fn(async () => undefined);

  beforeEach(() => {
    jest.useFakeTimers();
    jest.mocked(useQueryClient).mockReturnValue({
      invalidateQueries,
    } as unknown as ReturnType<typeof useQueryClient>);
    jest.mocked(NetInfo.addEventListener).mockImplementation((listener) => {
      emit = listener;
      return jest.fn();
    });
  });

  afterEach(() => {
    jest.useRealTimers();
    jest.clearAllMocks();
  });

  function Wrapper({ children }: PropsWithChildren) {
    return <ConnectivityProvider>{children}</ConnectivityProvider>;
  }

  it('debounces the offline banner and refreshes active data after recovery', () => {
    render(<Text>Menu</Text>, { wrapper: Wrapper });

    act(() => {
      emit({ isConnected: false, isInternetReachable: false } as NetInfoState);
      jest.advanceTimersByTime(4_999);
    });
    expect(screen.queryByTestId('connectivity-offline')).toBeNull();
    expect(onlineManager.setOnline).toHaveBeenCalledWith(false);

    act(() => jest.advanceTimersByTime(1));
    expect(screen.getByTestId('connectivity-offline')).toBeTruthy();

    act(() => {
      emit({ isConnected: true, isInternetReachable: true } as NetInfoState);
    });
    expect(screen.getByTestId('connectivity-back-online')).toBeTruthy();
    expect(onlineManager.setOnline).toHaveBeenLastCalledWith(true);
    expect(invalidateQueries).toHaveBeenCalledWith({ refetchType: 'active' });

    act(() => jest.advanceTimersByTime(2_500));
    expect(screen.queryByTestId('connectivity-back-online')).toBeNull();
  });

  it('does not show a banner for a brief interruption', () => {
    render(<Text>Menu</Text>, { wrapper: Wrapper });

    act(() => {
      emit({ isConnected: false, isInternetReachable: false } as NetInfoState);
      jest.advanceTimersByTime(2_000);
      emit({ isConnected: true, isInternetReachable: true } as NetInfoState);
      jest.advanceTimersByTime(5_000);
    });

    expect(screen.queryByTestId('connectivity-offline')).toBeNull();
    expect(screen.queryByTestId('connectivity-back-online')).toBeNull();
    expect(invalidateQueries).not.toHaveBeenCalled();
  });
});
