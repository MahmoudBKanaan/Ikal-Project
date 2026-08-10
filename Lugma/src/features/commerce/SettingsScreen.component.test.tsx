import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { setLocale } from '@/shared/i18n';
import { SettingsScreen } from './SettingsScreen';

const mockMutate=jest.fn();
jest.mock('expo-router',()=>({router:{back:jest.fn(),push:jest.fn(),replace:jest.fn()},useLocalSearchParams:()=>({orderId:'order'})}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en',setLocale:jest.fn(async()=>false)}));
jest.mock('@/features/catalog/use-catalog',()=>({useCatalog:()=>({data:{items:[{item:{brandId:'brand'}}]}})}));
jest.mock('@tanstack/react-query',()=>({useMutation:()=>({mutate:mockMutate,isPending:false,isError:false})}));

describe('SettingsScreen',()=>{
  it('changes language and opens a backend complaint form',async()=>{
    const screen=render(<SettingsScreen/>);
    expect(screen.getByText(/tokenized saved cards/)).toBeTruthy();
    fireEvent.press(screen.getByTestId('language-ar'));
    expect(setLocale).toHaveBeenCalledWith('ar');
    fireEvent.press(screen.getByTestId('open-support'));
    fireEvent.changeText(screen.getByTestId('complaint-subject'),'Late delivery');
    fireEvent.changeText(screen.getByTestId('complaint-description'),'The order arrived late');
    fireEvent.press(screen.getByTestId('submit-complaint'));
    expect(mockMutate).toHaveBeenCalledTimes(1);
  });
});
