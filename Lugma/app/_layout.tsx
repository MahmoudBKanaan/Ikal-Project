import 'react-native-gesture-handler';
import * as NativeSplashScreen from 'expo-splash-screen';
import { RootLayout } from '@/application/bootstrap/RootLayout';

void NativeSplashScreen.preventAutoHideAsync();

export default RootLayout;
