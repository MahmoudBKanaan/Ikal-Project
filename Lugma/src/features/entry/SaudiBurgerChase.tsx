import { useEffect, useState, type ReactNode } from 'react';
import { Animated, Easing, StyleSheet, View, useWindowDimensions } from 'react-native';
import Svg, { Circle, Defs, Ellipse, G, Line, Path, Pattern, Rect } from 'react-native-svg';

const BASE_WIDTH = 190;
const BASE_HEIGHT = 112;
const MIN_SCALE = 0.7;
const OFFSCREEN_BUFFER = 16;
const OFFSCREEN_LEFT = -(BASE_WIDTH + OFFSCREEN_BUFFER);
const INITIAL_OFFSCREEN_LEFT = OFFSCREEN_LEFT / MIN_SCALE;
const TRAJECTORY_ANGLE_RADIANS = Math.PI / 12;
const INK = '#050505';
const RED = '#EF2C2C';

interface VectorLimbProps {
  children: ReactNode;
  height: number;
  left: number;
  rotate: Animated.AnimatedInterpolation<string | number>;
  testID?: string;
  top: number;
  width: number;
}

function VectorLimb({ children, height, left, rotate, testID, top, width }: VectorLimbProps) {
  return <Animated.View testID={testID} style={[styles.vectorLimb, { height, top, width, transform: [{ translateX: left }, { rotate }] }]}> 
    {children}
  </Animated.View>;
}

function HumanLeg({ left, rotate }: { left: number; rotate: Animated.AnimatedInterpolation<string | number> }) {
  return <VectorLimb left={left} top={72} width={28} height={39} rotate={rotate}>
    <Svg width="100%" height="100%" viewBox="0 0 28 39">
      <Path d="M5 1 C8 13 12 23 18 29" fill="none" stroke={INK} strokeWidth="5" strokeLinecap="round" />
      <Path d="M18 29 C22 26 25 27 26 30 C23 35 18 38 12 38 C10 36 12 32 18 29 Z" fill={INK} />
    </Svg>
  </VectorLimb>;
}

function BurgerLeg({ left, rotate }: { left: number; rotate: Animated.AnimatedInterpolation<string | number> }) {
  return <VectorLimb left={left} top={61} width={27} height={36} rotate={rotate}>
    <Svg width="100%" height="100%" viewBox="0 0 27 36">
      <Path d="M4 1 C7 13 10 20 16 25" fill="none" stroke={INK} strokeWidth="5" strokeLinecap="round" />
      <Path d="M16 25 C21 21 25 22 26 25 C23 31 18 35 12 35 C9 33 11 28 16 25 Z" fill={INK} />
    </Svg>
  </VectorLimb>;
}

function SaudiRunner({ stride }: { stride: Animated.Value }) {
  const legOne = stride.interpolate({ inputRange: [0, 1], outputRange: ['-34deg', '34deg'] });
  const legTwo = stride.interpolate({ inputRange: [0, 1], outputRange: ['34deg', '-34deg'] });

  return <View testID="saudi-vector-runner" style={styles.saudiRunner}>
    <HumanLeg left={39} rotate={legOne} />
    <HumanLeg left={59} rotate={legTwo} />
    <Svg width="100%" height="100%" viewBox="0 0 108 112">
      <Defs>
        <Pattern id="shemagh" patternUnits="userSpaceOnUse" width="10" height="8">
          <Rect width="10" height="8" fill="#FFFFFF" />
          <Path d="M-2 2 L1 0 L4 2 L7 0 L10 2 L13 0 M-2 6 L1 4 L4 6 L7 4 L10 6 L13 4" fill="none" stroke={RED} strokeWidth="1.6" />
        </Pattern>
      </Defs>

      <G testID="saudi-ghutra-tail">
        <Path d="M87 28 C79 4 50 -2 18 9 C9 13 3 20 1 27 C19 20 37 20 52 25 C67 30 75 38 79 47 C86 43 91 36 87 28 Z" fill="url(#shemagh)" stroke={INK} strokeWidth="2.2" strokeLinejoin="round" />
        <Path d="M83 17 C90 17 96 22 99 31 C101 38 98 43 94 44 C90 41 87 35 87 28" fill="url(#shemagh)" stroke={INK} strokeWidth="2.2" />
        <Path d="M8 17 C26 1 58 -2 82 11 M15 7 C36 -6 68 -5 90 7" fill="none" stroke={INK} strokeWidth="1.4" strokeLinecap="round" />
      </G>

      <Path d="M43 57 C35 61 30 70 30 80 C29 91 38 101 51 105 C64 108 77 102 84 94 L78 70 C76 62 69 56 62 53 Z" fill="#FFFFFF" stroke={INK} strokeWidth="2.5" strokeLinejoin="round" />
      <Path d="M35 61 C29 61 24 66 21 72" fill="none" stroke={INK} strokeWidth="8" strokeLinecap="round" />
      <Circle cx="19" cy="75" r="7" fill="#FFFFFF" stroke={INK} strokeWidth="2.2" />
      <Path d="M16 72 C12 75 13 80 17 82 M21 70 C25 73 25 78 23 81" fill="none" stroke={INK} strokeWidth="1.5" strokeLinecap="round" />

      <Path d="M68 57 C79 49 84 39 87 26" fill="none" stroke="#FFFFFF" strokeWidth="10" strokeLinecap="round" />
      <Path d="M68 57 C79 49 84 39 87 26" fill="none" stroke={INK} strokeWidth="2.3" strokeLinecap="round" />
      <Circle cx="88" cy="23" r="6" fill="#FFFFFF" stroke={INK} strokeWidth="2.1" />
      <Path d="M85 20 C85 16 89 15 91 18 M89 19 C91 16 94 18 93 21 M86 24 C89 25 91 27 92 30" fill="none" stroke={INK} strokeWidth="1.5" strokeLinecap="round" />

      <Circle cx="58" cy="43" r="18" fill="#FFFFFF" stroke={INK} strokeWidth="2.5" />
      <Path d="M40 38 C45 23 65 18 77 32 L73 38 C63 32 51 31 40 38 Z" fill="url(#shemagh)" stroke={INK} strokeWidth="2" />
      <Path d="M42 32 C52 27 66 27 76 33" fill="none" stroke={INK} strokeWidth="4" strokeLinecap="round" />
      <Path d="M39 37 C35 45 32 50 27 54 C35 53 42 56 47 62 L49 38 Z" fill="url(#shemagh)" stroke={INK} strokeWidth="2" strokeLinejoin="round" />

      <Path d="M47 39 Q51 34 55 37 M63 37 Q68 33 72 39" fill="none" stroke={INK} strokeWidth="2.5" strokeLinecap="round" />
      <Ellipse cx="52" cy="44" rx="3.6" ry="4.5" fill="#FFFFFF" stroke={INK} strokeWidth="1.4" />
      <Ellipse cx="67" cy="43" rx="3.6" ry="4.5" fill="#FFFFFF" stroke={INK} strokeWidth="1.4" />
      <Ellipse cx="53" cy="45" rx="1.5" ry="2.4" fill={INK} />
      <Ellipse cx="66" cy="44" rx="1.5" ry="2.4" fill={INK} />
      <Path d="M59 43 C57 47 58 49 61 49" fill="none" stroke={INK} strokeWidth="1.6" strokeLinecap="round" />
      <Path d="M45 51 C51 47 67 48 72 53 C70 64 60 68 50 62 C46 59 44 55 45 51 Z" fill={INK} />
      <Path d="M50 61 C52 55 57 54 62 58 C61 64 55 66 50 61 Z" fill="#E93434" stroke={INK} strokeWidth="1" />
      <Path d="M54 59 C55 53 60 53 63 57" fill="none" stroke={INK} strokeWidth="1" />
      <Path d="M75 42 L79 40 M74 47 L79 48" fill="none" stroke={INK} strokeWidth="1.8" strokeLinecap="round" />

      <Path d="M55 62 L54 76 M54 66 L61 67 L60 77" fill="none" stroke={INK} strokeWidth="1.5" strokeLinecap="round" />
      <Line x1="1" y1="89" x2="10" y2="89" stroke={INK} strokeWidth="1.4" />
      <Line x1="4" y1="84" x2="12" y2="84" stroke={INK} strokeWidth="1.1" />
    </Svg>
  </View>;
}

function BurgerArm({ left, mirrored, rotate, testID, top }: { left: number; mirrored?: boolean; rotate: Animated.AnimatedInterpolation<string | number>; testID: string; top: number }) {
  return <VectorLimb testID={testID} left={left} top={top} width={31} height={31} rotate={rotate}>
    <Svg width="100%" height="100%" viewBox="0 0 31 31" style={mirrored ? styles.mirrored : undefined}>
      <Path d="M28 4 C19 5 13 12 8 22" fill="none" stroke={INK} strokeWidth="4" strokeLinecap="round" />
      <Circle testID={`${testID}-hand`} cx="7" cy="24" r="5" fill={INK} />
    </Svg>
  </VectorLimb>;
}

function BurgerRunner({ stride }: { stride: Animated.Value }) {
  const legOne = stride.interpolate({ inputRange: [0, 1], outputRange: ['-36deg', '36deg'] });
  const legTwo = stride.interpolate({ inputRange: [0, 1], outputRange: ['36deg', '-36deg'] });
  const armOne = stride.interpolate({ inputRange: [0, 1], outputRange: ['-14deg', '18deg'] });
  const armTwo = stride.interpolate({ inputRange: [0, 1], outputRange: ['18deg', '-14deg'] });

  return <View testID="burger-vector-runner" style={styles.burgerRunner}>
    <BurgerLeg left={14} rotate={legOne} />
    <BurgerLeg left={44} rotate={legTwo} />
    <BurgerArm testID="burger-arm-left" left={-10} top={31} rotate={armOne} />
    <BurgerArm testID="burger-arm-right" left={59} top={27} rotate={armTwo} mirrored />
    <Svg width="100%" height="100%" viewBox="0 0 80 91">
      <Path d="M18 26 C20 10 34 3 49 5 C62 6 72 14 72 29 Z" fill="#EFAE46" stroke={INK} strokeWidth="2.2" />
      <Path d="M19 28 C28 31 34 25 40 29 C47 33 56 24 70 29" fill="none" stroke={INK} strokeWidth="5" strokeLinecap="round" />

      <Path d="M13 40 C22 35 30 42 38 39 C46 35 56 42 72 37 L72 48 L14 48 Z" fill="#69B72E" stroke={INK} strokeWidth="1.5" strokeLinejoin="round" />
      <Path d="M14 46 L72 45 L66 55 L22 56 Z" fill="#F5C431" stroke={INK} strokeWidth="1.5" />
      <Path d="M17 53 C27 49 57 49 69 54 L67 65 C55 69 31 68 18 63 Z" fill="#6F3219" stroke={INK} strokeWidth="2" />
      <Path d="M18 64 C30 68 56 69 68 64 L67 73 C53 80 31 78 20 72 Z" fill="#E9A346" stroke={INK} strokeWidth="2" />

      <Circle cx="47" cy="27" r="7.5" fill="#FFFFFF" stroke={INK} strokeWidth="1.8" />
      <Circle cx="64" cy="27" r="7.5" fill="#FFFFFF" stroke={INK} strokeWidth="1.8" />
      <Ellipse cx="49" cy="28" rx="2.6" ry="4.3" fill={INK} />
      <Ellipse cx="62" cy="28" rx="2.6" ry="4.3" fill={INK} />
      <Path d="M20 23 Q30 17 42 25 M56 23 Q65 17 74 24" fill="none" stroke={INK} strokeWidth="4" strokeLinecap="round" />
      <Path d="M43 38 C50 32 64 33 70 41 C69 49 62 53 54 51 C46 50 41 44 43 38 Z" fill={INK} />
      <Path d="M48 47 C53 41 63 42 67 47 C62 52 53 53 48 47 Z" fill="#EE3A3A" stroke={INK} strokeWidth="1" />

      <Ellipse cx="35" cy="13" rx="2" ry="1" fill="#FFF1B2" transform="rotate(-18 35 13)" />
      <Ellipse cx="48" cy="10" rx="2" ry="1" fill="#FFF1B2" transform="rotate(18 48 10)" />
      <Ellipse cx="58" cy="15" rx="2" ry="1" fill="#FFF1B2" transform="rotate(-15 58 15)" />
      <Path d="M61 0 L64 -8 M72 5 L78 -2 M76 16 L84 13" stroke={INK} strokeWidth="4" strokeLinecap="round" />
    </Svg>
  </View>;
}

export function SaudiBurgerChase() {
  const { width, height } = useWindowDimensions();
  const scale = Math.min(1, Math.max(MIN_SCALE, (width * 0.43) / BASE_WIDTH));
  const chaseWidth = BASE_WIDTH * scale;
  const chaseHeight = BASE_HEIGHT * scale;
  const [position] = useState(() => new Animated.ValueXY({ x: INITIAL_OFFSCREEN_LEFT, y: 0 }));
  const [stride] = useState(() => new Animated.Value(0));
  const [facing, setFacing] = useState<1 | -1>(1);

  useEffect(() => {
    let active = true;
    let travel: Animated.CompositeAnimation | undefined;
    const maxY = Math.max(0, height - chaseHeight);

    const crossCanvas = () => {
      if (!active) return;
      const movingRight = Math.random() >= 0.5;
      const movingDown = Math.random() >= 0.5;
      // The translations share the same scaled vector canvas. Compensating the
      // endpoints for that scale guarantees that every pixel of both runners is
      // beyond the physical screen edge before a new crossing begins.
      const offscreenLeft = OFFSCREEN_LEFT / scale;
      const offscreenRight = (width + OFFSCREEN_BUFFER) / scale;
      const horizontalDistance = offscreenRight - offscreenLeft;
      const verticalDrift = Math.min(
        horizontalDistance * Math.tan(TRAJECTORY_ANGLE_RADIANS),
        maxY,
      );
      const availableY = Math.max(0, maxY - verticalDrift);
      const lowY = Math.random() * availableY;
      const startY = movingDown ? lowY : lowY + verticalDrift;
      const targetY = movingDown ? startY + verticalDrift : startY - verticalDrift;
      const startX = movingRight ? offscreenLeft : offscreenRight;
      const targetX = movingRight ? offscreenRight : offscreenLeft;
      const originalDistance = width + chaseWidth;
      const duration = (4200 + Math.random() * 1400) * (horizontalDistance / originalDistance);

      setFacing(movingRight ? 1 : -1);
      position.setValue({ x: startX, y: startY });
      travel = Animated.parallel([
        Animated.timing(position.x, { toValue: targetX, duration, easing: Easing.linear, useNativeDriver: true }),
        Animated.timing(position.y, { toValue: targetY, duration, easing: Easing.linear, useNativeDriver: true }),
      ]);
      travel.start(({ finished }) => { if (finished) crossCanvas(); });
    };

    const legs = Animated.loop(Animated.sequence([
      Animated.timing(stride, { toValue: 1, duration: 190, easing: Easing.inOut(Easing.quad), useNativeDriver: true }),
      Animated.timing(stride, { toValue: 0, duration: 190, easing: Easing.inOut(Easing.quad), useNativeDriver: true }),
    ]));
    legs.start();
    crossCanvas();
    return () => { active = false; travel?.stop(); legs.stop(); };
  }, [chaseHeight, chaseWidth, height, position, scale, stride, width]);

  const bob = stride.interpolate({ inputRange: [0, 0.5, 1], outputRange: [0, -3, 0] });
  return <Animated.View
    testID="saudi-burger-chase"
    accessibilityLabel="A Saudi man playfully chasing a frightened running burger"
    pointerEvents="none"
    style={[styles.chase, {
      width: BASE_WIDTH,
      height: BASE_HEIGHT,
      transform: [...position.getTranslateTransform(), { translateY: bob }, { scale }, { scaleX: facing }],
    }]}
  >
    <SaudiRunner stride={stride} />
    <BurgerRunner stride={stride} />
  </Animated.View>;
}

const styles = StyleSheet.create({
  chase: { position: 'absolute', left: 0, top: 0, direction: 'ltr', zIndex: 999, elevation: 50 },
  saudiRunner: { position: 'absolute', left: 0, top: 0, width: 108, height: 112, direction: 'ltr' },
  burgerRunner: { position: 'absolute', left: 0, top: 17, width: 80, height: 91, direction: 'ltr', transform: [{ translateX: 111 }] },
  vectorLimb: { position: 'absolute', left: 0, direction: 'ltr', transformOrigin: 'center top', zIndex: 0 },
  mirrored: { transform: [{ scaleX: -1 }] },
});
