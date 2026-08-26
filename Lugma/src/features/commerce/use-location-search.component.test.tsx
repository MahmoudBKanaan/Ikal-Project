import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, renderHook, waitFor } from '@testing-library/react-native';
import type { ReactNode } from 'react';
import { searchCities, searchNeighborhoods } from './commerce-api';
import {
  locationCitiesQueryKey,
  locationNeighborhoodsQueryKey,
  useLocationSearch,
} from './use-location-search';

let mockLocale: 'ar' | 'en' = 'en';

jest.mock('./commerce-api', () => ({
  searchCities: jest.fn(),
  searchNeighborhoods: jest.fn(),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));

function wrapper({ children }: { children: ReactNode }) {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false, gcTime: Infinity } },
  });
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

describe('useLocationSearch', () => {
  beforeEach(() => {
    jest.useFakeTimers();
    mockLocale = 'en';
    jest.mocked(searchCities).mockReset();
    jest.mocked(searchNeighborhoods).mockReset();
  });

  it('ignores a stale city response after a newer query', async () => {
    let resolveFirst: (value: { content: { id: string; name: string }[] }) => void =
      () => undefined;
    jest.mocked(searchCities).mockImplementation((query?: string) => {
      if (query === 'Ri') {
        return new Promise((resolve) => {
          resolveFirst = resolve;
        });
      }
      if (query === 'Ab') {
        return Promise.resolve({
          content: [{ id: 'abha-city', name: 'Abha' }],
        });
      }
      return Promise.resolve({ content: [] });
    });

    const hook = renderHook(() => useLocationSearch(), { wrapper });
    act(() => {
      hook.result.current.setCityQuery('Ri');
    });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    act(() => {
      hook.result.current.setCityQuery('Ab');
    });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() =>
      expect(hook.result.current.cities).toEqual([
        { id: 'abha-city', name: 'Abha' },
      ]),
    );
    await act(async () => {
      resolveFirst({ content: [{ id: 'riyadh-city', name: 'Riyadh' }] });
    });
    expect(hook.result.current.cities).toEqual([
      { id: 'abha-city', name: 'Abha' },
    ]);
  });

  it('does not search neighborhoods until a city is selected', async () => {
    jest.mocked(searchCities).mockResolvedValue({ content: [] });
    jest.mocked(searchNeighborhoods).mockResolvedValue({ content: [] });
    renderHook(() => useLocationSearch(), { wrapper });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() => expect(searchCities).toHaveBeenCalled());
    expect(searchNeighborhoods).not.toHaveBeenCalled();

    const selected = renderHook(() => useLocationSearch('abha-city'), {
      wrapper,
    });
    act(() => {
      selected.result.current.setNeighborhoodQuery('وسط');
      jest.advanceTimersByTime(250);
    });
    await waitFor(() => expect(searchNeighborhoods).toHaveBeenCalled());
    expect(jest.mocked(searchNeighborhoods).mock.calls[0]?.[0]).toBe(
      'abha-city',
    );
  });

  it('includes locale and city id in query keys so caches cannot mix', () => {
    expect(locationCitiesQueryKey('ar', 'أبها')).toEqual([
      'mobile',
      'public',
      'locations',
      'cities',
      'ar',
      'أبها',
    ]);
    expect(locationNeighborhoodsQueryKey('en', 'abha-city', 'manhal')).toEqual([
      'mobile',
      'public',
      'locations',
      'neighborhoods',
      'en',
      'abha-city',
      'manhal',
    ]);
  });

  it('surfaces a retryable error instead of an empty success list', async () => {
    jest.mocked(searchCities).mockRejectedValue(new Error('down'));
    const hook = renderHook(() => useLocationSearch(), { wrapper });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() => expect(hook.result.current.cityError).toBe('unavailable'));
    expect(hook.result.current.cities).toEqual([]);
  });

  it('treats an empty catalogue page as empty, not failed', async () => {
    jest.mocked(searchCities).mockResolvedValue({ content: [] });
    const hook = renderHook(() => useLocationSearch(), { wrapper });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() => expect(hook.result.current.cityLoading).toBe(false));
    expect(hook.result.current.cityError).toBeUndefined();
    expect(hook.result.current.cities).toEqual([]);
  });

  it('does not keep previous city neighborhoods after a rapid city change', async () => {
    jest.mocked(searchCities).mockResolvedValue({ content: [] });
    jest
      .mocked(searchNeighborhoods)
      .mockResolvedValueOnce({
        content: [{ id: 'olaya', name: 'Olaya', cityId: 'riyadh' }],
      })
      .mockResolvedValueOnce({
        content: [{ id: 'manhal', name: 'Manhal', cityId: 'abha' }],
      });

    const hook = renderHook(
      ({ cityId }: { cityId?: string }) => useLocationSearch(cityId),
      { wrapper, initialProps: { cityId: 'riyadh' } },
    );
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() =>
      expect(hook.result.current.neighborhoods.map((item) => item.id)).toEqual([
        'olaya',
      ]),
    );

    hook.rerender({ cityId: 'abha' });
    act(() => {
      jest.advanceTimersByTime(250);
    });
    await waitFor(() =>
      expect(hook.result.current.neighborhoods.map((item) => item.id)).toEqual([
        'manhal',
      ]),
    );
  });
});
