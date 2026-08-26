import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import {
  Image,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { runtime } from '@/shared/config/runtime';
import {
  loadBrandContact,
  loadLegalDocument,
  loadLegalDocuments,
  type BrandContact,
  type LegalDocument,
} from './commerce-api';
import { useSupportComplaint } from './use-support-complaint';

const documentTypes = [
  'COOKIE_POLICY',
  'DELIVERY_POLICY',
  'LOYALTY_PROGRAM',
  'CONTACT',
  'TERMS_AND_CONDITIONS',
  'REFUND_POLICY',
  'PRIVACY_POLICY',
  'MAINTENANCE',
] as const;
type DocumentType = (typeof documentTypes)[number];
const backendDocumentTypes = new Set([
  'COOKIE_POLICY',
  'DELIVERY_POLICY',
  'LOYALTY_PROGRAM',
  'TERMS_AND_CONDITIONS',
  'REFUND_POLICY',
  'PRIVACY_POLICY',
]);

export function LegalScreen() {
  const params = useLocalSearchParams<{ type?: string }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { openSupport, supportHost } = useSupportComplaint();
  const initial = documentTypes.includes(params.type as DocumentType)
    ? (params.type as DocumentType)
    : 'PRIVACY_POLICY';
  const [selected, setSelected] = useState<DocumentType>(initial);
  const backendType = backendDocumentTypes.has(selected) ? selected : undefined;
  const catalog = useQuery({
    queryKey: ['mobile', 'public', 'legal', 'catalog', locale],
    queryFn: loadLegalDocuments,
    retry: false,
  });
  const document = useQuery({
    queryKey: ['mobile', 'public', 'legal', backendType, locale],
    queryFn: () => loadLegalDocument(backendType!),
    enabled: Boolean(backendType),
    retry: false,
  });
  const contact = useQuery({
    queryKey: ['mobile', 'public', 'brand-contact', runtime.brandCode, locale],
    queryFn: () => loadBrandContact(runtime.brandCode),
    enabled: selected === 'CONTACT',
    retry: false,
  });
  const openTab = (type: DocumentType) => {
    setSelected(type);
  };

  return (
    <ScreenBackground source={catalogAssets.legalBackground}>
      {supportHost}
      <ScrollView bounces={false} contentContainerStyle={styles.page}>
        <View
          testID="information-header"
          style={[styles.header, !rtl && styles.headerEnglish]}
        >
          <Pressable
            testID="information-cart"
            accessibilityRole="button"
            accessibilityLabel={rtl ? 'فتح السلة' : 'Open cart'}
            hitSlop={8}
            onPress={() => router.push('/cart')}
          >
            <Image source={catalogAssets.cart} style={styles.cart} />
          </Pressable>
          <Text style={styles.title}>
            {rtl ? 'الخصوصية و الشروط' : 'Privacy & terms'}
          </Text>
          <Pressable
            testID="information-return"
            accessibilityLabel={rtl ? 'رجوع' : 'Back'}
            onPress={() => router.back()}
          >
            <Image
              source={catalogAssets.back}
              style={[styles.back, !rtl && styles.backEnglish]}
              testID="information-return-icon"
            />
          </Pressable>
        </View>
        <View style={styles.panel}>
          <View style={styles.tabs}>
            {[documentTypes.slice(0, 4), documentTypes.slice(4, 8)].map(
              (row, rowIndex) => (
                <View
                  key={rowIndex}
                  testID={`information-row-${rowIndex + 1}`}
                  style={styles.tabRow}
                >
                  {row.map((type, columnIndex) => {
                    const index = rowIndex * 4 + columnIndex;
                    return (
                      <Pressable
                        key={type}
                        testID={`legal-${type.toLowerCase()}`}
                        onPress={() => openTab(type)}
                        style={[
                          styles.tab,
                          selected === type && styles.activeTab,
                        ]}
                      >
                        <Image
                          testID={`information-${type.toLowerCase()}-icon`}
                          source={informationIcon(type, index)}
                          style={styles.tabIcon}
                        />
                        <Text style={styles.tabText}>
                          {tabLabel(type, rtl)}
                        </Text>
                      </Pressable>
                    );
                  })}
                </View>
              ),
            )}
          </View>
          <View
            style={[styles.document, rtl && styles.documentRtl]}
            testID="information-document-card"
          >
            <DocumentBody
              rtl={rtl}
              locale={locale}
              selected={selected}
              backendType={backendType}
              catalogLoading={catalog.isLoading}
              document={document.data}
              documentLoading={document.isLoading}
              contact={contact.data}
              contactLoading={contact.isLoading}
              contactError={contact.isError}
              onOpenSupport={openSupport}
            />
          </View>
        </View>
      </ScrollView>
    </ScreenBackground>
  );
}

function informationIcon(type: DocumentType, fallbackIndex: number) {
  // The artwork files for Contact and Maintenance are opposite their visual
  // card positions: Icons-08 is Contact and Icons-04 is construction work.
  if (type === 'CONTACT') return catalogAssets.information[7];
  if (type === 'MAINTENANCE') return catalogAssets.information[3];
  return catalogAssets.information[fallbackIndex];
}

function DocumentBody({
  rtl,
  locale,
  selected,
  backendType,
  catalogLoading,
  document,
  documentLoading,
  contact,
  contactLoading,
  contactError,
  onOpenSupport,
}: {
  rtl: boolean;
  locale: 'ar' | 'en';
  selected: DocumentType;
  backendType?: string;
  catalogLoading: boolean;
  document?: LegalDocument;
  documentLoading: boolean;
  contact?: BrandContact;
  contactLoading: boolean;
  contactError: boolean;
  onOpenSupport(): void;
}) {
  const align = rtl ? styles.rtlText : styles.ltrText;
  if (selected === 'CONTACT') {
    return (
      <ContactBody
        align={align}
        contact={contact}
        error={contactError}
        loading={contactLoading}
        onOpenSupport={onOpenSupport}
        rtl={rtl}
      />
    );
  }
  if (document) {
    return (
      <>
        <Text
          style={[styles.documentTitle, align]}
          testID="information-document-title"
        >
          {document.title}
        </Text>
        <Text
          style={[styles.version, align]}
          testID="information-document-version"
        >
          {rtl ? 'الإصدار' : 'Version'} {document.version} ·{' '}
          {formatDate(document.publishedAt, locale)}
        </Text>
        <Text style={[styles.body, align]} testID="information-document-body">
          {plainText(document.body)}
        </Text>
      </>
    );
  }
  if (backendType && (documentLoading || catalogLoading)) {
    return (
      <Text style={styles.unavailable}>
        {rtl
          ? 'جارٍ تحميل الوثيقة المنشورة…'
          : 'Loading the published document…'}
      </Text>
    );
  }
  if (selected === 'MAINTENANCE' || backendType) {
    return (
      <Text accessibilityRole="alert" style={styles.unavailable}>
        {rtl
          ? 'لم ينشر الخادم نسخة حالية من هذه الوثيقة.'
          : 'The backend has not published a current version of this document.'}
      </Text>
    );
  }
  return null;
}

function ContactBody({
  rtl,
  align,
  contact,
  loading,
  error,
  onOpenSupport,
}: {
  rtl: boolean;
  align: object;
  contact?: BrandContact;
  loading: boolean;
  error: boolean;
  onOpenSupport(): void;
}) {
  if (contact) {
    return (
      <>
        <Text
          style={[styles.documentTitle, align]}
          testID="information-document-title"
        >
          {rtl ? 'تواصل معنا' : 'Contact us'}
        </Text>
        <Text
          style={[styles.version, align]}
          testID="information-contact-brand"
        >
          {contact.brandCode}
        </Text>
        <View style={styles.contactList} testID="information-contact-card">
          <Pressable
            accessibilityRole="link"
            onPress={() => void Linking.openURL(`tel:${contact.phone}`)}
            testID="information-contact-phone"
          >
            <Text style={[styles.body, align]}>
              {rtl ? 'الهاتف' : 'Phone'}
              {'\n'}
              {contact.phone}
            </Text>
          </Pressable>
          <Pressable
            accessibilityRole="link"
            onPress={() => void Linking.openURL(`mailto:${contact.email}`)}
            testID="information-contact-email"
          >
            <Text style={[styles.body, align]}>
              {rtl ? 'البريد' : 'Email'}
              {'\n'}
              {contact.email}
            </Text>
          </Pressable>
          <ContactAction
            label={rtl ? 'خرائط Google' : 'Google Maps'}
            testID="information-contact-maps"
            url={contact.googleMapsUrl}
          />
          <ContactAction
            label="Instagram"
            testID="information-contact-instagram"
            url={contact.instagramUrl}
          />
          <ContactAction
            label="TikTok"
            testID="information-contact-tiktok"
            url={contact.tiktokUrl}
          />
          <ContactAction
            label="Snapchat"
            testID="information-contact-snapchat"
            url={contact.snapchatUrl}
          />
          <Pressable
            accessibilityRole="button"
            onPress={onOpenSupport}
            style={styles.contactForm}
            testID="information-contact-form"
          >
            <Text style={styles.contactFormText}>
              {rtl ? 'نموذج التواصل' : 'Contact us form'}
            </Text>
          </Pressable>
        </View>
      </>
    );
  }
  if (loading) {
    return (
      <Text style={styles.unavailable}>
        {rtl ? 'جارٍ تحميل بيانات التواصل…' : 'Loading brand contact…'}
      </Text>
    );
  }
  return (
    <Text accessibilityRole="alert" style={styles.unavailable}>
      {error
        ? rtl
          ? 'تعذر تحميل بيانات التواصل من الخادم.'
          : 'Brand contact could not be loaded from the backend.'
        : rtl
          ? 'لم ينشر الخادم بيانات تواصل لهذه العلامة.'
          : 'The backend has not published contact destinations for this brand.'}
    </Text>
  );
}

function ContactAction({
  label,
  testID,
  url,
}: {
  label: string;
  testID: string;
  url: string;
}) {
  return (
    <Pressable
      accessibilityRole="link"
      onPress={() => void Linking.openURL(url)}
      style={styles.contactAction}
      testID={testID}
    >
      <Text style={styles.contactActionText}>{label}</Text>
    </Pressable>
  );
}

function tabLabel(type: DocumentType, rtl: boolean) {
  const en: Record<DocumentType, string> = {
    COOKIE_POLICY: 'Cookies',
    DELIVERY_POLICY: 'Delivery',
    LOYALTY_PROGRAM: 'Loyalty',
    CONTACT: 'Contact us',
    TERMS_AND_CONDITIONS: 'Terms',
    REFUND_POLICY: 'Cancellation & refunds',
    PRIVACY_POLICY: 'Privacy',
    MAINTENANCE: 'Maintenance',
  };
  const ar: Record<DocumentType, string> = {
    COOKIE_POLICY: 'ملفات الإرتباط',
    DELIVERY_POLICY: 'سياسة التوصيل',
    LOYALTY_PROGRAM: 'برنامج ولاء',
    CONTACT: 'تواصل معنا',
    TERMS_AND_CONDITIONS: 'شروط الاستخدام',
    REFUND_POLICY: 'الإلغاء والإسترداد',
    PRIVACY_POLICY: 'الخصوصية',
    MAINTENANCE: 'الصيانة',
  };
  return (rtl ? ar : en)[type];
}

function formatDate(value: string, locale: 'ar' | 'en') {
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(locale === 'ar' ? 'ar-SA' : 'en-GB', {
        dateStyle: 'medium',
        timeZone: 'Asia/Riyadh',
      }).format(date);
}

function plainText(value: string) {
  return value
    .replace(/<\/(h[1-6]|p|li|div|ul|ol)>/giu, '\n')
    .replace(/<br\s*\/?>/giu, '\n')
    .replace(/<[^>]+>/gu, '')
    .replace(/&nbsp;/giu, ' ')
    .replace(/&amp;/giu, '&')
    .replace(/&lt;/giu, '<')
    .replace(/&gt;/giu, '>')
    .replace(/\n{3,}/gu, '\n\n')
    .trim();
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;
const fixedPhysicalRow = {
  direction: 'ltr' as const,
  flexDirection: 'row' as const,
};

const styles = StyleSheet.create({
  page: { padding: 16, paddingBottom: 35 },
  header: {
    height: 115,
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  headerEnglish: { flexDirection: 'row-reverse' },
  cart: { width: 60, height: 60 },
  title: { color: '#08764F', fontSize: 29 },
  back: { width: 54, height: 54 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  panel: {
    padding: 16,
    borderRadius: 32,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  tabs: { gap: 11 },
  tabRow: { ...fixedPhysicalRow, gap: 11 },
  tab: {
    flex: 1,
    minHeight: 125,
    padding: 7,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  activeTab: { backgroundColor: '#FFD45B' },
  tabIcon: { width: 72, height: 72, resizeMode: 'contain' },
  tabText: { color: '#FF6554', fontSize: 13, textAlign: 'center' },
  document: {
    minHeight: 530,
    marginTop: 17,
    padding: 22,
    borderRadius: 29,
    backgroundColor: '#EAF2ED',
    ...shadow,
  },
  documentRtl: { direction: 'ltr', alignItems: 'stretch' },
  documentTitle: { color: '#FF6554', fontSize: 29 },
  version: { color: '#8E453D', fontSize: 14, marginVertical: 8 },
  body: { color: '#08764F', fontSize: 18, lineHeight: 29 },
  rtlText: {
    width: '100%',
    alignSelf: 'stretch',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  ltrText: {
    width: '100%',
    alignSelf: 'stretch',
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  unavailable: {
    color: '#8E453D',
    fontSize: 19,
    lineHeight: 29,
    textAlign: 'center',
    marginTop: 80,
  },
  contactList: { gap: 14, marginTop: 8 },
  contactAction: {
    minHeight: 48,
    borderRadius: 16,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 16,
  },
  contactActionText: { color: '#F7F2E8', fontSize: 17 },
  contactForm: {
    minHeight: 48,
    borderRadius: 16,
    backgroundColor: '#FF6554',
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 16,
  },
  contactFormText: { color: '#F7F2E8', fontSize: 17 },
});
