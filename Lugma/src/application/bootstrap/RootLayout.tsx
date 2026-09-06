import { Stack, router } from 'expo-router';
import { NavigationBar } from 'expo-navigation-bar';
import { StatusBar } from 'expo-status-bar';
import * as NativeSplashScreen from 'expo-splash-screen';
import { useFonts } from 'expo-font';
import { useEffect, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { AppProviders } from '@/application/providers/AppProviders';
import { getLocale } from '@/shared/i18n';
import { setAuthenticationLostHandler } from '@/shared/api/http';
import { clearPrivateQueries } from '@/shared/api/query';
import { setPrivateStateCleanup } from '@/shared/auth/private-state-cleanup';
import { setSessionSavedHandler } from '@/shared/auth/session-store';
import {
  installNotificationResponseHandler,
  synchronizePushNotifications,
} from '@/shared/notifications/push-notifications';
import { useBootstrap } from './use-bootstrap';

const SPLASH_FAILSAFE_MS = 2_500;

export function RootLayout() {
  const bootstrapState = useBootstrap();
  const english = getLocale() === 'en';
  const [fontsLoaded, fontError] = useFonts({
    GirlsMarks: require('../../../Assests/Fonts/Girls-Marks.otf'),
    SadaRegular: require('../../../Assests/Fonts/Sada-Regular.otf'),
  });
  const [forceShow, setForceShow] = useState(false);

  useEffect(() => {
    setPrivateStateCleanup(clearPrivateQueries);
    setAuthenticationLostHandler(() => router.replace('/auth'));
    setSessionSavedHandler(() => {
      void synchronizePushNotifications().catch(() => undefined);
    });
    const removeNotificationHandler = installNotificationResponseHandler();
    void synchronizePushNotifications().catch(() => undefined);
    return () => {
      setPrivateStateCleanup(undefined);
      setSessionSavedHandler(undefined);
      removeNotificationHandler();
    };
  }, []);
  useEffect(() => {
    const timeout = setTimeout(() => setForceShow(true), SPLASH_FAILSAFE_MS);
    return () => clearTimeout(timeout);
  }, []);
  const bootstrapReady = bootstrapState !== 'loading';
  useEffect(() => {
    if (((fontsLoaded || fontError) && bootstrapReady) || forceShow)
      void NativeSplashScreen.hideAsync();
  }, [bootstrapReady, fontsLoaded, fontError, forceShow]);

  if ((!fontsLoaded && !fontError && !forceShow) || (!bootstrapReady && !forceShow))
    return null;

  return (
    <View
      testID="app-layout-root"
      style={[styles.root, english && styles.rootLtr]}
    >
      <NavigationBar hidden />
      <AppProviders>
        <StatusBar style="auto" />
        <Stack screenOptions={{ headerShown: false }} />
      </AppProviders>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  rootLtr: { direction: 'ltr' },
});
