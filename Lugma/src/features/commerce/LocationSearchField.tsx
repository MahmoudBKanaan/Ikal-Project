import { Pressable, StyleSheet, View } from 'react-native';
import type { AppLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import type { LocationRecord } from './commerce-api';
import { localizedLocationName } from './location-display';

interface LocationSearchFieldProps {
  testID: string;
  label: string;
  query: string;
  selected?: LocationRecord | null;
  results: LocationRecord[];
  loading?: boolean;
  error?: string;
  emptyLabel: string;
  disabled?: boolean;
  locale: AppLocale;
  rtl: boolean;
  onQueryChange(value: string): void;
  onSelect(value: LocationRecord): void;
  onRetry?(): void;
}

export function LocationSearchField({
  testID,
  label,
  query,
  selected,
  results,
  loading,
  error,
  emptyLabel,
  disabled,
  locale,
  rtl,
  onQueryChange,
  onSelect,
  onRetry,
}: LocationSearchFieldProps) {
  const display = selected
    ? localizedLocationName(selected, locale)
    : query;
  return (
    <View style={styles.wrap} testID={testID}>
      <TextInput
        testID={`${testID}-input`}
        accessibilityLabel={label}
        editable={!disabled}
        value={display}
        onChangeText={(value) => onQueryChange(value)}
        placeholder={label}
        placeholderTextColor="#08764F"
        style={[
          styles.input,
          {
            fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
            textAlign: rtl ? 'right' : 'left',
            writingDirection: rtl ? 'rtl' : 'ltr',
            opacity: disabled ? 0.45 : 1,
          },
        ]}
      />
      {selected ? (
        <Text testID={`${testID}-selected`} style={styles.selected}>
          {localizedLocationName(selected, locale)}
        </Text>
      ) : null}
      {!selected && loading ? (
        <Text testID={`${testID}-loading`} style={styles.hint}>
          {rtl ? 'جاري البحث...' : 'Searching...'}
        </Text>
      ) : null}
      {!selected && error ? (
        <Pressable
          accessibilityRole="button"
          testID={`${testID}-retry`}
          onPress={onRetry}
        >
          <Text accessibilityRole="alert" style={styles.error}>
            {rtl ? 'تعذر التحميل. أعد المحاولة.' : 'Could not load. Retry.'}
          </Text>
        </Pressable>
      ) : null}
      {!disabled && !selected && !loading && !error && results.length === 0 ? (
        <Text testID={`${testID}-empty`} style={styles.hint}>
          {emptyLabel}
        </Text>
      ) : null}
      {!disabled && !selected
        ? results.map((result) => (
            <Pressable
              key={result.id}
              accessibilityRole="button"
              testID={`${testID}-option-${result.id}`}
              onPress={() => onSelect(result)}
              style={styles.option}
            >
              <Text style={[styles.optionText, rtl && styles.rtl]}>
                {localizedLocationName(result, locale)}
              </Text>
            </Pressable>
          ))
        : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: 6 },
  input: {
    minHeight: 54,
    borderRadius: 22,
    paddingHorizontal: 16,
    backgroundColor: '#EAF2ED',
    color: '#08764F',
    fontSize: 17,
  },
  selected: { color: '#08764F', fontSize: 14, textAlign: 'center' },
  hint: { color: '#08764F', fontSize: 14, textAlign: 'center' },
  error: { color: '#FF604F', fontSize: 14, textAlign: 'center' },
  option: {
    minHeight: 48,
    borderRadius: 18,
    paddingHorizontal: 14,
    justifyContent: 'center',
    backgroundColor: '#E4EEE8',
  },
  optionText: { color: '#08764F', fontSize: 16, textAlign: 'left' },
  rtl: { textAlign: 'right' },
});
