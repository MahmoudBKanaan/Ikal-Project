import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { Linking, StyleSheet } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { LegalScreen } from './LegalScreen';

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn() },
  useLocalSearchParams: () => ({ type: 'PRIVACY_POLICY' }),
}));
jest.mock('./use-support-complaint', () => {
  const openSupport = jest.fn();
  return {
    useSupportComplaint: () => ({ openSupport, supportHost: null }),
    __openSupport: openSupport,
  };
});
let mockLocale: 'ar' | 'en' = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
const contactFixture = {
  brandCode: 'LUQMA',
  phone: '+966172268400',
  email: 'hello.luqma@ikal.sa',
  googleMapsUrl: 'https://www.google.com/maps/search/?api=1&query=Luqma+Abha',
  instagramUrl: 'https://www.instagram.com/luqma.ikal',
  tiktokUrl: 'https://www.tiktok.com/@luqma.ikal',
  snapchatUrl: 'https://www.snapchat.com/add/luqma.ikal',
};

jest.mock('@tanstack/react-query', () => ({
  useQuery: ({ queryKey }: { queryKey: readonly unknown[] }) => {
    if (queryKey.includes('catalog')) {
      return {
        data: [
          {
            type: 'PRIVACY_POLICY',
            version: '2.0',
            title: 'Published privacy policy',
            body: '<h2>Scope</h2><p>Backend-owned legal text.</p>',
            publishedAt: '2026-08-01T00:00:00Z',
          },
        ],
        isLoading: false,
        isError: false,
      };
    }
    if (queryKey.includes('brand-contact')) {
      return { data: contactFixture, isLoading: false, isError: false };
    }
    if (queryKey.includes('LOYALTY_PROGRAM')) {
      return {
        data: {
          type: 'LOYALTY_PROGRAM',
          version: '3.1',
          title:
            mockLocale === 'ar'
              ? 'دليل برنامج الولاء'
              : 'Loyalty program guide',
          body:
            mockLocale === 'ar'
              ? '<h2>استخدام النقاط</h2><p>يعرض الخادم الرصيد المتاح وشروط الاستبدال والانتهاء.</p>'
              : '<h2>Using points</h2><p>The backend publishes balances, redemption eligibility and expiry.</p>',
          publishedAt: '2026-08-01T00:00:00Z',
        },
        isLoading: false,
        isError: false,
      };
    }
    return {
      data: {
        type: 'PRIVACY_POLICY',
        version: '2.0',
        title: 'Published privacy policy',
        body: '<h2>Scope</h2><p>Backend-owned legal text.</p>',
        publishedAt: '2026-08-01T00:00:00Z',
      },
      isLoading: false,
      isError: false,
    };
  },
}));

describe('LegalScreen', () => {
  beforeEach(() => {
    mockLocale = 'en';
    jest.mocked(router.push).mockClear();
  });

  it('pins the Arabic cart left and return right', () => {
    mockLocale = 'ar';
    const screen = render(<LegalScreen />);
    const header = screen.getByTestId('information-header');
    expect(StyleSheet.flatten(header.props.style)).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
    });
    expect(header.props.children[0].props.testID).toBe('information-cart');
    expect(header.props.children[2].props.testID).toBe('information-return');
    expect(screen.getByTestId('information-return-icon')).not.toHaveStyle({
      transform: [{ scaleX: -1 }],
    });
    mockLocale = 'en';
  });

  it('swaps the English cart and return positions and mirrors the return icon', () => {
    const screen = render(<LegalScreen />);

    expect(screen.getByTestId('information-header')).toHaveStyle({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('information-return-icon')).toHaveStyle({
      width: 54,
      height: 54,
      transform: [{ scaleX: -1 }],
    });
  });

  it('opens the cart from the information header', () => {
    const screen = render(<LegalScreen />);

    fireEvent.press(screen.getByTestId('information-cart'));

    expect(router.push).toHaveBeenCalledWith('/cart');
  });

  it('renders exactly four information categories in each of two rows', () => {
    const screen = render(<LegalScreen />);
    expect(screen.getByTestId('information-row-1').props.children).toHaveLength(
      4,
    );
    expect(screen.getByTestId('information-row-2').props.children).toHaveLength(
      4,
    );
    expect(screen.getAllByTestId(/^legal-/)).toHaveLength(8);
  });

  it('pairs the contact and construction artwork with the correct cards', () => {
    const screen = render(<LegalScreen />);

    expect(screen.getByTestId('information-contact-icon').props.source).toBe(
      catalogAssets.information[7],
    );
    expect(
      screen.getByTestId('information-maintenance-icon').props.source,
    ).toBe(catalogAssets.information[3]);
  });

  it('renders the currently published backend legal version', () => {
    const screen = render(<LegalScreen />);
    expect(screen.getByText('Published privacy policy')).toBeTruthy();
    expect(screen.getByText(/Backend-owned legal text/)).toBeTruthy();
    expect(screen.getByText(/Version 2.0/)).toBeTruthy();
  });

  it('shows the published loyalty guide inside the information page', () => {
    mockLocale = 'ar';
    const screen = render(<LegalScreen />);
    fireEvent.press(screen.getByTestId('legal-loyalty_program'));

    expect(router.push).not.toHaveBeenCalledWith('/rewards');
    expect(screen.getByText('دليل برنامج الولاء')).toBeTruthy();
    expect(
      screen.getByText(/الرصيد المتاح وشروط الاستبدال والانتهاء/),
    ).toBeTruthy();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('information-document-card').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', alignItems: 'stretch' });
    [
      'information-document-title',
      'information-document-version',
      'information-document-body',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        width: '100%',
        alignSelf: 'stretch',
        textAlign: 'right',
        writingDirection: 'rtl',
      });
    });
    expect(screen.getByTestId('legal-loyalty_program').props.style).toEqual(
      expect.arrayContaining([
        expect.objectContaining({ backgroundColor: '#FFD45B' }),
      ]),
    );
  });

  it('shows backend brand contact instead of opening the form immediately', async () => {
    const openURL = jest
      .spyOn(Linking, 'openURL')
      .mockResolvedValue(undefined as never);
    const screen = render(<LegalScreen />);
    fireEvent.press(screen.getByTestId('legal-contact'));

    expect(router.push).not.toHaveBeenCalled();
    expect(screen.getByTestId('information-contact-phone')).toBeTruthy();
    expect(screen.getByText(/\+966172268400/)).toBeTruthy();
    expect(screen.getByText(/hello\.luqma@ikal\.sa/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('information-contact-maps'));
    fireEvent.press(screen.getByTestId('information-contact-instagram'));
    fireEvent.press(screen.getByTestId('information-contact-tiktok'));
    fireEvent.press(screen.getByTestId('information-contact-snapchat'));
    fireEvent.press(screen.getByTestId('information-contact-form'));

    expect(openURL).toHaveBeenCalledWith(contactFixture.googleMapsUrl);
    expect(openURL).toHaveBeenCalledWith(contactFixture.instagramUrl);
    expect(openURL).toHaveBeenCalledWith(contactFixture.tiktokUrl);
    expect(openURL).toHaveBeenCalledWith(contactFixture.snapchatUrl);
    expect(router.push).not.toHaveBeenCalledWith('/support');
    expect(
      jest.requireMock<{ __openSupport: { mock: { calls: unknown[] } } }>(
        './use-support-complaint',
      ).__openSupport,
    ).toHaveBeenCalledTimes(1);
    openURL.mockRestore();
  });
});
