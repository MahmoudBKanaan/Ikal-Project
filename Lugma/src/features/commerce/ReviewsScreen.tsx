import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useMemo, useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import { catalogAssets } from '@/features/catalog/assets';
import { localizedItemName } from '@/features/catalog/catalog-api';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';
import {
  loadRatingEligibility,
  loadRatings,
  submitRating,
  type PublicRating,
} from './commerce-api';
import { itemRatingQueryKey } from './item-rating';
import { GuestSignInCard } from './GuestSignInCard';

type ReviewFilter = 'all' | 'latest' | 'highest';

const GREEN = '#08764F';
const CORAL = '#FF6554';
const PALE = '#E5EFE8';
const PALE_LIGHT = '#EEF5F1';
const YELLOW = '#FFD34D';

export function ReviewsScreen() {
  const { isOnline } = useConnectivity();
  const params = useLocalSearchParams<{
    id: string;
    orderId?: string | string[];
  }>();
  const id = firstParam(params.id);
  const routeOrderId = firstParam(params.orderId);
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const queryClient = useQueryClient();
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const [filter, setFilter] = useState<ReviewFilter>('all');
  const [notice, setNotice] = useState<string>();

  const entry = useMemo(
    () => catalog.data?.items.find((value) => value.item.id === id),
    [catalog.data?.items, id],
  );
  const index = Math.max(
    0,
    catalog.data?.items.findIndex((value) => value.item.id === id) ?? 0,
  );
  const feed = useQuery({
    queryKey: itemRatingQueryKey(id, locale),
    queryFn: () => loadRatings(id ?? ''),
    enabled: Boolean(id),
    retry: false,
  });
  const submit = useMutation({
    mutationFn: (eligibleOrderId: string) =>
      submitRating(eligibleOrderId, id ?? '', rating, comment),
    onSuccess: async (submitted) => {
      setNotice(ratingSubmitNotice(rtl, submitted?.status, comment));
      setComment('');
      setRating(0);
      await queryClient.invalidateQueries({
        queryKey: itemRatingQueryKey(id),
      });
    },
    onError: () =>
      setNotice(
        rtl
          ? 'تعذر إرسال التقييم. قد يكون هذا الطلب قد قُيّم مسبقاً.'
          : 'The rating could not be submitted. This order may already be rated.',
      ),
  });

  const reviews = useMemo(
    () => filterReviews(feed.data?.ratings ?? [], filter),
    [feed.data?.ratings, filter],
  );
  const send = () => {
    setNotice(undefined);
    if (rating < 1 || rating > 5) {
      setNotice(
        rtl
          ? 'اختر تقييماً من نجمة إلى خمس نجوم.'
          : 'Choose a rating from one to five stars.',
      );
      return;
    }
    if (!id) {
      setNotice(
        rtl
          ? 'تعذر تحديد الصنف المطلوب تقييمه.'
          : 'The item to rate could not be identified.',
      );
      return;
    }
    void resolveEligibleOrder(id, routeOrderId, rtl).then((result) => {
      if (result.kind === 'order') {
        submit.mutate(result.orderId);
        return;
      }
      setNotice(result.message);
    });
  };

  const item = entry?.item;
  const average = Number(feed.data?.average ?? 0);
  const total = feed.data?.total ?? 0;

  return (
    <ScreenBackground source={catalogAssets.homeBackground}>
      <ScrollView
        bounces={false}
        contentContainerStyle={[styles.page, rtl && styles.pageRtl]}
        showsVerticalScrollIndicator={false}
        style={rtl ? styles.pageRtl : undefined}
        testID="ratings-page"
      >
        <View
          style={[styles.header, !rtl && styles.rowReverse]}
          testID="ratings-header"
        >
          <Pressable
            accessibilityLabel={rtl ? 'السلة' : 'Cart'}
            accessibilityRole="button"
            onPress={() => router.push('/cart')}
            style={styles.headerButton}
            testID="ratings-cart-button"
          >
            <Image
              source={catalogAssets.cart}
              style={styles.cart}
              resizeMode="contain"
            />
          </Pressable>
          <View style={styles.headingGroup} testID="ratings-heading">
            <Text style={[styles.title, !rtl && styles.titleEnglish]}>
              {rtl ? 'التقييم والتعليقات' : 'Ratings & reviews'}
            </Text>
          </View>
          <Pressable
            accessibilityLabel={rtl ? 'رجوع' : 'Back'}
            accessibilityRole="button"
            onPress={() => router.back()}
            style={styles.headerButton}
            testID="ratings-back-button"
          >
            <Image
              source={catalogAssets.back}
              style={[styles.back, !rtl && styles.backEnglish]}
              resizeMode="contain"
              testID="ratings-back-icon"
            />
          </Pressable>
        </View>

        {entry ? (
          <View
            style={[
              styles.item,
              styles.rowReverse,
              !rtl && styles.itemEnglish,
              rtl && styles.itemRtl,
            ]}
            testID="rating-item-card"
          >
            <View
              style={[
                styles.itemCopy,
                !rtl && styles.itemCopyEnglish,
                rtl && styles.itemCopyRtl,
              ]}
              testID="rating-item-copy"
            >
              <Text
                style={[
                  styles.itemName,
                  !rtl && styles.itemNameEnglish,
                  rtl ? styles.rtlEdgeText : styles.leftText,
                ]}
                testID="rating-item-name"
              >
                {localizedItemName(entry.item, locale)}
              </Text>
              <Text
                style={[
                  styles.description,
                  !rtl && styles.descriptionEnglish,
                  rtl ? styles.rtlEdgeText : styles.leftText,
                ]}
                testID="rating-item-description"
              >
                {(rtl ? item?.descriptionAr : item?.descriptionEn) ||
                  item?.displayDescription ||
                  (rtl
                    ? 'لا يوجد وصف منشور لهذا الصنف.'
                    : 'No description has been published for this item.')}
              </Text>
              {routeOrderId ? (
                <View style={styles.verifiedItem}>
                  <Text
                    style={[styles.shield, !rtl && styles.shieldEnglish]}
                    testID="rating-item-verified-icon"
                  >
                    ✓
                  </Text>
                  <Text
                    style={[
                      styles.verifiedItemText,
                      !rtl && styles.verifiedItemTextEnglish,
                      rtl && styles.rtlText,
                    ]}
                    testID="rating-item-verified-text"
                  >
                    {rtl ? 'شراء موثق' : 'Verified purchase'}
                  </Text>
                </View>
              ) : null}
            </View>
            <CatalogImage
              detail
              fallbackIndex={index}
              item={entry.item}
              style={[
                styles.itemImage,
                rtl ? styles.itemImageArabic : styles.itemImageEnglish,
              ]}
              testID="rating-item-image"
            />
          </View>
        ) : null}

        <View
          style={[
            styles.aggregate,
            styles.rowReverse,
            rtl && styles.rtlContainer,
          ]}
          testID="rating-summary-card"
        >
          {feed.isLoading ? (
            <Text
              accessibilityRole="alert"
              style={[styles.unavailable, !rtl && styles.unavailableEnglish]}
            >
              {rtl ? 'جارٍ تحميل التقييمات…' : 'Loading ratings…'}
            </Text>
          ) : feed.isError ? (
            <View style={styles.centeredState}>
              <Text
                accessibilityRole="alert"
                style={[styles.unavailable, !rtl && styles.unavailableEnglish]}
              >
                {rtl
                  ? 'تعذر تحميل التقييمات من الخادم.'
                  : 'Ratings could not be loaded from the backend.'}
              </Text>
              <Pressable
                accessibilityRole="button"
                onPress={() => void feed.refetch()}
                style={styles.retry}
              >
                <Text
                  style={[styles.retryText, !rtl && styles.retryTextEnglish]}
                >
                  {rtl ? 'إعادة المحاولة' : 'Retry'}
                </Text>
              </Pressable>
            </View>
          ) : (
            <>
              <View style={styles.bars} testID="rating-distribution">
                {[5, 4, 3, 2, 1].map((value) => {
                  const count = feed.data?.distribution?.[value] ?? 0;
                  const percentage = total ? (count / total) * 100 : 0;
                  return (
                    <View key={value} style={styles.barRow}>
                      <View style={styles.barTrack}>
                        <View
                          style={[styles.barFill, { width: `${percentage}%` }]}
                        />
                      </View>
                      <Text
                        style={[
                          styles.barLabel,
                          !rtl && styles.barLabelEnglish,
                          rtl && styles.rtlText,
                        ]}
                      >
                        {value} ★
                      </Text>
                    </View>
                  );
                })}
              </View>
              <View style={styles.divider} />
              <View style={styles.score}>
                <Text style={[styles.bigScore, !rtl && styles.bigScoreEnglish]}>
                  {average.toFixed(1)}
                </Text>
                <Stars count={Math.round(average)} />
                <Text style={[styles.total, !rtl && styles.totalEnglish]}>
                  {total} {rtl ? 'تقييم' : total === 1 ? 'rating' : 'ratings'}
                </Text>
              </View>
            </>
          )}
        </View>

        <View
          style={[styles.filters, rtl && styles.rtlContainer]}
          testID="rating-filters"
        >
          {(['all', 'latest', 'highest'] as const).map((value) => (
            <Pressable
              key={value}
              accessibilityRole="button"
              accessibilityState={{ selected: filter === value }}
              onPress={() => setFilter(value)}
              style={[styles.filter, filter === value && styles.filterSelected]}
              testID={`rating-filter-${value}`}
            >
              <Text
                style={[styles.filterText, !rtl && styles.filterTextEnglish]}
              >
                {filterLabel(value, rtl)}
              </Text>
            </Pressable>
          ))}
        </View>

        {reviews.map((review, reviewIndex) => (
          <ReviewCard
            key={review.id ?? `${review.createdAt ?? 'rating'}-${reviewIndex}`}
            review={review}
            rtl={rtl}
          />
        ))}
        {!feed.isLoading && !feed.isError && reviews.length === 0 ? (
          <Text style={[styles.empty, !rtl && styles.emptyEnglish]}>
            {rtl ? 'لا توجد تقييمات منشورة.' : 'No published reviews yet.'}
          </Text>
        ) : null}

        <View
          style={[styles.form, rtl && styles.rtlContainer]}
          testID="rating-form"
        >
          <Text
            style={[
              styles.formTitle,
              !rtl && styles.formTitleEnglish,
              rtl ? styles.rtlEdgeText : styles.leftText,
            ]}
            testID="rating-form-title"
          >
            {rtl ? 'تقييمك' : 'Your rating'}
          </Text>
          <StarPicker value={rating} onChange={setRating} rtl={rtl} />
          <Text
            style={[
              styles.formLabel,
              !rtl && styles.formLabelEnglish,
              rtl ? styles.rtlEdgeText : styles.leftText,
            ]}
            testID="rating-form-label"
          >
            {rtl ? 'التعليق اختياري:' : 'Comment (optional):'}
          </Text>
          <TextInput
            accessibilityLabel={rtl ? 'تعليق التقييم' : 'Rating comment'}
            maxLength={4000}
            multiline
            onChangeText={setComment}
            placeholder={
              rtl ? 'شاركنا تجربتك…' : 'Tell us about your experience…'
            }
            placeholderTextColor="#6A8175"
            style={[
              styles.input,
              !rtl && styles.inputEnglish,
              {
                fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                textAlign: rtl ? 'right' : 'left',
                writingDirection: rtl ? 'rtl' : 'ltr',
              },
            ]}
            testID="review-comment"
            value={comment}
          />
          <Pressable
            accessibilityRole="button"
            accessibilityState={{ disabled: !isOnline || submit.isPending }}
            disabled={!isOnline || submit.isPending}
            onPress={send}
            style={[
              styles.submit,
              (!isOnline || submit.isPending) && styles.disabled,
            ]}
            testID="submit-rating"
          >
            <Text style={[styles.submitText, !rtl && styles.submitTextEnglish]}>
              {submit.isPending
                ? rtl
                  ? 'جارٍ الإرسال…'
                  : 'Submitting…'
                : rtl
                  ? 'اكتب تقييمك الآن'
                  : 'Submit your rating'}
            </Text>
          </Pressable>
          {notice ? (
            <Text
              accessibilityRole="alert"
              style={[styles.notice, !rtl && styles.noticeEnglish]}
            >
              {notice}
            </Text>
          ) : null}
          {notice === signInNotice(rtl) ? <GuestSignInCard rtl={rtl} /> : null}
        </View>
      </ScrollView>
    </ScreenBackground>
  );
}

function firstParam(value?: string | string[]): string | undefined {
  if (Array.isArray(value)) return value[0];
  return value;
}

export function ratingAcceptedAutomatically(
  status: string | undefined,
  commentText: string,
): boolean {
  if (status === 'APPROVED') {
    return true;
  }
  if (
    status === 'PENDING_MODERATION' ||
    status === 'REJECTED' ||
    status === 'HIDDEN'
  ) {
    return false;
  }
  return !commentText.trim();
}

function ratingSubmitNotice(
  rtl: boolean,
  status: string | undefined,
  commentText: string,
): string {
  if (ratingAcceptedAutomatically(status, commentText)) {
    return rtl
      ? 'تم قبول تقييمك ونشره.'
      : 'Your rating was accepted and published.';
  }
  return rtl
    ? 'تم إرسال تقييمك للمراجعة، وسيظهر بعد اعتماده.'
    : 'Your rating was submitted and will appear after moderation.';
}

function signInNotice(rtl: boolean): string {
  return rtl
    ? 'سجل الدخول لتقييم هذا الصنف من طلب مكتمل.'
    : 'Sign in to rate this item from a completed order.';
}

async function resolveEligibleOrder(
  menuItemId: string,
  requestedOrderId: string | undefined,
  rtl: boolean,
): Promise<
  { kind: 'order'; orderId: string } | { kind: 'error'; message: string }
> {
  const session = await loadSession();
  if (!session) {
    return { kind: 'error', message: signInNotice(rtl) };
  }
  if (requestedOrderId) {
    return { kind: 'order', orderId: requestedOrderId };
  }
  try {
    const eligibility = await loadRatingEligibility(menuItemId);
    if (eligibility.alreadyRated) {
      return {
        kind: 'error',
        message: rtl
          ? 'لقد قيّمت هذا الصنف مسبقاً من طلب مكتمل.'
          : 'You have already rated this item from a completed order.',
      };
    }
    if (eligibility.eligible && eligibility.orderId) {
      return { kind: 'order', orderId: eligibility.orderId };
    }
    return {
      kind: 'error',
      message: rtl
        ? 'يمكنك تقييم هذا الصنف بعد إكمال طلب يحتوي عليه.'
        : 'You can rate this item after completing an order that includes it.',
    };
  } catch {
    return {
      kind: 'error',
      message: rtl
        ? 'تعذر التحقق من أهلية التقييم. حاول مرة أخرى.'
        : 'Rating eligibility could not be verified. Try again.',
    };
  }
}

export function filterReviews(
  ratings: readonly PublicRating[],
  filter: ReviewFilter,
): PublicRating[] {
  const result = [...ratings];
  if (filter === 'highest') {
    return result.sort(
      (left, right) =>
        (right.rating ?? 0) - (left.rating ?? 0) ||
        timestamp(right.createdAt) - timestamp(left.createdAt),
    );
  }
  if (filter === 'latest') {
    return result.sort(
      (left, right) => timestamp(right.createdAt) - timestamp(left.createdAt),
    );
  }
  return result;
}

function timestamp(value?: string): number {
  const parsed = value ? Date.parse(value) : 0;
  return Number.isFinite(parsed) ? parsed : 0;
}

function filterLabel(filter: ReviewFilter, rtl: boolean): string {
  if (filter === 'all') return rtl ? 'الكل' : 'All';
  if (filter === 'latest') return rtl ? 'الأحدث' : 'Latest';
  return rtl ? 'الأعلى تقييماً' : 'Highest rated';
}

function ReviewCard({ review, rtl }: { review: PublicRating; rtl: boolean }) {
  const displayName =
    review.displayName || (rtl ? 'عميل موثق' : 'Verified customer');
  const initial = Array.from(displayName.trim())[0] ?? '✓';
  return (
    <View style={[styles.review, rtl && styles.rtlContainer]}>
      <View style={styles.reviewHeader}>
        <View style={styles.avatar}>
          <Text style={[styles.avatarText, !rtl && styles.avatarTextEnglish]}>
            {initial}
          </Text>
        </View>
        <View
          style={[styles.reviewerCopy, rtl && styles.reviewerCopyRtl]}
          testID={`rating-review-copy-${review.id ?? 'anonymous'}`}
        >
          <Text
            style={[
              styles.reviewer,
              !rtl && styles.reviewerEnglish,
              rtl ? styles.rtlEdgeText : styles.leftText,
            ]}
          >
            {displayName}
          </Text>
          <Text
            style={[
              styles.reviewDate,
              !rtl && styles.reviewDateEnglish,
              rtl ? styles.rtlEdgeText : styles.leftText,
            ]}
          >
            {formatDate(review.createdAt, rtl ? 'ar-SA' : 'en-US')}
          </Text>
        </View>
        {review.verifiedPurchase ? (
          <View style={styles.verifiedBadge}>
            <Text style={styles.shield}>✓</Text>
            <Text
              style={[
                styles.verifiedBadgeText,
                !rtl && styles.verifiedBadgeTextEnglish,
                rtl && styles.rtlText,
              ]}
            >
              {rtl ? 'شراء موثق' : 'Verified purchase'}
            </Text>
          </View>
        ) : null}
      </View>
      <View style={[styles.reviewStars, !rtl && styles.reviewStarsLeft]}>
        <Stars count={review.rating ?? 0} compact />
      </View>
      {review.comment ? (
        <Text
          style={[
            styles.comment,
            !rtl && styles.commentEnglish,
            rtl ? styles.rtlEdgeText : styles.leftText,
          ]}
          testID={`rating-review-comment-${review.id ?? 'anonymous'}`}
        >
          {review.comment}
        </Text>
      ) : null}
    </View>
  );
}

function formatDate(value: string | undefined, locale: string): string {
  if (!value) return '';
  const date = new Date(value);
  if (!Number.isFinite(date.getTime())) return '';
  return new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: 'numeric',
    year: 'numeric',
  }).format(date);
}

function StarPicker({
  value,
  onChange,
  rtl,
}: {
  value: number;
  onChange: (value: number) => void;
  rtl: boolean;
}) {
  return (
    <View style={styles.ratingPicker}>
      {[1, 2, 3, 4, 5].map((star) => (
        <Pressable
          key={star}
          accessibilityLabel={rtl ? `${star} نجوم` : `${star} stars`}
          accessibilityRole="button"
          accessibilityState={{ selected: value === star }}
          hitSlop={5}
          onPress={() => onChange(star)}
          testID={`rating-star-${star}`}
        >
          <Image
            source={catalogAssets.item.rating}
            style={[styles.pickerStar, star > value && styles.starOff]}
          />
        </Pressable>
      ))}
    </View>
  );
}

function Stars({
  count,
  compact = false,
}: {
  count: number;
  compact?: boolean;
}) {
  return (
    <View style={styles.stars}>
      {[1, 2, 3, 4, 5].map((value) => (
        <Image
          key={value}
          source={catalogAssets.item.rating}
          style={[
            compact ? styles.starCompact : styles.star,
            value > count && styles.starOff,
          ]}
        />
      ))}
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.24,
  shadowRadius: 8,
  elevation: 7,
} as const;

const styles = StyleSheet.create({
  page: { padding: 16, paddingBottom: 48 },
  pageRtl: { direction: 'rtl' },
  rtlContainer: { direction: 'rtl' },
  rowReverse: { flexDirection: 'row-reverse' },
  leftText: { textAlign: 'left' },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  rtlEdgeText: {
    maxWidth: '100%',
    alignSelf: 'flex-start',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  header: {
    minHeight: 104,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  headerButton: {
    width: 58,
    height: 58,
    alignItems: 'center',
    justifyContent: 'center',
  },
  back: { width: 54, height: 54 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  cart: { width: 58, height: 58 },
  headingGroup: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  title: { color: GREEN, fontSize: 28, textAlign: 'center' },
  titleEnglish: { fontSize: 25.2 },
  item: {
    minHeight: 218,
    padding: 14,
    gap: 14,
    borderRadius: 32,
    backgroundColor: PALE,
    flexDirection: 'row',
    ...shadow,
  },
  itemRtl: { direction: 'rtl' },
  itemEnglish: { minHeight: 0, alignItems: 'flex-start' },
  itemCopy: { flex: 1, justifyContent: 'center' },
  itemCopyEnglish: { alignSelf: 'stretch', justifyContent: 'flex-start' },
  itemCopyRtl: { alignItems: 'flex-start', direction: 'rtl' },
  itemName: { color: CORAL, fontSize: 38.4, textAlign: 'right' },
  itemNameEnglish: { fontSize: 24.576 },
  description: {
    color: GREEN,
    fontSize: 21.6,
    lineHeight: 34.8,
    textAlign: 'right',
  },
  descriptionEnglish: { fontSize: 13.824, lineHeight: 22.272 },
  itemImage: { width: '43%', borderRadius: 27 },
  itemImageArabic: { minHeight: 190 },
  itemImageEnglish: { aspectRatio: 1, alignSelf: 'flex-start' },
  verifiedItem: {
    alignSelf: 'flex-start',
    marginTop: 10,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  verifiedItemText: { color: GREEN, fontSize: 16 },
  verifiedItemTextEnglish: { fontSize: 11.52 },
  shield: {
    width: 27,
    height: 27,
    borderRadius: 10,
    backgroundColor: GREEN,
    color: 'white',
    fontSize: 18,
    lineHeight: 27,
    textAlign: 'center',
  },
  shieldEnglish: { fontSize: 14.4, lineHeight: 21.6 },
  aggregate: {
    minHeight: 218,
    marginTop: 18,
    padding: 18,
    borderRadius: 32,
    backgroundColor: PALE,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    gap: 16,
    ...shadow,
  },
  score: { minWidth: 105, alignItems: 'center' },
  bigScore: { color: CORAL, fontSize: 66, lineHeight: 75 },
  bigScoreEnglish: { fontSize: 59.4, lineHeight: 67.5 },
  total: { marginTop: 8, color: GREEN, fontSize: 18 },
  totalEnglish: { fontSize: 16.2 },
  stars: { flexDirection: 'row', gap: 3 },
  star: { width: 28, height: 28, tintColor: YELLOW },
  starCompact: { width: 25, height: 25, tintColor: YELLOW },
  starOff: { opacity: 0.2 },
  divider: { width: 3, height: 160, borderRadius: 2, backgroundColor: YELLOW },
  bars: { flex: 1, gap: 13 },
  barRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  barTrack: { flex: 1, height: 11, borderRadius: 6, backgroundColor: '#FFF' },
  barFill: { height: 11, borderRadius: 6, backgroundColor: GREEN },
  barLabel: { width: 40, color: GREEN, fontSize: 17 },
  barLabelEnglish: { fontSize: 15.3 },
  centeredState: { flex: 1, alignItems: 'center' },
  unavailable: {
    color: '#9D443D',
    fontSize: 18,
    textAlign: 'center',
    padding: 20,
  },
  unavailableEnglish: { fontSize: 16.2 },
  retry: {
    minHeight: 46,
    paddingHorizontal: 22,
    borderRadius: 23,
    backgroundColor: GREEN,
    justifyContent: 'center',
  },
  retryText: { color: 'white', fontSize: 17 },
  retryTextEnglish: { fontSize: 15.3 },
  filters: { marginTop: 18, flexDirection: 'row', gap: 10 },
  filter: {
    minHeight: 54,
    paddingHorizontal: 18,
    borderRadius: 27,
    backgroundColor: PALE,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  filterSelected: { backgroundColor: '#FFD45B' },
  filterText: { color: GREEN, fontSize: 18 },
  filterTextEnglish: { fontSize: 16.2 },
  review: {
    marginTop: 16,
    padding: 18,
    borderRadius: 30,
    backgroundColor: PALE,
    ...shadow,
  },
  reviewHeader: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  avatar: {
    width: 62,
    height: 62,
    borderRadius: 31,
    backgroundColor: '#D4E4DB',
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: { color: GREEN, fontSize: 29 },
  avatarTextEnglish: { fontSize: 26.1 },
  reviewerCopy: { flex: 1 },
  reviewerCopyRtl: { alignItems: 'flex-start', direction: 'rtl' },
  reviewer: { color: GREEN, fontSize: 23, textAlign: 'right' },
  reviewerEnglish: { fontSize: 20.7 },
  reviewDate: { color: GREEN, fontSize: 15, textAlign: 'right' },
  reviewDateEnglish: { fontSize: 13.5 },
  verifiedBadge: {
    paddingVertical: 7,
    paddingHorizontal: 10,
    borderRadius: 19,
    backgroundColor: PALE_LIGHT,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
  },
  verifiedBadgeText: { color: GREEN, fontSize: 14 },
  verifiedBadgeTextEnglish: { fontSize: 12.6 },
  reviewStars: { marginTop: 8, alignItems: 'flex-end' },
  reviewStarsLeft: { alignItems: 'flex-start' },
  comment: {
    marginTop: 10,
    color: GREEN,
    fontSize: 18,
    lineHeight: 28,
    textAlign: 'right',
  },
  commentEnglish: { fontSize: 16.2, lineHeight: 25.2 },
  empty: { color: GREEN, fontSize: 17, textAlign: 'center', padding: 24 },
  emptyEnglish: { fontSize: 15.3 },
  form: {
    marginTop: 20,
    padding: 18,
    borderRadius: 32,
    backgroundColor: PALE,
    ...shadow,
  },
  formTitle: { color: GREEN, fontSize: 30, textAlign: 'right' },
  formTitleEnglish: { fontSize: 27 },
  ratingPicker: {
    marginVertical: 12,
    paddingVertical: 10,
    flexDirection: 'row',
    alignSelf: 'center',
    gap: 10,
  },
  pickerStar: { width: 43, height: 43, tintColor: YELLOW },
  formLabel: { color: GREEN, fontSize: 21, textAlign: 'right' },
  formLabelEnglish: { fontSize: 18.9 },
  input: {
    minHeight: 124,
    marginTop: 10,
    padding: 16,
    borderRadius: 26,
    backgroundColor: PALE_LIGHT,
    color: GREEN,
    fontSize: 18,
    textAlignVertical: 'top',
    ...shadow,
  },
  inputEnglish: { fontSize: 16.2 },
  submit: {
    minHeight: 68,
    marginTop: 18,
    borderRadius: 34,
    backgroundColor: CORAL,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  submitText: { color: 'white', fontSize: 26 },
  submitTextEnglish: { fontSize: 23.4 },
  notice: {
    color: '#9D443D',
    fontSize: 16,
    lineHeight: 24,
    textAlign: 'center',
    marginTop: 12,
  },
  noticeEnglish: { fontSize: 14.4, lineHeight: 21.6 },
  disabled: { opacity: 0.55 },
});
