import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import { Animated, Easing, Image, type LayoutChangeEvent, PanResponder, Pressable, StyleSheet, View } from 'react-native';
import Reanimated, { cancelAnimation, Easing as ReanimatedEasing, useAnimatedStyle, useSharedValue, withRepeat, withTiming } from 'react-native-reanimated';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale, setLocale, type AppLocale } from '@/shared/i18n';
import { entryAssets } from './assets';
import { completeOnboarding } from './preferences';
import { ScreenBackground } from './ScreenBackground';

const CARD_SCALES = [1, 0.77, 0.56] as const;
const CARD_OFFSETS = [0, 0.72, 1.2] as const;
const CARD_COUNT = 3;

export function getPageAfterSwipe(page: number, distanceX: number, rtl: boolean) {
  if (Math.abs(distanceX) < 32) return page;
  const forward = rtl ? distanceX > 0 : distanceX < 0;
  return (page + (forward ? 1 : -1) + CARD_COUNT) % CARD_COUNT;
}

export function getDeckBaseLeft(viewportWidth: number, cardWidth: number, rtl: boolean) {
  const deckWidth = cardWidth * 1.98;
  const centeredDeckLeft = (viewportWidth - deckWidth) / 2;
  return rtl ? centeredDeckLeft - cardWidth * 0.02 : centeredDeckLeft;
}

function WelcomeNoticeMarquee({ children, rtl = false, textTestID = 'welcome-notice-text' }: { children: string; rtl?: boolean; textTestID?: string }) {
  const offset = useSharedValue(0);
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const separatorWidth = rtl ? 32 : 24;
  const cycleWidth = textWidth + separatorWidth;
  const copyCount = textWidth > 0 ? Math.max(4, Math.ceil(viewportWidth / cycleWidth) + 3) : 4;

  useEffect(() => {
    if (textWidth <= 0 || viewportWidth <= 0) return;
    cancelAnimation(offset);
    const start = rtl ? -cycleWidth : 0;
    const end = rtl ? 0 : -cycleWidth;
    offset.value = start;
    offset.value = withRepeat(withTiming(end, {
      duration: Math.max(4000, cycleWidth * 24),
      easing: ReanimatedEasing.linear,
    }), -1, false);
    return () => cancelAnimation(offset);
  }, [cycleWidth, offset, rtl, textWidth, viewportWidth]);

  const movingTrackStyle = useAnimatedStyle(() => ({ transform: [{ translateX: offset.value }] }));

  return <View testID="welcome-notice-viewport" onLayout={(event) => setViewportWidth(event.nativeEvent.layout.width)} style={styles.noticeViewport}>
    <Text testID="welcome-notice-measure" accessible={false} numberOfLines={1} onLayout={(event) => setTextWidth(Math.ceil(event.nativeEvent.layout.width))} style={[styles.noticeText, rtl && styles.noticeTextArabic, styles.noticeTextMeasure, { writingDirection: rtl ? 'rtl' : 'ltr' }]}>{children}</Text>
    <Reanimated.View testID="welcome-notice-marquee" accessible accessibilityLabel={children} accessibilityHint={rtl ? 'Scrolls continuously from left to right' : 'Scrolls continuously from right to left'} renderToHardwareTextureAndroid shouldRasterizeIOS style={[styles.noticeMarquee, { width: cycleWidth * copyCount }, movingTrackStyle]}> 
      {Array.from({ length: copyCount }, (_, index) => <View key={index} style={{ width: cycleWidth }}><Text testID={index === 0 ? textTestID : undefined} accessible={false} numberOfLines={1} style={[styles.noticeText, rtl && styles.noticeTextArabic, { width: textWidth, writingDirection: rtl ? 'rtl' : 'ltr' }]}>{children}</Text></View>)}
    </Reanimated.View>
  </View>;
}

export function OnboardingScreen() {
  const [locale, setDisplayedLocale] = useState<AppLocale>(() => getLocale()); const rtl = locale === 'ar';
  const [carouselHeight, setCarouselHeight] = useState(0);
  const [carouselWidth, setCarouselWidth] = useState(0);
  const cardHeight = Math.max(1, carouselHeight - 4);
  const cardWidth = cardHeight * (2674 / 6504);
  const [page, setPage] = useState(0);
  const [cardMotion] = useState(() => entryAssets.onboarding.map(() => ({ scale: new Animated.Value(1), translateX: new Animated.Value(0), translateY: new Animated.Value(0) })));
  const finish = async () => {
    await completeOnboarding();
    router.replace({ pathname: '/auth', params: { mode: 'register' } });
  };
  const toggleLanguage = async () => { const nextLocale: AppLocale = locale === 'ar' ? 'en' : 'ar'; await setLocale(nextLocale); setDisplayedLocale(nextLocale); };
  const next = () => { if (page >= 2) void finish(); else setPage(page + 1); };
  const onCarouselLayout = (event: LayoutChangeEvent) => { setCarouselHeight(event.nativeEvent.layout.height); setCarouselWidth(event.nativeEvent.layout.width); };
  const panResponder = useMemo(() => PanResponder.create({
    onMoveShouldSetPanResponder: (_, gesture) => Math.abs(gesture.dx) > 8 && Math.abs(gesture.dx) > Math.abs(gesture.dy),
    onPanResponderRelease: (_, gesture) => setPage(current => getPageAfterSwipe(current, gesture.dx, rtl)),
    onPanResponderTerminate: (_, gesture) => setPage(current => getPageAfterSwipe(current, gesture.dx, rtl)),
  }), [rtl]);

  useEffect(() => {
    if (carouselHeight <= 0 || carouselWidth <= 0) return;
    const direction = rtl ? -1 : 1;
    const animations = cardMotion.flatMap((motion, index) => {
      const role = ((index - page + CARD_COUNT) % CARD_COUNT) as 0 | 1 | 2;
      const scale = CARD_SCALES[role];
      return [
        Animated.timing(motion.scale, { toValue: scale, duration: 260, easing: Easing.out(Easing.cubic), useNativeDriver: true }),
        Animated.timing(motion.translateX, { toValue: direction * cardWidth * CARD_OFFSETS[role], duration: 260, easing: Easing.out(Easing.cubic), useNativeDriver: true }),
        Animated.timing(motion.translateY, { toValue: (1 - scale) * cardHeight / 2, duration: 260, easing: Easing.out(Easing.cubic), useNativeDriver: true }),
      ];
    });
    const transition = Animated.parallel(animations);
    transition.start();
    return () => transition.stop();
  }, [cardHeight, cardMotion, cardWidth, carouselHeight, carouselWidth, page, rtl]);
  return <ScreenBackground source={entryAssets.onboardingBackground}>
    <View style={styles.content}>
      <View style={[styles.topBar, { flexDirection: rtl ? 'row-reverse' : 'row' }]}><Pressable accessibilityRole="button" onPress={() => void finish()} style={styles.skip}><Text testID="welcome-skip-text" style={[styles.skipText, rtl && styles.skipTextArabic]}>{rtl ? 'تخطي' : 'Skip'}</Text></Pressable><Pressable testID="welcome-language-switch" accessibilityRole="button" accessibilityLabel={rtl ? 'التبديل إلى الإنجليزية' : 'Switch to Arabic'} onPress={() => void toggleLanguage()} style={[styles.language, { direction: rtl ? 'rtl' : 'ltr' }]}><Image testID="welcome-language-switch-icon" source={entryAssets.languageNoticeIcon} resizeMode="contain" style={styles.languageIcon} /><Text testID="welcome-language-text" style={[styles.languageText, rtl && styles.languageTextArabic]}>{rtl ? 'العربية' : 'English'}</Text></Pressable></View>
      <Image source={rtl ? entryAssets.logoArabic : entryAssets.logoEnglish} resizeMode="contain" style={styles.logo} accessibilityLabel={rtl ? 'لقمة' : 'Luqma'} />
      <View testID="onboarding-carousel-canvas" onLayout={onCarouselLayout} style={styles.carouselCanvas}>
        {carouselHeight > 0 && carouselWidth > 0 && <View
          testID="onboarding-carousel-deck"
          accessible
          accessibilityRole="adjustable"
          accessibilityLabel={`Page ${page + 1} of 3`}
          accessibilityHint={rtl ? 'Swipe right for the next card' : 'Swipe left for the next card'}
          accessibilityActions={[{ name: 'increment', label: 'Next card' }, { name: 'decrement', label: 'Previous card' }]}
          onAccessibilityAction={(event) => setPage(current => event.nativeEvent.actionName === 'increment' ? (current + 1) % CARD_COUNT : (current - 1 + CARD_COUNT) % CARD_COUNT)}
          style={[styles.cardDeck, { direction: rtl ? 'rtl' : 'ltr' }]}
          {...panResponder.panHandlers}
        >
          {entryAssets.onboarding.map((item, index) => {
            const role = ((index - page + CARD_COUNT) % CARD_COUNT) as 0 | 1 | 2;
            const motion = cardMotion[index]!;
            return <Animated.View
              key={index}
              testID={`onboarding-card-${index}`}
              style={[styles.deckCard, {
                left: getDeckBaseLeft(carouselWidth, cardWidth, rtl),
                width: cardWidth,
                height: cardHeight,
                zIndex: 3 - role,
                elevation: 3 - role,
                transform: [{ translateX: motion.translateX }, { translateY: motion.translateY }, { scale: motion.scale }],
              }]}
            ><Image accessibilityLabel={`Onboarding panel ${index + 1} of 3`} source={item} resizeMode="contain" style={styles.cardImage} /></Animated.View>;
          })}
        </View>}
      </View>
      <View testID="onboarding-dots" accessibilityLabel={`Page ${page + 1} of 3`} style={styles.dots}>{(rtl ? [2,1,0] : [0,1,2]).map(index => <View key={index} testID={`onboarding-dot-${index}`} style={[styles.dot, index === page && styles.activeDot]} />)}</View>
      <Pressable testID="onboarding-next" accessibilityRole="button" onPress={next} style={[styles.next, { direction: rtl ? 'rtl' : 'ltr' }]}><Text testID="onboarding-next-arrow" style={styles.arrow}>{rtl ? '←' : '→'}</Text><Text testID="onboarding-next-text" style={[styles.nextText, rtl && styles.nextTextArabic]}>{page === 2 ? (rtl ? 'ابدأ الآن' : 'Get started') : (rtl ? 'التالي' : 'Next')}</Text></Pressable>
      <View testID="welcome-notice-card" style={styles.notice}><Image testID="welcome-language-notice-icon" source={entryAssets.languageNoticeIcon} resizeMode="contain" style={styles.noticeIcon} />{rtl ? <WelcomeNoticeMarquee rtl textTestID="welcome-notice-text-ar">يمكنك تغيير اللغة لاحقاً من الإعدادات</WelcomeNoticeMarquee> : <WelcomeNoticeMarquee>You can change language later in Settings</WelcomeNoticeMarquee>}</View>
    </View>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#17231D', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.25, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  content: { flex: 1, paddingTop: 8, paddingBottom: 12 }, topBar: { zIndex: 2, justifyContent: 'space-between', paddingHorizontal: 24 }, skip: { ...shadow, minWidth: 90, minHeight: 48, paddingHorizontal: 18, borderRadius: 24, backgroundColor: '#E7F0EB', alignItems: 'center', justifyContent: 'center' }, skipText: { color: '#08734F', fontSize: 20, fontWeight: '700' }, skipTextArabic: { fontSize: 24, lineHeight: 31 }, language: { ...shadow, minHeight: 48, paddingHorizontal: 16, borderRadius: 24, backgroundColor: '#E7F0EB', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8 }, languageIcon: { width: 24, height: 24 }, languageText: { color: '#08734F', fontSize: 19, fontWeight: '700' }, languageTextArabic: { fontSize: 22.8, lineHeight: 30 },
  logo: { alignSelf: 'center', width: '55%', height: '20%', maxHeight: 180, minHeight: 118, marginTop: -24, marginBottom: -12 }, carouselCanvas: { flex: 1, minHeight: 0, overflow: 'hidden' }, cardDeck: { flex: 1, overflow: 'hidden' }, deckCard: { position: 'absolute', bottom: 0 }, cardImage: { width: '100%', height: '100%' }, dots: { direction: 'ltr', flexDirection: 'row', justifyContent: 'center', gap: 18, marginVertical: 8 }, dot: { width: 14, height: 14, borderRadius: 7, backgroundColor: '#E5EEE9', ...shadow }, activeDot: { backgroundColor: '#17765F' },
  next: { ...shadow, marginHorizontal: 30, minHeight: 70, borderRadius: 35, backgroundColor: '#17765F', alignItems: 'center', justifyContent: 'center' }, nextText: { color: 'white', fontSize: 31, fontWeight: '700' }, nextTextArabic: { fontSize: 37.2, lineHeight: 46 }, arrow: { position: 'absolute', end: 18, color: '#17765F', backgroundColor: '#E7F0EB', borderRadius: 26, width: 52, height: 52, textAlign: 'center', lineHeight: 48, fontSize: 34 },
  notice: { ...shadow, alignSelf: 'center', width: '86%', height: 58, marginTop: 12, borderRadius: 29, paddingHorizontal: 14, direction: 'ltr', flexDirection: 'row', alignItems: 'center', gap: 9, backgroundColor: '#E7F0EB', overflow: 'hidden' }, noticeIcon: { width: 34, height: 34, flexShrink: 0 }, noticeViewport: { flex: 1, height: 30, overflow: 'hidden', justifyContent: 'center' }, noticeMarquee: { position: 'absolute', left: 0, flexDirection: 'row', direction: 'ltr', alignItems: 'center' }, noticeText: { flexShrink: 1, color: '#08734F', fontSize: 17, lineHeight: 25, fontWeight: '600', textAlign: 'center' }, noticeTextArabic: { fontSize: 23.52, lineHeight: 31.2 }, noticeTextMeasure: { position: 'absolute', left: 0, opacity: 0, flexShrink: 0, alignSelf: 'flex-start' },
});
