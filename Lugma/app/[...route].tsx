import { usePathname } from 'expo-router';
import { View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { findScreen } from '@/application/navigation/contracts';

export default function ScreenPlaceholder() {
  const path = usePathname(); const contract = findScreen(path);
  return <View accessibilityRole="summary" style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 24 }}><Text accessibilityRole="header">{contract?.title ?? 'Luqma'}</Text><Text>{contract ? `${contract.id} UI is ready to implement.` : 'Route not found.'}</Text></View>;
}
