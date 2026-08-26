import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import {
  BranchSelectorCard,
  CommerceBottomNav,
  CommerceHeader,
} from './CommerceChrome';
import { useCatalogContext } from './store';
import { catalogAssets } from './assets';

jest.mock('expo-router', () => ({
  router: { push: jest.fn(), replace: jest.fn() },
}));
let mockLocale: 'ar' | 'en' = 'ar';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));

describe('BranchSelectorCard', () => {
  it('draws a stable chevron and positions it on the Arabic trailing side', () => {
    const screen = render(
      <BranchSelectorCard
        expanded={false}
        label="فرع: الرياض"
        locale="ar"
        onPress={jest.fn()}
      />,
    );

    expect(screen.queryByText('⌄')).toBeNull();
    expect(
      StyleSheet.flatten(screen.getByTestId('outlet-toggle').props.style),
    ).toMatchObject({
      height: 48,
      alignItems: 'center',
      justifyContent: 'center',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-label').props.style,
      ),
    ).toMatchObject({
      alignSelf: 'stretch',
      includeFontPadding: false,
      lineHeight: 24,
      textAlign: 'center',
      textAlignVertical: 'center',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon-slot').props.style,
      ),
    ).toMatchObject({
      left: 18,
      top: '50%',
      marginTop: -7,
      alignItems: 'center',
      justifyContent: 'center',
    });
  });

  it('mirrors the icon for English and rotates it when expanded', () => {
    mockLocale = 'en';
    const screen = render(
      <BranchSelectorCard
        expanded
        label="Riyadh"
        locale="en"
        onPress={jest.fn()}
      />,
    );

    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon-slot').props.style,
      ),
    ).toMatchObject({ right: 18 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-label').props.style,
      ),
    ).toMatchObject({ textAlign: 'left', writingDirection: 'ltr' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('branch-selector-icon').props.style,
      ),
    ).toMatchObject({ transform: [{ rotate: '180deg' }] });
  });

  it('shows the Arabic outlet name instead of a city or identifier fragment', () => {
    mockLocale = 'ar';
    useCatalogContext.setState({ outletId: 'outlet-1', favorites: [] });
    const screen = render(
      <CommerceHeader
        expanded={false}
        outlets={[
          {
            id: 'outlet-1',
            nameEn: 'Luqma Abha',
            nameAr: 'لقمة أبها',
            displayName: 'لقمة أبها',
            outletType: 'PHYSICAL_BRANCH',
            city: 'Riyadh',
            isDefault: true,
          },
        ]}
        onToggleOutlet={jest.fn()}
      />,
    );
    expect(screen.getByTestId('branch-selector-label').props.children).toBe(
      'فرع: لقمة أبها',
    );
    expect(screen.queryByText(/Riyadh/)).toBeNull();
    expect(screen.queryByText(/outlet-1/)).toBeNull();
  });

  it('shows only the English branch name without an Outlet prefix', () => {
    mockLocale = 'en';
    useCatalogContext.setState({ outletId: 'outlet-1', favorites: [] });

    const screen = render(
      <CommerceHeader
        expanded={false}
        outlets={[
          {
            id: 'outlet-1',
            nameEn: 'Luqma Abha',
            nameAr: 'لقمة أبها',
            displayName: 'Luqma Abha',
            outletType: 'PHYSICAL_BRANCH',
            city: 'Riyadh',
            isDefault: true,
          },
        ]}
        onToggleOutlet={jest.fn()}
      />,
    );

    expect(screen.getByTestId('branch-selector-label').props.children).toBe(
      'Luqma Abha',
    );
    expect(screen.queryByText('Outlet: Luqma Abha')).toBeNull();
    expect(
      StyleSheet.flatten(screen.getByTestId('commerce-header').props.style),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row-reverse' });
    expect(screen.getByTestId('commerce-logo').props.source).toBe(
      catalogAssets.logoEnglish,
    );
    expect(
      screen.getByTestId('commerce-header').props.children[0].props.testID,
    ).toBe('commerce-cart-button');
    expect(
      screen.getByTestId('commerce-header').props.children[2].props.testID,
    ).toBe('commerce-logo');
  });
});

describe('CommerceBottomNav', () => {
  const renderedOrder = (locale: 'ar' | 'en') => {
    mockLocale = locale;
    const screen = render(<CommerceBottomNav active="home" />);
    return {
      screen,
      order: screen
        .getByTestId('commerce-bottom-nav')
        .props.children.map(
          (child: { props: { testID: string } }) => child.props.testID,
        ),
    };
  };

  it('reverses the five destinations only for English', () => {
    const english = renderedOrder('en');
    expect(english.order).toEqual([
      'bottom-nav-home',
      'bottom-nav-menu',
      'bottom-nav-orders',
      'bottom-nav-offers',
      'bottom-nav-profile',
    ]);
    english.screen.unmount();

    expect(renderedOrder('ar').order).toEqual([
      'bottom-nav-profile',
      'bottom-nav-offers',
      'bottom-nav-orders',
      'bottom-nav-menu',
      'bottom-nav-home',
    ]);
  });

  it('keeps each reordered English icon connected to its destination', () => {
    const { screen } = renderedOrder('en');
    fireEvent.press(screen.getByTestId('bottom-nav-offers'));
    expect(router.replace).toHaveBeenCalledWith('/rewards');
  });
});
