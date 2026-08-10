import { describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { ReviewsScreen } from './ReviewsScreen';

jest.mock('expo-router',()=>({router:{back:jest.fn()},useLocalSearchParams:()=>({id:'item'})}));
jest.mock('@/shared/i18n',()=>({getLocale:()=> 'en'}));
jest.mock('@tanstack/react-query',()=>({useQuery:()=>({data:undefined,isLoading:false}),useQueryClient:()=>({invalidateQueries:jest.fn()}),useMutation:()=>({mutate:jest.fn(),isPending:false})}));
jest.mock('@/features/catalog/use-catalog',()=>({useCatalog:()=>({data:{items:[{item:{id:'item',displayNameEn:'Server Wrap'},detail:{}}]}})}));

describe('ReviewsScreen',()=>{it('does not invent reviews and enforces verified-order submission context',()=>{const screen=render(<ReviewsScreen/>);expect(screen.getByText('The backend has not published the public rating feed yet.')).toBeTruthy();fireEvent.press(screen.getByTestId('submit-rating'));expect(screen.getByText('Ratings can only be submitted from an eligible completed order.')).toBeTruthy();});});
