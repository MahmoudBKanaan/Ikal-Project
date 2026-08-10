import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { router } from 'expo-router';
import { OrderHistoryScreen } from './OrderHistoryScreen';

jest.mock('expo-router',()=>({router:{back:jest.fn(),push:jest.fn(),replace:jest.fn()}}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@tanstack/react-query',()=>({useQuery:()=>({data:{content:[
  {id:'LQ-COMPLETE',status:'COMPLETED',grandTotal:'35.00',currency:'SAR',placedAt:'2024-05-18T10:12:00Z'},
  {id:'LQ-CURRENT',status:'PREPARING',grandTotal:'50.00',currency:'SAR',placedAt:'2024-05-19T10:12:00Z'},
]},isLoading:false,isError:false})}));

describe('OrderHistoryScreen',()=>{
  it('filters live order history and connects receipt navigation',()=>{
    const screen=render(<OrderHistoryScreen/>);
    expect(screen.getByText(/LQ-COMPLETE/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('orders-current'));
    expect(screen.queryByText(/LQ-COMPLETE/)).toBeNull();
    expect(screen.getByText(/LQ-CURRENT/)).toBeTruthy();
    fireEvent.press(screen.getByLabelText('Receipt'));
    expect(router.push).toHaveBeenCalledWith('/orders/LQ-CURRENT');
  });
});
