import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { useCartStore } from '@/features/cart/store';
import { useCatalogContext } from '@/features/catalog/store';
import { CartScreen } from './CartScreen';

jest.mock('expo-router',()=>({router:{push:jest.fn(),back:jest.fn(),replace:jest.fn()}}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@/features/catalog/use-catalog',()=>({useCatalog:()=>({data:{items:[{item:{id:'item',displayNameEn:'Server Wrap'},detail:{prices:[{outletId:'outlet',price:'26',currency:'SAR',status:'ACTIVE'}]}}]}})}));
jest.mock('@/features/catalog/use-outlets',()=>({useOutlets:()=>({data:[{id:'outlet',nameEn:'Abha Station',nameAr:'محطة أبها',displayName:'Abha Station'}]})}));

describe('CartScreen',()=>{beforeEach(()=>{jest.clearAllMocks();useCatalogContext.setState({outletId:'outlet',favorites:[]});useCartStore.setState({outletId:'outlet',channel:'MOBILE_PICKUP',lines:[{key:'line',menuItemId:'item',quantity:2,selections:[]}],couponCode:undefined});});it('renders the reference-style cart with backend estimates and navigates to checkout',()=>{const screen=render(<CartScreen/>);expect(screen.getAllByText('52').length).toBeGreaterThan(0);expect(screen.getByText('Outlet: Abha Station')).toBeTruthy();expect(screen.getByText(/backend confirms discount/i)).toBeTruthy();fireEvent.press(screen.getByTestId('continue-checkout'));expect(router.push).toHaveBeenCalledWith('/checkout');});});
