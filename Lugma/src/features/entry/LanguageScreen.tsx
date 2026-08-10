import { useLocalSearchParams, router } from 'expo-router';
import { useEffect, useState } from 'react';
import { Animated, Easing, Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { setLocale, type AppLocale } from '@/shared/i18n';
import { entryAssets } from './assets';
import { ScreenBackground } from './ScreenBackground';
import { SaudiBurgerChase } from './SaudiBurgerChase';

interface LanguageOptionProps { locale: AppLocale; selected: boolean; onPress(): void }
function LanguageOption({ locale, selected, onPress }: LanguageOptionProps) {
  const arabic = locale === 'ar';
  const direction = arabic ? 'rtl' : 'ltr';
  return <Pressable testID={`language-${locale}`} accessibilityRole="radio" accessibilityState={{ checked: selected }} onPress={onPress} style={[styles.option, { direction }, selected && styles.optionSelected]}>
    <View style={[styles.check, selected && styles.checkSelected]}><Text style={[styles.checkText, selected && styles.checkTextSelected]}>✓</Text></View>
    <View testID={`language-${locale}-content`} style={[styles.optionContent, { direction }]}>
      <Image testID={`language-${locale}-preview`} source={arabic ? entryAssets.arabicPreview : entryAssets.englishPreview} resizeMode="contain" style={styles.preview} />
      <Text numberOfLines={1} style={[styles.optionTitle, arabic ? styles.optionTitleArabic : styles.optionTitleEnglish]}>{arabic ? 'العربية' : 'English'}</Text>
      <Image testID={`language-${locale}-art`} source={arabic ? entryAssets.arabicIcon : entryAssets.englishIcon} resizeMode="contain" style={[styles.languageArt, arabic ? styles.languageArtArabic : styles.languageArtEnglish]} />
    </View>
  </Pressable>;
}

function ScrollingNoticeText({ children, rtl }: { children: string; rtl: boolean }) {
  const [offset] = useState(() => new Animated.Value(0));
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);

  useEffect(() => {
    if (textWidth <= 0 || viewportWidth <= 0) return;
    const cycleWidth = textWidth + 24;
    const start = rtl ? -cycleWidth : 0;
    const end = rtl ? 0 : -cycleWidth;
    offset.stopAnimation();
    offset.setValue(start);
    const animation = Animated.loop(Animated.timing(offset, {
      toValue: end,
      duration: Math.max(4000, cycleWidth * 24),
      easing: Easing.linear,
      useNativeDriver: true,
    }));
    animation.start();
    return () => animation.stop();
  }, [offset, rtl, textWidth, viewportWidth]);

  const cycleWidth = textWidth + 24;
  const copyCount = cycleWidth > 24 ? Math.max(2, Math.ceil(viewportWidth / cycleWidth) + 2) : 2;

  return <View testID="language-notice-viewport" onLayout={(event) => setViewportWidth(event.nativeEvent.layout.width)} style={styles.noticeViewport}>
    <Text
      testID="language-notice-measure"
      accessible={false}
      numberOfLines={1}
      onTextLayout={(event) => setTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))}
      style={[styles.noticeText, rtl && styles.noticeTextArabic, styles.noticeTextMeasure, { writingDirection: rtl ? 'rtl' : 'ltr' }]}
    >{children}</Text>
    <Animated.View
      testID="language-notice-marquee"
      accessible
      accessibilityLabel={children}
      accessibilityHint={rtl ? 'Scrolls from left to right' : 'Scrolls from right to left'}
      style={[styles.noticeMarquee, { width: cycleWidth * copyCount, transform: [{ translateX: offset }] }]}
    >
      {Array.from({ length: copyCount }, (_, index) => <View key={index} style={{ width: cycleWidth }}>
        <Text
          testID={index === 0 ? 'language-notice-text' : undefined}
          accessible={false}
          numberOfLines={1}
          style={[styles.noticeText, rtl && styles.noticeTextArabic, { width: textWidth, writingDirection: rtl ? 'rtl' : 'ltr' }]}
        >{children}</Text>
      </View>)}
    </Animated.View>
  </View>;
}

export function LanguageScreen() {
  const params = useLocalSearchParams<{ selected?: string }>();
  const [selected, setSelected] = useState<AppLocale>(params.selected === 'en' ? 'en' : 'ar');
  const continueToOnboarding = async () => { await setLocale(selected); router.replace('/onboarding'); };
  return <ScreenBackground source={entryAssets.languageBackground}>
    <SaudiBurgerChase />
    <ScrollView contentContainerStyle={styles.content} bounces={false}>
      <Image source={entryAssets.logoArabic} resizeMode="contain" style={styles.logo} accessibilityLabel="لقمة" />
      <Text style={styles.headingAr}>اختر اللغة...</Text><Text style={styles.headingEn}>Choose your language</Text>
      <View accessibilityRole="radiogroup" style={styles.panel}>
        <LanguageOption locale="ar" selected={selected === 'ar'} onPress={() => setSelected('ar')} />
        <LanguageOption locale="en" selected={selected === 'en'} onPress={() => setSelected('en')} />
        <Pressable testID="language-continue" accessibilityRole="button" onPress={() => void continueToOnboarding()} style={[styles.continueButton, { direction: selected === 'ar' ? 'rtl' : 'ltr' }]}>
          <Text testID="language-continue-arrow" style={styles.forwardArrow}>{selected === 'ar' ? '←' : '→'}</Text><Text testID="language-continue-text" style={[styles.continueText, selected === 'ar' && styles.continueTextArabic]}>{selected === 'ar' ? 'متابعة' : 'Continue'}</Text>
        </Pressable>
        <View style={[styles.notice, { direction: selected === 'ar' ? 'rtl' : 'ltr' }]}><ScrollingNoticeText rtl={selected === 'ar'}>{selected === 'ar' ? 'يمكنك تغيير اللغة لاحقاً من الإعدادات' : 'You can change language later in Settings'}</ScrollingNoticeText><Image testID="language-notice-icon" source={entryAssets.languageNoticeIcon} resizeMode="contain" style={styles.noticeIcon} /></View>
      </View>
    </ScrollView>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#19231E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.28, shadowRadius: 8, elevation: 7 } as const;
const styles = StyleSheet.create({
  content: { flexGrow: 1, zIndex: 1, alignItems: 'center', paddingHorizontal: 14, paddingTop: 18, paddingBottom: 18 }, logo: { width: '64%', height: 210 },
  headingAr: { marginTop: -8, color: '#08734F', fontSize: 32, fontWeight: '700', textShadowColor: '#AAB4AC', textShadowOffset: { width: 1, height: 2 }, textShadowRadius: 3 }, headingEn: { color: '#08734F', fontSize: 27, fontWeight: '700', marginBottom: 18 },
  panel: { width: '100%', paddingHorizontal: 16, paddingVertical: 20, gap: 19, backgroundColor: 'rgba(229,240,234,0.91)', borderRadius: 45 },
  option: { ...shadow, minHeight: 146, borderRadius: 38, backgroundColor: '#E8F1EC', justifyContent: 'center' }, optionSelected: { backgroundColor: '#E4F0EA' },
  optionContent: { width: '100%', height: 104, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-evenly' },
  check: { position: 'absolute', top: 14, end: 24, width: 28, height: 28, borderRadius: 14, alignItems: 'center', justifyContent: 'center', backgroundColor: 'white', zIndex: 1 }, checkSelected: { backgroundColor: '#08734F' }, checkText: { color: '#E2EFE8', fontSize: 18, lineHeight: 23, fontWeight: '800' }, checkTextSelected: { color: 'white' },
  languageArt: { width: 80, height: 80 }, languageArtArabic: { transform: [{ translateX: 6 }] }, languageArtEnglish: { transform: [{ translateX: -16 }] }, optionTitle: { flexShrink: 0, textAlign: 'center', color: '#08734F', fontWeight: '700' }, optionTitleArabic: { fontSize: 43, lineHeight: 52 }, optionTitleEnglish: { fontSize: 27, lineHeight: 34 }, preview: { width: 110, height: 110 },
  continueButton: { ...shadow, minHeight: 58, marginTop: 11, borderRadius: 29, backgroundColor: '#17765F', flexDirection: 'row', alignItems: 'center', justifyContent: 'center' }, continueText: { color: 'white', fontSize: 27, fontWeight: '700' }, continueTextArabic: { fontSize: 32 }, forwardArrow: { position: 'absolute', end: 14, color: '#17765F', backgroundColor: '#E7F0EB', borderRadius: 22, width: 44, height: 44, textAlign: 'center', lineHeight: 40, fontSize: 30 },
  notice: { ...shadow, alignSelf: 'center', width: '75%', height: 48, paddingHorizontal: 14, borderRadius: 24, backgroundColor: '#E7F0EB', flexDirection: 'row', gap: 10, alignItems: 'center' }, noticeViewport: { flex: 1, height: 30, overflow: 'hidden', justifyContent: 'center' }, noticeMarquee: { position: 'absolute', left: 0, flexDirection: 'row', direction: 'ltr', alignItems: 'center' }, noticeIcon: { width: 28, height: 28, flexShrink: 0 }, noticeText: { color: '#08734F', fontFamily: 'SadaRegular', fontSize: 17, lineHeight: 25, fontWeight: '600', textAlign: 'center' }, noticeTextArabic: { fontSize: 20, lineHeight: 30 }, noticeTextMeasure: { position: 'absolute', width: 1000, opacity: 0 },
});
