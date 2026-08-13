import { Stack, router } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import * as NativeSplashScreen from 'expo-splash-screen';
import { useFonts } from 'expo-font';
import { useEffect } from 'react';
import { StyleSheet, View } from 'react-native';
import { AppProviders } from '@/application/providers/AppProviders';
import { setAuthenticationLostHandler } from '@/shared/api/http';
import { clearPrivateQueries } from '@/shared/api/query';
import { setPrivateStateCleanup } from '@/shared/auth/private-state-cleanup';
import { useBootstrap } from './use-bootstrap';

export function RootLayout() {
  useBootstrap();
  const [fontsLoaded, fontError] = useFonts({
    GirlsMarks: require('../../../Assests/Fonts/Girls-Marks.otf'),
    SadaRegular: require('../../../Assests/Fonts/Sada-Regular.otf'),
  });

  useEffect(() => {
    setPrivateStateCleanup(clearPrivateQueries);
    setAuthenticationLostHandler(() => router.replace('/auth'));
    return () => setPrivateStateCleanup(undefined);
  }, []);
  useEffect(() => {
    if (fontsLoaded || fontError) void NativeSplashScreen.hideAsync();
    const fallback = setTimeout(() => void NativeSplashScreen.hideAsync(), 1_500);
    return () => clearTimeout(fallback);
  }, [fontError, fontsLoaded]);

  return <View style={styles.root} onLayout={() => void NativeSplashScreen.hideAsync()}>
    <AppProviders><StatusBar style="auto" /><Stack screenOptions={{ headerShown: false }} /></AppProviders>
  </View>;
}

const styles = StyleSheet.create({ root: { flex: 1 } });
