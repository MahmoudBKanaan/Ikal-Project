import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import { ItemDetailScreen } from './ItemDetailScreen';

jest.mock('expo-router',()=>({router:{push:jest.fn(),back:jest.fn(),replace:jest.fn()},useLocalSearchParams:()=>({id:'item'})}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@/features/catalog/use-catalog',()=>({useCatalog:()=>({data:{outletIds:['outlet'],categories:[],items:[{item:{id:'item',brandId:'brand',displayNameEn:'Server Wrap',estimatedPrepMinutes:12},detail:{prices:[{outletId:'outlet',salesChannelId:'channel',price:'26',currency:'SAR',status:'ACTIVE'}],specifications:[{id:'bread',nameEn:'Bread',required:true}],specificationOptions:[{id:'white',specificationId:'bread',nameEn:'White'}],modifierGroups:[],modifiers:[]}}]},isLoading:false,isError:false,refetch:jest.fn()})}));

describe('ItemDetailScreen',()=>{
  beforeEach(()=>{jest.clearAllMocks();useCatalogContext.setState({outletId:'outlet',favorites:[]});useCartStore.setState({outletId:'outlet',channel:'MOBILE_PICKUP',lines:[]});});
  it('requires server-published choices and stores only cart inputs',()=>{const screen=render(<ItemDetailScreen/>);expect(screen.getByText('Server Wrap')).toBeTruthy();expect(screen.getByTestId('add-item-to-cart').props.accessibilityState?.disabled??screen.getByTestId('add-item-to-cart').props.disabled).toBeTruthy();fireEvent.press(screen.getByText('White'));fireEvent.press(screen.getByTestId('add-item-to-cart'));expect(useCartStore.getState().lines[0]?.selections[0]?.optionIds).toEqual(['white']);expect(router.push).toHaveBeenCalledWith('/cart');});
});
