import { useMutation } from '@tanstack/react-query';
import * as DocumentPicker from 'expo-document-picker';
import { useState } from 'react';
import {
  Image,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { useCatalog } from '@/features/catalog/use-catalog';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';
import { sendComplaint, type CreateComplaintInput } from './commerce-api';
import {
  resetSupportDraft,
  updateSupportDraft,
  useSupportDraft,
} from './support-draft-store';

const categories: CreateComplaintInput['category'][] = [
  'DELIVERY',
  'FOOD_QUALITY',
  'ORDER_ACCURACY',
  'SERVICE',
  'PAYMENT',
  'REFUND',
  'OTHER',
];
const categoryLabels: Record<
  CreateComplaintInput['category'],
  { ar: string; en: string }
> = {
  DELIVERY: { ar: 'التوصيل', en: 'Delivery' },
  FOOD_QUALITY: { ar: 'جودة الطعام', en: 'Food quality' },
  ORDER_ACCURACY: { ar: 'دقة الطلب', en: 'Order accuracy' },
  SERVICE: { ar: 'الخدمة', en: 'Service' },
  PAYMENT: { ar: 'الدفع', en: 'Payment' },
  REFUND: { ar: 'استرداد المبلغ', en: 'Refund' },
  OTHER: { ar: 'مشكلة أخرى', en: 'Other' },
};

export function SupportModal({
  visible,
  orderId,
  rtl,
  onClose,
}: {
  visible: boolean;
  orderId?: string;
  rtl: boolean;
  onClose(): void;
}) {
  const { isOnline } = useConnectivity();
  const catalog = useCatalog();
  const brandId = catalog.data?.items?.find((value) => value.item.brandId)?.item
    .brandId;
  const { categoryIndex, subject, description, attachments } =
    useSupportDraft();
  const [categoryOpen, setCategoryOpen] = useState(false);
  const [attachmentError, setAttachmentError] = useState<string>();
  const [sent, setSent] = useState(false);
  const submit = useMutation({
    mutationFn: () =>
      sendComplaint(
        {
          brandId: brandId!,
          orderId,
          category: categories[categoryIndex] ?? 'OTHER',
          subject: subject.trim(),
          description: description.trim(),
        },
        attachments,
      ),
    onSuccess: () => {
      setSent(true);
      resetSupportDraft();
      setAttachmentError(undefined);
    },
  });
  const valid = Boolean(brandId && subject.trim() && description.trim());
  const selectedCategory = categories[categoryIndex] ?? 'OTHER';
  const pickAttachments = async () => {
    setAttachmentError(undefined);
    const result = await DocumentPicker.getDocumentAsync({
      type: ['image/jpeg', 'image/png', 'image/webp', 'application/pdf'],
      multiple: true,
      copyToCacheDirectory: true,
    });
    if (result.canceled) return;
    const remaining = 3 - attachments.length;
    if (result.assets.length > remaining) {
      setAttachmentError(
        rtl ? 'يمكن إرفاق 3 ملفات كحد أقصى.' : 'You can attach up to 3 files.',
      );
      return;
    }
    const invalid = result.assets.find(
      (asset) => !asset.size || asset.size > 10 * 1024 * 1024,
    );
    if (invalid) {
      setAttachmentError(
        rtl
          ? 'يجب ألا يتجاوز حجم كل ملف 10 ميجابايت.'
          : 'Each file must be 10 MB or smaller.',
      );
      return;
    }
    updateSupportDraft({
      attachments: [
        ...attachments,
        ...result.assets.map((asset) => ({
          uri: asset.uri,
          name: asset.name,
          mimeType: asset.mimeType,
          size: asset.size,
        })),
      ],
    });
    setSent(false);
  };
  const removeAttachment = (index: number) => {
    updateSupportDraft({
      attachments: attachments.filter((_, itemIndex) => itemIndex !== index),
    });
    setAttachmentError(undefined);
    setSent(false);
  };
  const close = () => {
    setCategoryOpen(false);
    onClose();
  };
  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      hardwareAccelerated
      statusBarTranslucent
      navigationBarTranslucent
      onRequestClose={close}
    >
      <View style={styles.modalShade}>
        <Pressable
          accessibilityLabel={
            rtl ? 'إغلاق نموذج التواصل' : 'Close contact form'
          }
          accessibilityRole="button"
          onPress={close}
          style={StyleSheet.absoluteFill}
          testID="support-modal-backdrop"
        />
        <ScrollView
          testID="support-modal-card"
          style={styles.modalScroller}
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={[styles.modalCard, rtl && styles.rtlPage]}
        >
          <Pressable
            accessibilityLabel={rtl ? 'إغلاق' : 'Close'}
            onPress={close}
            style={[styles.closeButton, rtl && styles.closeButtonRtl]}
            testID="support-modal-close"
          >
            <Text style={styles.close}>×</Text>
          </Pressable>
          <Text style={styles.modalTitle}>
            {rtl ? 'إرسال رسالة' : 'Send a message'}
          </Text>
          <Pressable
            testID="complaint-category"
            accessibilityRole="button"
            accessibilityState={{ expanded: categoryOpen }}
            onPress={() => setCategoryOpen((value) => !value)}
            style={[
              styles.field,
              !rtl && styles.englishPhysicalReverse,
              rtl && styles.rowRtl,
            ]}
          >
            <Text style={[styles.fieldText, rtl && styles.rtlText]}>
              {rtl ? 'المشكلة: ' : 'Category: '}
              {categoryLabels[selectedCategory][rtl ? 'ar' : 'en']}
            </Text>
            <Chevron open={categoryOpen} />
          </Pressable>
          {categoryOpen ? (
            <View
              testID="complaint-category-list"
              accessibilityRole="menu"
              style={styles.categoryMenu}
            >
              {categories.map((category, index) => (
                <Pressable
                  key={category}
                  testID={`complaint-category-${category}`}
                  accessibilityRole="menuitem"
                  onPress={() => {
                    updateSupportDraft({ categoryIndex: index });
                    setCategoryOpen(false);
                    setSent(false);
                  }}
                  style={[
                    styles.categoryOption,
                    !rtl && styles.englishPhysicalReverse,
                    rtl && styles.rowRtl,
                    category === selectedCategory &&
                      styles.categoryOptionSelected,
                  ]}
                >
                  <Text
                    style={[styles.categoryOptionText, rtl && styles.rtlText]}
                  >
                    {categoryLabels[category][rtl ? 'ar' : 'en']}
                  </Text>
                  {category === selectedCategory ? (
                    <Text style={styles.categoryCheck}>✓</Text>
                  ) : null}
                </Pressable>
              ))}
            </View>
          ) : null}
          <TextInput
            testID="complaint-subject"
            value={subject}
            onChangeText={(value) => {
              updateSupportDraft({ subject: value });
              setSent(false);
            }}
            maxLength={255}
            placeholder={rtl ? 'الموضوع' : 'Subject'}
            placeholderTextColor="#08764F"
            style={[
              styles.field,
              styles.input,
              {
                fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                textAlign: rtl ? 'right' : 'left',
              },
            ]}
          />
          <TextInput
            testID="complaint-description"
            multiline
            value={description}
            onChangeText={(value) => {
              updateSupportDraft({ description: value });
              setSent(false);
            }}
            maxLength={4000}
            placeholder={
              rtl ? 'اكتب وصف المشكلة هنا' : 'Describe the issue here'
            }
            placeholderTextColor="#08764F"
            style={[
              styles.description,
              {
                fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                textAlign: rtl ? 'right' : 'left',
              },
            ]}
          />
          <Pressable
            testID="pick-complaint-attachments"
            accessibilityRole="button"
            disabled={submit.isPending || attachments.length >= 3}
            onPress={() => void pickAttachments()}
            style={[
              styles.attachment,
              !rtl && styles.englishPhysicalReverse,
              rtl && styles.rowRtl,
              (submit.isPending || attachments.length >= 3) && styles.disabled,
            ]}
          >
            <Image
              source={catalogAssets.settings.upload}
              style={styles.upload}
            />
            <Text style={[styles.attachmentText, rtl && styles.rtlText]}>
              {rtl
                ? `إرفاق صور أو PDF (${attachments.length}/3)`
                : `Attach images or PDF (${attachments.length}/3)`}
            </Text>
          </Pressable>
          {attachments.map((attachment, index) => (
            <View
              key={`${attachment.uri}-${index}`}
              testID={`complaint-attachment-${index}`}
              style={[
                styles.attachmentRow,
                !rtl && styles.englishPhysicalReverse,
                rtl && styles.rowRtl,
              ]}
            >
              <View style={styles.attachmentMeta}>
                <Text
                  numberOfLines={1}
                  style={[styles.attachmentName, rtl && styles.rtlText]}
                >
                  {attachment.name}
                </Text>
                <Text style={[styles.attachmentSize, rtl && styles.rtlText]}>
                  {attachment.size
                    ? `${(attachment.size / 1024 / 1024).toFixed(1)} MB`
                    : ''}
                </Text>
              </View>
              <Pressable
                testID={`remove-complaint-attachment-${index}`}
                accessibilityLabel={
                  rtl ? `حذف ${attachment.name}` : `Remove ${attachment.name}`
                }
                disabled={submit.isPending}
                onPress={() => removeAttachment(index)}
                style={styles.removeAttachment}
              >
                <Text style={styles.removeAttachmentText}>×</Text>
              </Pressable>
            </View>
          ))}
          {attachmentError ? (
            <Text accessibilityRole="alert" style={styles.error}>
              {attachmentError}
            </Text>
          ) : null}
          {!brandId ? (
            <Text accessibilityRole="alert" style={styles.error}>
              {rtl
                ? 'لم ينشر الكتالوج معرف العلامة بعد.'
                : 'The catalog has not published the brand ID.'}
            </Text>
          ) : null}
          {submit.isError ? (
            <Text accessibilityRole="alert" style={styles.error}>
              {rtl
                ? 'تعذر إرسال الرسالة أو أحد المرفقات. حاول مرة أخرى.'
                : 'The message or an attachment could not be sent. Please try again.'}
            </Text>
          ) : null}
          {sent ? (
            <Text accessibilityRole="alert" style={styles.success}>
              {rtl ? 'تم إرسال الرسالة بنجاح' : 'Message sent successfully'}
            </Text>
          ) : null}
          <Pressable
            testID="submit-complaint"
            disabled={!isOnline || !valid || submit.isPending}
            onPress={() => submit.mutate()}
            style={[
              styles.send,
              !rtl && styles.englishPhysicalReverse,
              rtl && styles.rowRtl,
              (!isOnline || !valid || submit.isPending) && styles.disabled,
            ]}
          >
            <Image
              testID="support-send-icon"
              source={catalogAssets.settings.send}
              style={[styles.sendIcon, !rtl && styles.sendIconEnglish]}
            />
            <Text style={styles.sendText}>
              {rtl ? 'أرسل الرسالة' : 'Send message'}
            </Text>
          </Pressable>
        </ScrollView>
      </View>
    </Modal>
  );
}

function Chevron({ open }: { open: boolean }) {
  return (
    <View
      testID="complaint-category-arrow"
      style={[styles.chevronBox, open && styles.chevronBoxOpen]}
    >
      <View style={[styles.chevronStroke, styles.chevronLeft]} />
      <View style={[styles.chevronStroke, styles.chevronRight]} />
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;

const styles = StyleSheet.create({
  rtlPage: { direction: 'rtl' },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  rowRtl: { flexDirection: 'row-reverse', direction: 'ltr' },
  englishPhysicalReverse: {
    flexDirection: 'row-reverse',
    direction: 'ltr',
  },
  disabled: { opacity: 0.5 },
  modalShade: {
    flex: 1,
    backgroundColor: 'rgba(10,35,25,.38)',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  modalScroller: { width: '100%', maxWidth: 440, maxHeight: '92%' },
  modalCard: {
    width: '100%',
    padding: 18,
    borderRadius: 32,
    backgroundColor: '#E4EEE8',
    position: 'relative',
    ...shadow,
  },
  closeButton: { alignSelf: 'flex-end' },
  closeButtonRtl: { alignSelf: 'flex-end' },
  close: { color: '#08764F', fontSize: 32 },
  modalTitle: {
    color: '#FF6554',
    fontSize: 31,
    textAlign: 'center',
    marginBottom: 15,
  },
  field: {
    minHeight: 60,
    marginBottom: 11,
    paddingHorizontal: 18,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  fieldText: { flex: 1, color: '#08764F', fontSize: 18 },
  chevronBox: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#DCE9E2',
    alignItems: 'center',
    justifyContent: 'center',
    position: 'relative',
  },
  chevronBoxOpen: { transform: [{ rotate: '180deg' }] },
  chevronStroke: {
    position: 'absolute',
    top: 16,
    width: 12,
    height: 3,
    borderRadius: 2,
    backgroundColor: '#08764F',
  },
  chevronLeft: { left: 7, transform: [{ rotate: '45deg' }] },
  chevronRight: { right: 7, transform: [{ rotate: '-45deg' }] },
  categoryMenu: {
    position: 'absolute',
    top: 153,
    left: 18,
    right: 18,
    zIndex: 50,
    padding: 7,
    borderRadius: 24,
    backgroundColor: '#F3F7F4',
    ...shadow,
    elevation: 30,
  },
  categoryOption: {
    minHeight: 43,
    paddingHorizontal: 14,
    borderRadius: 18,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  categoryOptionSelected: { backgroundColor: '#DCE9E2' },
  categoryOptionText: { flex: 1, color: '#08764F', fontSize: 17 },
  categoryCheck: { color: '#08764F', fontSize: 20 },
  input: { color: '#08764F', fontSize: 18 },
  description: {
    minHeight: 150,
    marginBottom: 12,
    padding: 18,
    borderRadius: 27,
    backgroundColor: '#EAF2ED',
    color: '#08764F',
    fontSize: 18,
    textAlignVertical: 'top',
    ...shadow,
  },
  attachment: {
    minHeight: 58,
    padding: 10,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  upload: { width: 38, height: 38 },
  attachmentText: {
    flex: 1,
    color: '#08764F',
    fontSize: 14,
    textAlign: 'center',
  },
  attachmentRow: {
    minHeight: 48,
    marginTop: 8,
    paddingHorizontal: 12,
    borderRadius: 20,
    backgroundColor: '#F3F7F4',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  attachmentMeta: { flex: 1 },
  attachmentName: { color: '#08764F', fontSize: 14 },
  attachmentSize: { color: '#6A8175', fontSize: 12 },
  removeAttachment: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#FFD9D3',
    alignItems: 'center',
    justifyContent: 'center',
  },
  removeAttachmentText: { color: '#B32727', fontSize: 25, lineHeight: 28 },
  send: {
    minHeight: 66,
    marginTop: 13,
    borderRadius: 30,
    backgroundColor: '#08764F',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 14,
    ...shadow,
  },
  sendIcon: { width: 47, height: 47 },
  sendIconEnglish: { transform: [{ scaleX: -1 }] },
  sendText: { color: 'white', fontSize: 25 },
  error: { color: '#B32727', fontSize: 14, textAlign: 'center', marginTop: 8 },
  success: {
    color: '#08764F',
    fontSize: 15,
    textAlign: 'center',
    marginTop: 8,
  },
});
