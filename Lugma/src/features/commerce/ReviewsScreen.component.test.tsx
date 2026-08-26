import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { loadSession } from '@/shared/auth/session-store';
import { loadRatingEligibility } from './commerce-api';
import {
  ReviewsScreen,
  filterReviews,
  ratingAcceptedAutomatically,
} from './ReviewsScreen';

const mockMutate = jest.fn();
const mockInvalidateQueries = jest.fn();
const mockRouteParams: { id: string; orderId?: string } = { id: 'item' };
let mockQueryResult: Record<string, unknown>;
let mockLocale: 'ar' | 'en' = 'en';
let mockMutationOptions: {
  mutationFn?: (orderId: string) => unknown;
  onSuccess?: (submitted: { status?: string }) => Promise<void> | void;
};

jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn() },
  useLocalSearchParams: () => mockRouteParams,
}));
jest.mock('@/shared/auth/session-store', () => ({
  loadSession: jest.fn(async () => null),
}));
jest.mock('./commerce-api', () => ({
  loadRatings: jest.fn(),
  submitRating: jest.fn(),
  loadRatingEligibility: jest.fn(),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('@tanstack/react-query', () => ({
  useQuery: () => mockQueryResult,
  useQueryClient: () => ({ invalidateQueries: mockInvalidateQueries }),
  useMutation: (options: {
    mutationFn?: (orderId: string) => unknown;
    onSuccess?: (submitted: { status?: string }) => Promise<void> | void;
  }) => {
    mockMutationOptions = options;
    return { mutate: mockMutate, isPending: false };
  },
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({
    data: {
      items: [
        {
          item: {
            id: 'item',
            displayNameEn: 'Server Wrap',
            displayNameAr: 'راب الخادم',
            descriptionEn: 'Fresh chicken wrap',
            descriptionAr: 'راب دجاج طازج',
          },
          detail: {},
        },
      ],
    },
  }),
}));

describe('ReviewsScreen', () => {
  beforeEach(() => {
    mockLocale = 'en';
    delete mockRouteParams.orderId;
    mockMutate.mockReset();
    mockInvalidateQueries.mockReset();
    jest.mocked(loadSession).mockReset();
    jest.mocked(loadSession).mockResolvedValue(null);
    jest.mocked(loadRatingEligibility).mockReset();
    mockQueryResult = {
      data: undefined,
      isLoading: false,
      isError: true,
      refetch: jest.fn(),
    };
  });

  it('renders the backend failure state and asks guests to sign in before rating', async () => {
    const screen = render(<ReviewsScreen />);

    expect(
      screen.getByText('Ratings could not be loaded from the backend.'),
    ).toBeTruthy();
    fireEvent.press(screen.getByTestId('rating-star-4'));
    fireEvent.press(screen.getByTestId('submit-rating'));

    expect(
      await screen.findByText(
        'Sign in to rate this item from a completed order.',
      ),
    ).toBeTruthy();
    expect(mockMutate).not.toHaveBeenCalled();
  });

  it('renders authoritative aggregates and approved verified reviews', () => {
    mockRouteParams.orderId = 'order-1';
    mockQueryResult = {
      data: {
        average: 4,
        total: 2,
        distribution: { 5: 1, 4: 0, 3: 1, 2: 0, 1: 0 },
        ratings: [
          {
            id: 'review-1',
            displayName: 'Mohammed A.',
            rating: 5,
            comment: 'Excellent wrap',
            createdAt: '2026-08-16T12:00:00Z',
            verifiedPurchase: true,
          },
        ],
      },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };

    const screen = render(<ReviewsScreen />);

    expect(screen.getByText('4.0')).toBeTruthy();
    expect(screen.getByText('2 ratings')).toBeTruthy();
    expect(screen.getByText('Mohammed A.')).toBeTruthy();
    expect(screen.getByText('Excellent wrap')).toBeTruthy();
    expect(screen.getAllByText('Verified purchase')).toHaveLength(2);
    expect(screen.getByTestId('rating-distribution')).toBeTruthy();
    expect(screen.getByTestId('rating-item-name')).toHaveStyle({
      fontSize: 24.576,
    });
    expect(screen.getByTestId('rating-item-description')).toHaveStyle({
      fontSize: 13.824,
      lineHeight: 22.272,
    });
    expect(screen.getByTestId('rating-item-card')).toHaveStyle({
      minHeight: 0,
      padding: 14,
      alignItems: 'flex-start',
    });
    expect(screen.getByTestId('rating-item-copy')).toHaveStyle({
      alignSelf: 'stretch',
      justifyContent: 'flex-start',
    });
    expect(screen.getByTestId('ratings-back-icon')).toHaveStyle({
      width: 54,
      height: 54,
      transform: [{ scaleX: -1 }],
    });
    expect(screen.getByTestId('rating-item-verified-text')).toHaveStyle({
      fontSize: 11.52,
    });
    expect(screen.getByTestId('rating-item-verified-icon')).toHaveStyle({
      fontSize: 14.4,
      lineHeight: 21.6,
    });
    expect(screen.getByTestId('rating-item-image')).toHaveStyle({
      width: '43%',
      aspectRatio: 1,
      alignSelf: 'flex-start',
    });
    expect(screen.getByText('Ratings & reviews')).toHaveStyle({
      fontSize: 25.2,
    });
    expect(screen.getByText('4.0')).toHaveStyle({
      fontSize: 59.4,
      lineHeight: 67.5,
    });
    expect(screen.getByText('2 ratings')).toHaveStyle({ fontSize: 16.2 });
    expect(screen.getByText('Mohammed A.')).toHaveStyle({ fontSize: 20.7 });
    expect(screen.getByText('Excellent wrap')).toHaveStyle({
      fontSize: 16.2,
      lineHeight: 25.2,
    });
    expect(screen.getAllByText('Verified purchase')[1]).toHaveStyle({
      fontSize: 12.6,
    });
    expect(screen.getByText('All')).toHaveStyle({ fontSize: 16.2 });
    expect(screen.getByTestId('rating-form-title')).toHaveStyle({
      fontSize: 27,
    });
    expect(screen.getByTestId('rating-form-label')).toHaveStyle({
      fontSize: 18.9,
    });
    expect(screen.getByTestId('review-comment')).toHaveStyle({
      fontSize: 16.2,
    });
    expect(screen.getByText('Submit your rating')).toHaveStyle({
      fontSize: 23.4,
    });
  });

  it('selects an explicit star value and submits only with an eligible order', async () => {
    mockRouteParams.orderId = 'completed-order';
    jest.mocked(loadSession).mockResolvedValue({
      userId: 'customer',
      expiresAt: Date.now() + 60_000,
    });
    mockQueryResult = {
      data: { average: 0, total: 0, distribution: {}, ratings: [] },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };
    const screen = render(<ReviewsScreen />);

    fireEvent.press(screen.getByTestId('rating-star-5'));
    expect(
      screen.getByTestId('rating-star-5').props.accessibilityState,
    ).toEqual({
      selected: true,
    });
    fireEvent.press(screen.getByTestId('submit-rating'));

    await waitFor(() => {
      expect(mockMutate).toHaveBeenCalledWith('completed-order');
    });
  });

  it('tells the customer a star-only rating was accepted immediately', async () => {
    mockRouteParams.orderId = 'completed-order';
    jest.mocked(loadSession).mockResolvedValue({
      userId: 'customer',
      expiresAt: Date.now() + 60_000,
    });
    mockQueryResult = {
      data: { average: 0, total: 0, distribution: {}, ratings: [] },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };
    const screen = render(<ReviewsScreen />);

    fireEvent.press(screen.getByTestId('rating-star-5'));
    fireEvent.press(screen.getByTestId('submit-rating'));
    await act(async () => {
      await mockMutationOptions.onSuccess?.({ status: 'APPROVED' });
    });

    expect(
      await screen.findByText('Your rating was accepted and published.'),
    ).toBeTruthy();
    expect(screen.getByText('Comment (optional):')).toBeTruthy();
  });

  it('keeps commented ratings in the moderation queue', async () => {
    mockRouteParams.orderId = 'completed-order';
    jest.mocked(loadSession).mockResolvedValue({
      userId: 'customer',
      expiresAt: Date.now() + 60_000,
    });
    mockQueryResult = {
      data: { average: 0, total: 0, distribution: {}, ratings: [] },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };
    const screen = render(<ReviewsScreen />);

    fireEvent.press(screen.getByTestId('rating-star-4'));
    fireEvent.changeText(screen.getByTestId('review-comment'), 'Great wrap');
    fireEvent.press(screen.getByTestId('submit-rating'));
    await act(async () => {
      await mockMutationOptions.onSuccess?.({ status: 'PENDING_MODERATION' });
    });

    expect(
      await screen.findByText(
        'Your rating was submitted and will appear after moderation.',
      ),
    ).toBeTruthy();
  });

  it('resolves a completed owned order from rating eligibility when none is in the route', async () => {
    jest.mocked(loadSession).mockResolvedValue({
      userId: 'customer',
      expiresAt: Date.now() + 60_000,
    });
    jest.mocked(loadRatingEligibility).mockResolvedValue({
      eligible: true,
      orderId: 'eligible-order',
      menuItemId: 'item',
      alreadyRated: false,
    });
    mockQueryResult = {
      data: { average: 0, total: 0, distribution: {}, ratings: [] },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };
    const screen = render(<ReviewsScreen />);

    fireEvent.press(screen.getByTestId('rating-star-5'));
    fireEvent.press(screen.getByTestId('submit-rating'));

    await waitFor(() => {
      expect(loadRatingEligibility).toHaveBeenCalledWith('item');
      expect(mockMutate).toHaveBeenCalledWith('eligible-order');
    });
  });

  it('uses the requested Arabic header order and RTL item-information layout', () => {
    mockLocale = 'ar';
    mockQueryResult = {
      data: {
        average: 5,
        total: 1,
        distribution: { 5: 1 },
        ratings: [
          {
            id: 'arabic-review',
            displayName: 'أحمد',
            rating: 5,
            comment: 'تجربة ممتازة',
            createdAt: '2026-08-16T12:00:00Z',
            verifiedPurchase: true,
          },
        ],
      },
      isLoading: false,
      isError: false,
      refetch: jest.fn(),
    };

    const screen = render(<ReviewsScreen />);
    const header = screen.getByTestId('ratings-header');
    const headerOrder = header.children.map((child) =>
      typeof child === 'string'
        ? child
        : (child as { props: { testID?: string } }).props.testID,
    );

    expect(headerOrder).toEqual([
      'ratings-cart-button',
      'ratings-heading',
      'ratings-back-button',
    ]);
    expect(screen.getByTestId('ratings-page')).toHaveStyle({
      direction: 'rtl',
    });
    expect(screen.getByTestId('ratings-heading').children).toHaveLength(1);
    expect(screen.getByTestId('rating-item-card')).toHaveStyle({
      direction: 'rtl',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('rating-item-copy')).toHaveStyle({
      alignItems: 'flex-start',
      direction: 'rtl',
    });
    expect(screen.getByTestId('rating-item-name')).toHaveStyle({
      maxWidth: '100%',
      fontSize: 38.4,
      alignSelf: 'flex-start',
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(screen.getByTestId('rating-item-description')).toHaveStyle({
      maxWidth: '100%',
      fontSize: 21.6,
      lineHeight: 34.8,
      alignSelf: 'flex-start',
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(screen.getByTestId('rating-item-image')).toHaveStyle({
      width: '43%',
      minHeight: 190,
    });
    expect(screen.getByTestId('ratings-back-icon')).toHaveStyle({
      width: 54,
      height: 54,
    });
    expect(screen.getByTestId('ratings-back-icon')).not.toHaveStyle({
      transform: [{ scaleX: -1 }],
    });
    expect(screen.getByTestId('rating-form')).toHaveStyle({
      direction: 'rtl',
    });
    expect(screen.getByTestId('rating-summary-card')).toHaveStyle({
      direction: 'rtl',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByTestId('rating-filters')).toHaveStyle({
      direction: 'rtl',
      flexDirection: 'row',
    });
    expect(screen.getByTestId('review-comment')).toHaveStyle({
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(screen.getByText('أحمد')).toHaveStyle({
      maxWidth: '100%',
      alignSelf: 'flex-start',
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(screen.getByTestId('rating-review-copy-arabic-review')).toHaveStyle({
      alignItems: 'flex-start',
      direction: 'rtl',
    });
    for (const testId of [
      'rating-review-comment-arabic-review',
      'rating-form-title',
      'rating-form-label',
    ]) {
      expect(screen.getByTestId(testId)).toHaveStyle({
        maxWidth: '100%',
        alignSelf: 'flex-start',
        textAlign: 'right',
        writingDirection: 'rtl',
      });
    }
  });
});

describe('ratingAcceptedAutomatically', () => {
  it('accepts star-only ratings and leaves commented ratings for moderation', () => {
    expect(ratingAcceptedAutomatically('APPROVED', '')).toBe(true);
    expect(ratingAcceptedAutomatically(undefined, '   ')).toBe(true);
    expect(ratingAcceptedAutomatically('PENDING_MODERATION', '')).toBe(false);
    expect(ratingAcceptedAutomatically('PENDING_MODERATION', 'Nice')).toBe(
      false,
    );
    expect(ratingAcceptedAutomatically(undefined, 'Nice')).toBe(false);
  });
});

describe('filterReviews', () => {
  const reviews = [
    { id: 'older-five', rating: 5, createdAt: '2026-08-14T00:00:00Z' },
    { id: 'newer-three', rating: 3, createdAt: '2026-08-16T00:00:00Z' },
  ];

  it('supports all, latest, and highest-rated views without changing backend data', () => {
    expect(filterReviews(reviews, 'all').map((review) => review.id)).toEqual([
      'older-five',
      'newer-three',
    ]);
    expect(filterReviews(reviews, 'latest').map((review) => review.id)).toEqual(
      ['newer-three', 'older-five'],
    );
    expect(
      filterReviews(reviews, 'highest').map((review) => review.id),
    ).toEqual(['older-five', 'newer-three']);
    expect(reviews.map((review) => review.id)).toEqual([
      'older-five',
      'newer-three',
    ]);
  });
});
