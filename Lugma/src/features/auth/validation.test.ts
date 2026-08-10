import { describe, expect, it } from 'vitest';
import { isEmail, isValidPassword, normalizeSaudiMobile, validateRegistration } from './validation';

describe('auth validation', () => {
  it('normalizes supported Saudi mobile formats', () => {
    expect(normalizeSaudiMobile('055 123 4567')).toBe('+966551234567');
    expect(normalizeSaudiMobile('+966551234567')).toBe('+966551234567');
    expect(normalizeSaudiMobile('123')).toBeNull();
  });

  it('validates email and every registration requirement', () => {
    expect(isEmail('customer@example.test')).toBe(true);
    expect(validateRegistration({ displayName: '', phone: '1', email: 'bad', password: 'short', consentAccepted: false }))
      .toEqual({ displayName: 'name', phone: 'phone', email: 'email', password: 'password', consentAccepted: 'consent' });
    expect(validateRegistration({ displayName: 'Luqma Customer', phone: '0551234567', email: 'customer@example.test', password: 'safe-password-123', consentAccepted: true })).toEqual({});
  });

  it('accepts the complete password policy including Arabic and Unicode', () => {
    expect(isValidPassword('1234567')).toBe(false);
    expect(isValidPassword('12345678')).toBe(true);
    expect(isValidPassword('كلمةمرور')).toBe(true);
    expect(isValidPassword('😊😊😊😊😊😊😊😊')).toBe(true);
    expect(isValidPassword(' '.repeat(8))).toBe(false);
    expect(isValidPassword('x'.repeat(1024))).toBe(true);
    expect(isValidPassword('x'.repeat(1025))).toBe(false);
  });
});
