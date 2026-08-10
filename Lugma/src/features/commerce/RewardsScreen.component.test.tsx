import { describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { RewardsScreen } from './RewardsScreen';

jest.mock('expo-router',()=>({router:{back:jest.fn(),replace:jest.fn()}}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@tanstack/react-query',()=>({useQuery:({queryKey}:{queryKey:string[]})=>({data:undefined,isLoading:false,isError:true,error:new Error(String(queryKey[2]))})}));

describe('RewardsScreen',()=>{
  it('does not render design-only points or prices when backend contracts are missing',()=>{
    const screen=render(<RewardsScreen/>);
    expect(screen.getByText(/has not displayed the example 1,500-point balance/)).toBeTruthy();
    expect(screen.getByText(/will not use the design’s SAR 28 example/)).toBeTruthy();
    expect(screen.queryByText('1500')).toBeNull();
  });
});
