import { describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { LegalScreen } from './LegalScreen';

jest.mock('expo-router',()=>({router:{back:jest.fn(),push:jest.fn()},useLocalSearchParams:()=>({type:'PRIVACY_POLICY'})}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@tanstack/react-query',()=>({useQuery:()=>({data:{type:'PRIVACY_POLICY',version:'2.0',title:'Published privacy policy',body:'Backend-owned legal text.',publishedAt:'2026-08-01T00:00:00Z'},isLoading:false,isError:false})}));

describe('LegalScreen',()=>{it('renders the currently published backend legal version',()=>{const screen=render(<LegalScreen/>);expect(screen.getByText('Published privacy policy')).toBeTruthy();expect(screen.getByText('Backend-owned legal text.')).toBeTruthy();expect(screen.getByText(/Version 2.0/)).toBeTruthy();});});
