import { useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { useMemo, useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadOrder, loadOrderHistory, type CustomerOrderSummary } from './commerce-api';

type Filter = 'ALL' | 'COMPLETED' | 'CURRENT' | 'CANCELLED';
const currentStatuses = new Set(['DRAFT','PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY','OUT_FOR_DELIVERY']);
const cancelledStatuses = new Set(['CANCELLED','REFUND_REQUESTED','REFUNDED']);

export function OrderHistoryScreen() {
  const locale = getLocale(); const rtl = locale === 'ar';
  const [filter,setFilter] = useState<Filter>('ALL'); const [search,setSearch] = useState(''); const [notice,setNotice] = useState<string>();
  const orders = useQuery({ queryKey:['mobile','customer','orders','history'], queryFn:()=>loadOrderHistory(), retry:false });
  const visible = useMemo(() => (orders.data?.content ?? []).filter(order => {
    const matchesFilter = filter === 'ALL' || (filter === 'COMPLETED' ? order.status === 'COMPLETED' : filter === 'CURRENT' ? currentStatuses.has(order.status) : cancelledStatuses.has(order.status));
    return matchesFilter && (!search.trim() || order.id.toLowerCase().includes(search.trim().toLowerCase()));
  }),[filter,orders.data?.content,search]);

  const openRating = async (order: CustomerOrderSummary) => {
    if (order.status !== 'COMPLETED') { setNotice(rtl ? 'يمكن تقييم الطلبات المكتملة فقط.' : 'Only completed orders can be rated.'); return; }
    try { const detail = await loadOrder(order.id); const item = detail.items[0]; if (!item) throw new Error('no item'); router.push({ pathname:'/menu/items/[id]/reviews', params:{ id:item.menuItemId, orderId:order.id } } as never); }
    catch { setNotice(rtl ? 'لم ينشر الخادم صنفاً مؤهلاً للتقييم في هذا الطلب.' : 'The backend did not publish an eligible item for this order.'); }
  };

  return <ScreenBackground source={catalogAssets.historyBackground}><View style={styles.root}><ScrollView bounces={false} contentContainerStyle={styles.page}>
    <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart}/><Text style={styles.title}>{rtl?'طلباتي':'My orders'}</Text><Pressable onPress={()=>router.back()}><Image source={catalogAssets.back} style={styles.back}/></Pressable></View>
    <View style={styles.search}><Image source={catalogAssets.history.search} style={styles.searchIcon}/><TextInput testID="order-search" value={search} onChangeText={setSearch} placeholder={rtl?'ابحث عن طلب قديم':'Search by order ID'} placeholderTextColor="#08764F" style={[styles.searchInput,{fontFamily:rtl?'SadaRegular':'GirlsMarks',textAlign:rtl?'right':'left'}]}/></View>
    <View style={styles.filters}>{(['ALL','COMPLETED','CURRENT','CANCELLED'] as Filter[]).map((value,index)=><Pressable key={value} testID={`orders-${value.toLowerCase()}`} onPress={()=>setFilter(value)} style={[styles.filter,filter===value&&styles.filterActive]}>{index===0?<Image source={catalogAssets.history.all} style={styles.filterIcon}/>:<View style={[styles.dot,{backgroundColor:index===1?'#07913D':index===2?'#FFC31A':'#FF654D'}]}/>}<Text style={styles.filterText}>{labelFilter(value,rtl)}</Text></Pressable>)}</View>
    {orders.isLoading?<State text={rtl?'جارٍ تحميل الطلبات…':'Loading orders…'}/>:null}
    {orders.isError?<State error text={rtl?'تعذر تحميل طلباتك من الخادم.':'Your orders could not be loaded from the backend.'}/>:null}
    {!orders.isLoading&&!orders.isError&&!visible.length?<State text={rtl?'لا توجد طلبات مطابقة.':'No matching orders.'}/>:null}
    {visible.map((order,index)=><View key={order.id} style={styles.orderCard}>
      <View style={styles.orderTop}><View style={styles.orderCopy}><Text style={styles.date}>{rtl?'التاريخ: ':'Date: '}{formatDate(order.placedAt,locale)}</Text><Text style={styles.status}>{statusLabel(order.status,rtl)}</Text><Text style={styles.meta}>{order.id} · {order.grandTotal} {order.currency}</Text></View><Image source={catalogAssets.items[index%catalogAssets.items.length]} style={styles.food}/></View>
      <View style={styles.actions}>
        <Pressable accessibilityLabel={rtl?'الإيصال':'Receipt'} onPress={()=>router.push(`/orders/${order.id}`)} style={styles.action}><Image source={catalogAssets.history.receipt} style={styles.actionIcon}/></Pressable>
        <Pressable accessibilityLabel={rtl?'الدعم':'Support'} onPress={()=>router.push({pathname:'/support',params:{orderId:order.id}} as never)} style={styles.action}><Image source={catalogAssets.history.support} style={styles.actionIcon}/></Pressable>
        <Pressable accessibilityLabel={rtl?'التقييم':'Rate'} onPress={()=>void openRating(order)} style={styles.action}><Image source={catalogAssets.history.rating} style={styles.actionIcon}/></Pressable>
        <View accessibilityState={{disabled:true}} style={[styles.action,styles.disabled]}><Image source={catalogAssets.history.reorder} style={styles.actionIcon}/></View>
      </View>
      <Text style={styles.reorderNote}>{rtl?'إعادة الطلب معطلة حتى ينشر الخادم عرض سعر إعادة الطلب.':'Reorder is disabled until the backend publishes a reorder quote.'}</Text>
    </View>)}
    {notice?<Text accessibilityRole="alert" style={styles.notice}>{notice}</Text>:null}
  </ScrollView><CommerceBottomNav active="orders"/></View></ScreenBackground>;
}

function labelFilter(value:Filter,rtl:boolean){const en={ALL:'All',COMPLETED:'Completed',CURRENT:'Current',CANCELLED:'Cancelled'};const ar={ALL:'كل الطلبات',COMPLETED:'المكتملة',CURRENT:'الجارية',CANCELLED:'الملغاة'};return (rtl?ar:en)[value];}
function statusLabel(value:string,rtl:boolean){const ar:Record<string,string>={PLACED:'تم إنشاء الطلب',ACCEPTED:'تم تأكيد الطلب',SENT_TO_KITCHEN:'أرسل للمطبخ',PREPARING:'جاري التحضير',READY:'جاهز',OUT_FOR_DELIVERY:'خرج للتوصيل',COMPLETED:'تم توصيل الطلب',CANCELLED:'ملغي',REFUND_REQUESTED:'طلب استرداد',REFUNDED:'تم الاسترداد'};return rtl?(ar[value]??value):value.replaceAll('_',' ').toLowerCase();}
function formatDate(value:string|undefined,locale:'ar'|'en'){if(!value)return '—';const date=new Date(value);return Number.isNaN(date.valueOf())?value:new Intl.DateTimeFormat(locale==='ar'?'ar-SA':'en-GB',{dateStyle:'medium',timeStyle:'short',timeZone:'Asia/Riyadh'}).format(date);}
function State({text,error}:{text:string;error?:boolean}){return <View style={styles.state}><Text accessibilityRole={error?'alert':undefined} style={[styles.stateText,error&&styles.error]}>{text}</Text></View>}
const shadow={shadowColor:'#18251E',shadowOffset:{width:0,height:5},shadowOpacity:.27,shadowRadius:7,elevation:7} as const;
const styles=StyleSheet.create({root:{flex:1},page:{padding:16,paddingBottom:35},header:{height:112,flexDirection:'row',alignItems:'center',justifyContent:'space-between'},cart:{width:60,height:60},title:{color:'#08764F',fontSize:30},back:{width:54,height:54},search:{minHeight:68,paddingHorizontal:16,borderRadius:30,backgroundColor:'#E4EEE8',flexDirection:'row',alignItems:'center',gap:12,...shadow},searchIcon:{width:48,height:48},searchInput:{flex:1,color:'#08764F',fontSize:20},filters:{marginVertical:14,flexDirection:'row',gap:8},filter:{flex:1,minHeight:49,paddingHorizontal:6,borderRadius:22,backgroundColor:'#E4EEE8',flexDirection:'row',alignItems:'center',justifyContent:'center',gap:5,...shadow},filterActive:{backgroundColor:'#FFD45B'},filterIcon:{width:32,height:32},dot:{width:22,height:22,borderRadius:11},filterText:{color:'#08764F',fontSize:14,textAlign:'center'},orderCard:{marginBottom:17,padding:16,borderRadius:31,backgroundColor:'#E4EEE8',...shadow},orderTop:{flexDirection:'row',gap:13},orderCopy:{flex:1,justifyContent:'center'},date:{color:'#08764F',fontSize:16,textAlign:'center'},status:{color:'#FF6554',fontSize:28,textAlign:'center',marginVertical:12},meta:{color:'#FF6554',fontSize:20,textAlign:'center'},food:{width:145,height:145,borderRadius:24},actions:{marginTop:14,flexDirection:'row',gap:11},action:{flex:1,height:76,borderRadius:22,backgroundColor:'#EAF2ED',alignItems:'center',justifyContent:'center',...shadow},actionIcon:{width:58,height:58,resizeMode:'contain'},disabled:{opacity:.45},reorderNote:{color:'#8E453D',fontSize:13,textAlign:'center',marginTop:10},notice:{color:'#8E453D',fontSize:15,textAlign:'center',padding:10},state:{padding:25,borderRadius:28,backgroundColor:'#E4EEE8',...shadow},stateText:{color:'#08764F',fontSize:20,textAlign:'center'},error:{color:'#B32727'}});
