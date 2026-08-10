import type { PropsWithChildren } from 'react';
import type { ImageSourcePropType } from 'react-native';
import { ImageBackground, StyleSheet, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

export function ScreenBackground({ source, mirror = false, children }: PropsWithChildren<{ source: ImageSourcePropType; mirror?: boolean }>) {
  return <View style={styles.root}><ImageBackground source={source} resizeMode="cover" style={styles.background} imageStyle={mirror ? [styles.image, styles.mirrored] : styles.image}><SafeAreaView style={styles.safe}>{children}</SafeAreaView></ImageBackground></View>;
}
const styles = StyleSheet.create({ root: { flex: 1, backgroundColor: '#FFFDF8' }, background: { flex: 1 }, image: { width: '100%', height: '100%' }, mirrored: { transform: [{ scaleX: -1 }] }, safe: { flex: 1 } });
