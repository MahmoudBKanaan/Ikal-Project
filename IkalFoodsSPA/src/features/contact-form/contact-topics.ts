/**
 * R-003: Contact topic selector.
 * OpenAPI has no topic enum (CONTRACT-NOTE M-013) — only free-text `subject`.
 * Topics are approved local configuration that seed the subject field; values are
 * never submitted as invented backend enums.
 */

export type ContactTopicId =
  | 'general'
  | 'brand'
  | 'careers'
  | 'application'
  | 'partnership'
  | 'privacy';

export type ContactTopicOption = Readonly<{
  id: ContactTopicId;
  /** Stable config key — not an OpenAPI enum. */
  value: ContactTopicId;
  /** i18n key under routes.contact.topics.* */
  labelKey: string;
  /** Prefixed into optional subject when user leaves subject empty. */
  subjectHint: string;
}>;

export const APPROVED_CONTACT_TOPICS: readonly ContactTopicOption[] = Object.freeze([
  {
    id: 'general',
    value: 'general',
    labelKey: 'general',
    subjectHint: 'General enquiry',
  },
  {
    id: 'brand',
    value: 'brand',
    labelKey: 'brand',
    subjectHint: 'Brand enquiry',
  },
  {
    id: 'careers',
    value: 'careers',
    labelKey: 'careers',
    subjectHint: 'Careers',
  },
  {
    id: 'application',
    value: 'application',
    labelKey: 'application',
    subjectHint: 'Application support',
  },
  {
    id: 'partnership',
    value: 'partnership',
    labelKey: 'partnership',
    subjectHint: 'Partnership enquiry',
  },
  {
    id: 'privacy',
    value: 'privacy',
    labelKey: 'privacy',
    subjectHint: 'Privacy request',
  },
]);

export function topicByValue(value: string | undefined): ContactTopicOption | undefined {
  return APPROVED_CONTACT_TOPICS.find((topic) => topic.value === value);
}

/** Build OpenAPI `subject` from topic + optional user subject (never invents enums). */
export function resolveContactSubject(
  topicValue: string | undefined,
  userSubject: string | undefined,
): string | undefined {
  const user = userSubject?.trim();
  if (user) return user.slice(0, 255);
  const topic = topicByValue(topicValue);
  return topic?.subjectHint;
}
