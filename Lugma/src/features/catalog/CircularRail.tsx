import { useMemo } from 'react';
import { type StyleProp, type ViewStyle, View } from 'react-native';
import Animated, {
  type SharedValue,
  useAnimatedScrollHandler,
  useAnimatedStyle,
  useSharedValue,
} from 'react-native-reanimated';

const VIRTUAL_CYCLE_COUNT = 400;

const modulo = (value: number, divisor: number) => {
  'worklet';
  return ((value % divisor) + divisor) % divisor;
};

export function getWrappedRailPosition(
  slotIndex: number,
  relativeOffset: number,
  step: number,
  totalSpan: number,
  leadingInset: number,
) {
  'worklet';
  return (
    leadingInset +
    modulo(slotIndex * step - relativeOffset + step, totalSpan) -
    step
  );
}

export function getCircularLogicalIndex(
  relativeOffset: number,
  step: number,
  count: number,
  rtl: boolean,
) {
  'worklet';
  if (count <= 0 || step <= 0) return 0;
  const physicalIndex = modulo(Math.round(relativeOffset / step), count);
  return rtl ? modulo(-physicalIndex, count) : physicalIndex;
}

type CircularRailCellProps = {
  children: React.ReactNode;
  leadingInset: number;
  scrollX: SharedValue<number>;
  slotIndex: number;
  startOffset: number;
  step: number;
  totalSpan: number;
};

function CircularRailCell({
  children,
  leadingInset,
  scrollX,
  slotIndex,
  startOffset,
  step,
  totalSpan,
}: CircularRailCellProps) {
  const animatedStyle = useAnimatedStyle(() => {
    const relativeOffset = scrollX.value - startOffset;
    const rawPosition = slotIndex * step - relativeOffset + step;
    const wrappedPosition =
      leadingInset +
      (((rawPosition % totalSpan) + totalSpan) % totalSpan) -
      step;
    // Every cell is laid out at startOffset. This transform cancels the native
    // content movement and places the one logical cell in its wrapped slot.
    return { transform: [{ translateX: wrappedPosition + relativeOffset }] };
  });
  return (
    <Animated.View
      style={[
        {
          position: 'absolute',
          left: startOffset,
          top: 0,
          width: step,
        },
        animatedStyle,
      ]}
    >
      {children}
    </Animated.View>
  );
}

type CircularRailProps<T> = {
  activeIndex?: SharedValue<number>;
  data: readonly T[];
  height: number;
  itemStep: number;
  keyExtractor(item: T, logicalIndex: number): string;
  leadingInset?: number;
  pagingEnabled?: boolean;
  renderItem(item: T, logicalIndex: number): React.ReactNode;
  rtl?: boolean;
  snapToInterval?: number;
  style?: StyleProp<ViewStyle>;
  testID: string;
  viewportWidth: number;
};

export function CircularRail<T>({
  activeIndex,
  data,
  height,
  itemStep,
  keyExtractor,
  leadingInset = 0,
  pagingEnabled = false,
  renderItem,
  rtl = false,
  snapToInterval,
  style,
  testID,
  viewportWidth,
}: CircularRailProps<T>) {
  const count = data.length;
  const totalSpan = Math.max(itemStep, count * itemStep);
  const startOffset = totalSpan * (VIRTUAL_CYCLE_COUNT / 2);
  const virtualWidth = totalSpan * VIRTUAL_CYCLE_COUNT + viewportWidth;
  const scrollX = useSharedValue(startOffset);
  const contentOffset = useMemo(
    () => ({ x: startOffset, y: 0 }),
    [startOffset],
  );
  // Reanimated SharedValue mutation is the library's UI-thread event API.
  // eslint-disable-next-line react-hooks/immutability
  const onScroll = useAnimatedScrollHandler((event) => {
    scrollX.value = event.contentOffset.x;
    if (activeIndex) {
      const relativeOffset = event.contentOffset.x - startOffset;
      const physicalIndex =
        ((Math.round(relativeOffset / itemStep) % count) + count) % count;
      // eslint-disable-next-line react-hooks/immutability
      activeIndex.value = rtl
        ? ((-physicalIndex % count) + count) % count
        : physicalIndex;
    }
  });

  if (count === 0) {
    return (
      <View
        style={[
          style,
          {
            width: viewportWidth,
            height,
            alignSelf: 'center',
            direction: 'ltr',
          },
        ]}
        testID={testID}
      />
    );
  }

  return (
    <Animated.ScrollView
      key={`${count}:${itemStep}:${rtl ? 'rtl' : 'ltr'}`}
      horizontal
      bounces={false}
      contentOffset={contentOffset}
      decelerationRate={snapToInterval || pagingEnabled ? 'fast' : 'normal'}
      disableIntervalMomentum={Boolean(snapToInterval)}
      onScroll={onScroll}
      overScrollMode="never"
      pagingEnabled={pagingEnabled}
      scrollEventThrottle={16}
      showsHorizontalScrollIndicator={false}
      snapToAlignment={snapToInterval ? 'start' : undefined}
      snapToInterval={snapToInterval}
      style={[
        style,
        {
          width: viewportWidth,
          height,
          alignSelf: 'center',
          overflow: 'visible',
          direction: 'ltr',
        },
      ]}
      testID={testID}
    >
      <View style={{ width: virtualWidth, height }}>
        {Array.from({ length: count }, (_, slotIndex) => {
          const logicalIndex = modulo(rtl ? -slotIndex : slotIndex, count);
          const item = data[logicalIndex]!;
          return (
            <CircularRailCell
              key={keyExtractor(item, logicalIndex)}
              leadingInset={leadingInset}
              scrollX={scrollX}
              slotIndex={slotIndex}
              startOffset={startOffset}
              step={itemStep}
              totalSpan={totalSpan}
            >
              {renderItem(item, logicalIndex)}
            </CircularRailCell>
          );
        })}
      </View>
    </Animated.ScrollView>
  );
}
