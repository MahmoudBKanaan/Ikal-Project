import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import { CheckoutScreen } from './CheckoutScreen';

jest.mock('expo-router',()=>({router:{push:jest.fn(),back:jest.fn(),replace:jest.fn()}}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@tanstack/react-query',()=>({useQuery:()=>({data:{addresses:[{id:'address',label:'Home',city:'Abha',district:'Al Nakheel',addressLine:'Street'}],profile:{id:'customer',fullName:'Customer',phone:'0500000000'}},isLoading:false})}));
jest.mock('@/features/catalog/use-catalog',()=>({useCatalog:()=>({data:{items:[{item:{id:'item',brandId:'brand',displayNameEn:'Server Wrap'},detail:{prices:[{outletId:'outlet',salesChannelId:'channel',price:'26',currency:'SAR',status:'ACTIVE'}]}}]}})}));

describe('CheckoutScreen',()=>{beforeEach(()=>{jest.clearAllMocks();useCatalogContext.setState({outletId:'outlet',favorites:[]});useCartStore.setState({outletId:'outlet',channel:'MOBILE_DELIVERY',lines:[{key:'line',menuItemId:'item',quantity:1,selections:[]}]});});it('uses customer addresses and continues to the payment confirmation step',()=>{const screen=render(<CheckoutScreen/>);expect(screen.getByText('Home')).toBeTruthy();expect(screen.getByText(/Payment methods are disabled/)).toBeTruthy();fireEvent.press(screen.getByTestId('continue-to-payment'));expect(router.push).toHaveBeenCalledTimes(1);});});
