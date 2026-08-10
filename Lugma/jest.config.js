module.exports = {
  preset: 'jest-expo',
  testMatch: ['**/*.component.test.tsx'],
  moduleNameMapper: { '^@/(.*)$': '<rootDir>/src/$1' },
  setupFilesAfterEnv: ['<rootDir>/src/test/jest-setup.ts'],
  collectCoverageFrom: ['src/features/entry/**/*.{ts,tsx}', '!src/features/entry/assets.ts'],
};
