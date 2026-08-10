import { useMutation } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Image, Modal, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale, setLocale, type AppLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { createComplaint, logoutCustomer, type CreateComplaintInput } from './commerce-api';

const categories: CreateComplaintInput['category'][] = ['DELIVERY', 'FOOD_QUALITY', 'ORDER_ACCURACY', 'SERVICE', 'PAYMENT', 'REFUND', 'OTHER'];

export function SettingsScreen({ supportInitiallyOpen = false }: { supportInitiallyOpen?: boolean }) {
  const params = useLocalSearchParams<{ orderId?: string }>();
  const initialLocale = getLocale();
  const [locale, setUiLocale] = useState<AppLocale>(initialLocale);
  const rtl = locale === 'ar';
  const [supportOpen, setSupportOpen] = useState(supportInitiallyOpen);
  const [notice, setNotice] = useState<string>();
  const catalog = useCatalog();
  const brandId = catalog.data?.items.find(value => value.item.brandId)?.item.brandId;
  const logout = useMutation({ mutationFn: logoutCustomer, onSuccess: () => router.replace('/auth') });

  const changeLanguage = async (next: AppLocale) => {
    setUiLocale(next);
    const restart = await setLocale(next);
    setNotice(restart ? (next === 'ar' ? 'سيطبق اتجاه اللغة بالكامل عند إعادة فتح التطبيق.' : 'The layout direction will fully apply after reopening the app.') : undefined);
  };

  return <ScreenBackground source={catalogAssets.settingsBackground}>
    <View style={styles.root}>
      <ScrollView bounces={false} contentContainerStyle={styles.page}>
        <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart} /><Pressable testID="open-support" onPress={() => setSupportOpen(true)} style={styles.help}><Image source={catalogAssets.settings.mark} style={styles.helpIcon} /></Pressable><Text style={styles.title}>{rtl ? 'الإعدادات' : 'Settings'}</Text><Pressable onPress={() => router.back()}><Image source={catalogAssets.back} style={styles.back} /></Pressable></View>
        <View style={styles.brandArt}><Image source={catalogAssets.settings.salad} style={styles.salad} /><Image source={catalogAssets.settings.mark} style={styles.mark} /></View>

        <SettingCard icon={catalogAssets.settings.language} title={rtl ? 'اللغة' : 'Language'}>
          <Pressable testID="language-en" onPress={() => void changeLanguage('en')} style={[styles.choice, locale === 'en' && styles.selected]}><Image source={catalogAssets.settings.english} style={styles.choiceIcon} /><Text style={styles.choiceText}>English</Text></Pressable>
          <Pressable testID="language-ar" onPress={() => void changeLanguage('ar')} style={[styles.choice, locale === 'ar' && styles.selected]}><Image source={catalogAssets.settings.arabic} style={styles.choiceIcon} /><Text style={styles.choiceText}>العربية</Text></Pressable>
        </SettingCard>

        <SettingCard icon={catalogAssets.settings.notification} title={rtl ? 'الإشعارات' : 'Notifications'}>
          <View accessibilityState={{ disabled: true }} style={styles.choice}><Image source={catalogAssets.settings.notifyOff} style={styles.largeChoiceIcon} /><Text style={styles.disabledText}>{rtl ? 'تفضيلات الإشعارات غير منشورة من الخادم' : 'Notification preferences are not published by the backend'}</Text></View>
        </SettingCard>

        <SettingCard icon={catalogAssets.settings.language} title={rtl ? 'تسجيل الدخول بالبصمة' : 'Biometric unlock'}>
          <View accessibilityState={{ disabled: true }} style={styles.inlineUnavailable}><Image source={catalogAssets.settings.toggleOff} style={styles.toggle} /><Text style={styles.disabledText}>{rtl ? 'يتطلب دعماً محلياً آمناً غير مثبت حالياً' : 'Requires secure native biometric support that is not installed'}</Text></View>
        </SettingCard>

        <View style={styles.paymentPanel}><View style={styles.sectionHeading}><Image source={catalogAssets.settings.payment} style={styles.sectionIcon} /><Text style={styles.sectionTitle}>{rtl ? 'طرق الدفع المحفوظة:' : 'Saved payment methods'}</Text></View><Text accessibilityRole="alert" style={styles.unavailable}>{rtl ? 'لا ينشر الخادم الحالي بطاقات رمزية محفوظة. لن يعرض التطبيق أو يخزن أرقام بطاقات افتراضية.' : 'The current backend does not publish tokenized saved cards. The app will not display or store example card numbers.'}</Text></View>

        <View style={styles.utilityPanel}>
          <Pressable testID="legal-terms" onPress={() => router.push({ pathname: '/legal', params: { type: 'TERMS_AND_CONDITIONS' } } as never)} style={styles.utility}><Image source={catalogAssets.settings.terms} style={styles.utilityIcon} /><Text style={styles.utilityText}>{rtl ? 'الشروط' : 'Terms'}</Text></Pressable>
          <Pressable testID="legal-privacy" onPress={() => router.push({ pathname: '/legal', params: { type: 'PRIVACY_POLICY' } } as never)} style={styles.utility}><Image source={catalogAssets.settings.privacy} style={styles.utilityIcon} /><Text style={styles.utilityText}>{rtl ? 'الخصوصية' : 'Privacy'}</Text></Pressable>
          <View accessibilityState={{ disabled: true }} style={[styles.utility, styles.disabled]}><Image source={catalogAssets.settings.deleteAccount} style={styles.utilityIcon} /><Text style={styles.utilityText}>{rtl ? 'طلب حذف الحساب غير منشور' : 'Account deletion unavailable'}</Text></View>
          <Pressable testID="logout" disabled={logout.isPending} onPress={() => logout.mutate()} style={styles.utility}><Image source={catalogAssets.settings.logout} style={styles.utilityIcon} /><Text style={styles.utilityText}>{rtl ? 'تسجيل الخروج' : 'Log out'}</Text></Pressable>
        </View>
        {notice ? <Text accessibilityRole="alert" style={styles.notice}>{notice}</Text> : null}
      </ScrollView>
      <CommerceBottomNav active="profile" />
      <SupportModal visible={supportOpen} orderId={params.orderId} brandId={brandId} rtl={rtl} onClose={() => setSupportOpen(false)} />
    </View>
  </ScreenBackground>;
}

function SupportModal({ visible, orderId, brandId, rtl, onClose }: { visible: boolean; orderId?: string; brandId?: string; rtl: boolean; onClose(): void }) {
  const [categoryIndex, setCategoryIndex] = useState(0);
  const [subject, setSubject] = useState('');
  const [description, setDescription] = useState('');
  const [sent, setSent] = useState(false);
  const submit = useMutation({
    mutationFn: () => createComplaint({ brandId: brandId!, orderId, category: categories[categoryIndex] ?? 'OTHER', subject: subject.trim(), description: description.trim() }),
    onSuccess: () => { setSent(true); setSubject(''); setDescription(''); },
  });
  const valid = Boolean(brandId && subject.trim() && description.trim());
  return <Modal visible={visible} transparent animationType="fade" onRequestClose={onClose}><View style={styles.modalShade}><View style={styles.modalCard}>
    <Pressable accessibilityLabel={rtl ? 'إغلاق' : 'Close'} onPress={onClose}><Text style={styles.close}>×</Text></Pressable>
    <Text style={styles.modalTitle}>{rtl ? 'إرسال رسالة' : 'Send a message'}</Text>
    <Pressable testID="complaint-category" onPress={() => setCategoryIndex(value => (value + 1) % categories.length)} style={styles.field}><Text style={styles.fieldText}>{rtl ? 'المشكلة: ' : 'Category: '}{(categories[categoryIndex] ?? 'OTHER').replaceAll('_', ' ')}</Text><Text style={styles.chevron}>⌄</Text></Pressable>
    <TextInput testID="complaint-subject" value={subject} onChangeText={setSubject} maxLength={255} placeholder={rtl ? 'الموضوع' : 'Subject'} placeholderTextColor="#08764F" style={[styles.field, styles.input, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} />
    <TextInput testID="complaint-description" multiline value={description} onChangeText={setDescription} maxLength={4000} placeholder={rtl ? 'اكتب وصف المشكلة هنا' : 'Describe the issue here'} placeholderTextColor="#08764F" style={[styles.description, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} />
    <View accessibilityState={{ disabled: true }} style={styles.attachment}><Image source={catalogAssets.settings.upload} style={styles.upload} /><Text style={styles.attachmentText}>{rtl ? 'المرفقات تتطلب عقد رفع خاص غير منشور' : 'Attachments require an unpublished private-upload contract'}</Text></View>
    {!brandId ? <Text accessibilityRole="alert" style={styles.error}>{rtl ? 'لم ينشر الكتالوج معرف العلامة بعد.' : 'The catalog has not published the brand ID.'}</Text> : null}
    {submit.isError ? <Text accessibilityRole="alert" style={styles.error}>{rtl ? 'رفض الخادم إرسال الرسالة.' : 'The backend rejected the message.'}</Text> : null}
    {sent ? <Text accessibilityRole="alert" style={styles.success}>{rtl ? 'تم إرسال الرسالة بنجاح' : 'Message sent successfully'}</Text> : null}
    <Pressable testID="submit-complaint" disabled={!valid || submit.isPending} onPress={() => submit.mutate()} style={[styles.send, (!valid || submit.isPending) && styles.disabled]}><Image source={catalogAssets.settings.send} style={styles.sendIcon} /><Text style={styles.sendText}>{rtl ? 'أرسل الرسالة' : 'Send message'}</Text></Pressable>
  </View></View></Modal>;
}

function SettingCard({ icon, title, children }: { icon: number; title: string; children: React.ReactNode }) { return <View style={styles.settingCard}><View style={styles.sectionHeading}><Image source={icon} style={styles.sectionIcon} /><Text style={styles.sectionTitle}>{title}</Text></View><View style={styles.settingChildren}>{children}</View></View>; }

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  root:{flex:1},page:{padding:16,paddingBottom:35},header:{height:105,flexDirection:'row',alignItems:'center',gap:12},cart:{width:58,height:58},help:{width:58,height:58,borderRadius:20,backgroundColor:'#E4EEE8',alignItems:'center',justifyContent:'center',...shadow},helpIcon:{width:48,height:48},title:{flex:1,color:'#08764F',fontSize:30,textAlign:'right'},back:{width:53,height:53},brandArt:{height:120,flexDirection:'row',alignItems:'center',justifyContent:'space-around'},salad:{width:125,height:105,resizeMode:'contain'},mark:{width:105,height:90,resizeMode:'contain'},settingCard:{marginBottom:14,padding:14,borderRadius:30,backgroundColor:'#E4EEE8',...shadow},sectionHeading:{flexDirection:'row-reverse',alignItems:'center',gap:10},sectionIcon:{width:48,height:48,resizeMode:'contain'},sectionTitle:{flex:1,color:'#08764F',fontSize:25,textAlign:'right'},settingChildren:{marginTop:10,flexDirection:'row',gap:12},choice:{flex:1,minHeight:58,paddingHorizontal:12,borderRadius:25,backgroundColor:'#EAF2ED',flexDirection:'row',alignItems:'center',justifyContent:'center',gap:8,...shadow},selected:{backgroundColor:'#FFD45B'},choiceIcon:{width:43,height:43,resizeMode:'contain'},largeChoiceIcon:{width:54,height:54,resizeMode:'contain'},choiceText:{color:'#08764F',fontSize:21},disabledText:{flex:1,color:'#6A8175',fontSize:14,textAlign:'center'},inlineUnavailable:{flex:1,minHeight:58,flexDirection:'row',alignItems:'center',gap:10},toggle:{width:75,height:45,resizeMode:'contain'},paymentPanel:{marginBottom:14,padding:18,borderRadius:30,backgroundColor:'#E4EEE8',...shadow},unavailable:{color:'#8E453D',fontSize:16,lineHeight:23,textAlign:'center',padding:18},utilityPanel:{padding:14,borderRadius:30,backgroundColor:'#E4EEE8',flexDirection:'row',flexWrap:'wrap',gap:12,...shadow},utility:{width:'48%',minHeight:105,padding:8,borderRadius:24,backgroundColor:'#EAF2ED',alignItems:'center',justifyContent:'center',...shadow},utilityIcon:{width:64,height:64,resizeMode:'contain'},utilityText:{color:'#08764F',fontSize:14,textAlign:'center'},disabled:{opacity:.5},notice:{color:'#8E453D',fontSize:15,textAlign:'center',padding:10},modalShade:{flex:1,backgroundColor:'rgba(10,35,25,.38)',alignItems:'center',justifyContent:'center',padding:24},modalCard:{width:'100%',maxWidth:440,padding:18,borderRadius:32,backgroundColor:'#E4EEE8',...shadow},close:{color:'#08764F',fontSize:32},modalTitle:{color:'#FF6554',fontSize:31,textAlign:'center',marginBottom:15},field:{minHeight:60,marginBottom:11,paddingHorizontal:18,borderRadius:25,backgroundColor:'#EAF2ED',flexDirection:'row',alignItems:'center',justifyContent:'space-between',...shadow},fieldText:{color:'#08764F',fontSize:18},chevron:{color:'#08764F',fontSize:28},input:{color:'#08764F',fontSize:18},description:{minHeight:180,marginBottom:12,padding:18,borderRadius:27,backgroundColor:'#EAF2ED',color:'#08764F',fontSize:18,textAlignVertical:'top',...shadow},attachment:{minHeight:58,padding:10,borderRadius:25,backgroundColor:'#EAF2ED',flexDirection:'row',alignItems:'center',gap:10,...shadow},upload:{width:38,height:38},attachmentText:{flex:1,color:'#6A8175',fontSize:14,textAlign:'center'},send:{minHeight:66,marginTop:13,borderRadius:30,backgroundColor:'#08764F',flexDirection:'row',alignItems:'center',justifyContent:'center',gap:14,...shadow},sendIcon:{width:47,height:47},sendText:{color:'white',fontSize:25},error:{color:'#B32727',fontSize:14,textAlign:'center',marginTop:8},success:{color:'#08764F',fontSize:15,textAlign:'center',marginTop:8},
});
