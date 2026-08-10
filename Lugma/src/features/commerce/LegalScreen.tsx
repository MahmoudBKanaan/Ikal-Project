import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadLegalDocument } from './commerce-api';

const documentTypes=['COOKIE_POLICY','DELIVERY_POLICY','LOYALTY_PROGRAM','CONTACT','TERMS_AND_CONDITIONS','REFUND_POLICY','PRIVACY_POLICY','MAINTENANCE'] as const;
type DocumentType=typeof documentTypes[number];

export function LegalScreen(){
  const params=useLocalSearchParams<{type?:string}>();const locale=getLocale();const rtl=locale==='ar';
  const initial=documentTypes.includes(params.type as DocumentType)?params.type as DocumentType:'PRIVACY_POLICY';const [selected,setSelected]=useState<DocumentType>(initial);
  const backendType=selected==='LOYALTY_PROGRAM'||selected==='CONTACT'||selected==='MAINTENANCE'?undefined:selected;
  const document=useQuery({queryKey:['mobile','public','legal',backendType,locale],queryFn:()=>loadLegalDocument(backendType!),enabled:Boolean(backendType),retry:false});
  const openTab=(type:DocumentType)=>{if(type==='CONTACT'){router.push('/support');return;}if(type==='LOYALTY_PROGRAM'){router.push('/rewards');return;}setSelected(type)};
  return <ScreenBackground source={catalogAssets.legalBackground}><ScrollView bounces={false} contentContainerStyle={styles.page}>
    <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart}/><Text style={styles.title}>{rtl?'الخصوصية و الشروط':'Privacy & terms'}</Text><Pressable onPress={()=>router.back()}><Image source={catalogAssets.back} style={styles.back}/></Pressable></View>
    <View style={styles.panel}><View style={styles.tabs}>{documentTypes.map((type,index)=><Pressable key={type} testID={`legal-${type.toLowerCase()}`} onPress={()=>openTab(type)} style={[styles.tab,selected===type&&styles.activeTab]}><Image source={catalogAssets.information[index]} style={styles.tabIcon}/><Text style={styles.tabText}>{tabLabel(type,rtl)}</Text></Pressable>)}</View>
      <View style={styles.document}>{selected==='MAINTENANCE'?<Text accessibilityRole="alert" style={styles.unavailable}>{rtl?'لا يوجد عقد محتوى مستقل للصيانة في قاعدة المعرفة أو الخادم.':'There is no standalone maintenance-content contract in the KB or backend.'}</Text>:backendType&&document.isLoading?<Text style={styles.unavailable}>{rtl?'جارٍ تحميل الوثيقة المنشورة…':'Loading the published document…'}</Text>:backendType&&document.isError?<Text accessibilityRole="alert" style={styles.unavailable}>{rtl?'لم ينشر الخادم نسخة حالية من هذه الوثيقة.':'The backend has not published a current version of this document.'}</Text>:document.data?<><Text style={styles.documentTitle}>{document.data.title}</Text><Text style={styles.version}>{rtl?'الإصدار':'Version'} {document.data.version} · {formatDate(document.data.publishedAt,locale)}</Text><Text style={styles.body}>{document.data.body}</Text></>:null}</View>
    </View>
  </ScrollView></ScreenBackground>;
}
function tabLabel(type:DocumentType,rtl:boolean){const en:Record<DocumentType,string>={COOKIE_POLICY:'Cookies',DELIVERY_POLICY:'Delivery',LOYALTY_PROGRAM:'Loyalty',CONTACT:'Contact us',TERMS_AND_CONDITIONS:'Terms',REFUND_POLICY:'Cancellation & refunds',PRIVACY_POLICY:'Privacy',MAINTENANCE:'Maintenance'};const ar:Record<DocumentType,string>={COOKIE_POLICY:'ملفات الإرتباط',DELIVERY_POLICY:'سياسة التوصيل',LOYALTY_PROGRAM:'برنامج ولاء',CONTACT:'تواصل معنا',TERMS_AND_CONDITIONS:'شروط الاستخدام',REFUND_POLICY:'الإلغاء والإسترداد',PRIVACY_POLICY:'الخصوصية',MAINTENANCE:'الصيانة'};return (rtl?ar:en)[type]}
function formatDate(value:string,locale:'ar'|'en'){const date=new Date(value);return Number.isNaN(date.valueOf())?value:new Intl.DateTimeFormat(locale==='ar'?'ar-SA':'en-GB',{dateStyle:'medium',timeZone:'Asia/Riyadh'}).format(date)}
const shadow={shadowColor:'#18251E',shadowOffset:{width:0,height:5},shadowOpacity:.27,shadowRadius:7,elevation:7} as const;
const styles=StyleSheet.create({page:{padding:16,paddingBottom:35},header:{height:115,flexDirection:'row',alignItems:'center',justifyContent:'space-between'},cart:{width:60,height:60},title:{color:'#08764F',fontSize:29},back:{width:54,height:54},panel:{padding:16,borderRadius:32,backgroundColor:'#E4EEE8',...shadow},tabs:{flexDirection:'row',flexWrap:'wrap',gap:11},tab:{width:'23%',minHeight:125,padding:7,borderRadius:24,backgroundColor:'#EAF2ED',alignItems:'center',justifyContent:'center',...shadow},activeTab:{backgroundColor:'#FFD45B'},tabIcon:{width:72,height:72,resizeMode:'contain'},tabText:{color:'#FF6554',fontSize:13,textAlign:'center'},document:{minHeight:530,marginTop:17,padding:22,borderRadius:29,backgroundColor:'#EAF2ED',...shadow},documentTitle:{color:'#FF6554',fontSize:29,textAlign:'right'},version:{color:'#8E453D',fontSize:14,textAlign:'right',marginVertical:8},body:{color:'#08764F',fontSize:18,lineHeight:29,textAlign:'right'},unavailable:{color:'#8E453D',fontSize:19,lineHeight:29,textAlign:'center',marginTop:80}});
