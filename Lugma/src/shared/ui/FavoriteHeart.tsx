import Svg, { Path } from 'react-native-svg';

const ACTIVE_HEART = '#FF5F57';
const INACTIVE_HEART = '#C7D8CF';

export function FavoriteHeart({ selected, size = 24, testID }: { selected: boolean; size?: number; testID?: string }) {
  return <Svg testID={testID} width={size} height={size} viewBox="0 0 24 24" accessibilityElementsHidden>
    <Path
      testID={testID ? `${testID}-path` : undefined}
      d="M12 21.1 10.55 19.78C5.4 15.1 2 12.02 2 8.25 2 5.17 4.42 2.75 7.5 2.75c1.74 0 3.41.81 4.5 2.09a6.01 6.01 0 0 1 4.5-2.09c3.08 0 5.5 2.42 5.5 5.5 0 3.77-3.4 6.85-8.55 11.54L12 21.1Z"
      fill={selected ? ACTIVE_HEART : INACTIVE_HEART}
      stroke={selected ? ACTIVE_HEART : '#AFC6BA'}
      strokeWidth={selected ? 0 : 1.2}
    />
  </Svg>;
}
