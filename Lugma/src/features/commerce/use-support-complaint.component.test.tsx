import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render } from '@testing-library/react-native';
import { Pressable, StyleSheet, Text } from 'react-native';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useSupportComplaint } from './use-support-complaint';
import { resetSupportDraft } from './support-draft-store';

jest.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({ data: { items: [{ item: { brandId: 'brand' } }] } }),
}));
jest.mock('./commerce-api', () => ({
  sendComplaint: jest.fn(),
}));

function Host() {
  const { openSupport, supportHost } = useSupportComplaint();
  return (
    <>
      <Pressable
        testID="open-local-support"
        onPress={() => openSupport({ orderId: 'order-1' })}
      >
        <Text>Support</Text>
      </Pressable>
      {supportHost}
    </>
  );
}

describe('useSupportComplaint', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    act(() => resetSupportDraft());
  });

  it('opens the complaint form on the current screen without routing', () => {
    const client = new QueryClient({
      defaultOptions: {
        mutations: { retry: false },
        queries: { retry: false },
      },
    });
    const screen = render(
      <QueryClientProvider client={client}>
        <Host />
      </QueryClientProvider>,
    );

    expect(screen.queryByTestId('support-modal-card')).toBeNull();
    fireEvent.press(screen.getByTestId('open-local-support'));
    expect(screen.getByTestId('support-modal-card')).toBeTruthy();
    expect(screen.getByText('Send a message')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('support-modal-close').props.style),
    ).toMatchObject({ alignSelf: 'flex-end' });
  });

  it('closes from the backdrop and restores the in-memory draft when reopened', () => {
    const client = new QueryClient({
      defaultOptions: {
        mutations: { retry: false },
        queries: { retry: false },
      },
    });
    const screen = render(
      <QueryClientProvider client={client}>
        <Host />
      </QueryClientProvider>,
    );

    fireEvent.press(screen.getByTestId('open-local-support'));
    fireEvent.changeText(
      screen.getByTestId('complaint-subject'),
      'Draft subject',
    );
    fireEvent.changeText(
      screen.getByTestId('complaint-description'),
      'Draft description',
    );
    fireEvent.press(screen.getByTestId('support-modal-backdrop'));
    expect(screen.queryByTestId('support-modal-card')).toBeNull();

    fireEvent.press(screen.getByTestId('open-local-support'));
    expect(screen.getByTestId('complaint-subject').props.value).toBe(
      'Draft subject',
    );
    expect(screen.getByTestId('complaint-description').props.value).toBe(
      'Draft description',
    );
  });
});
