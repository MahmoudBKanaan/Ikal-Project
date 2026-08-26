import { jobTypeLabel } from './job-type-label';

describe('job type localization', () => {
  it.each([
    ['FULL_TIME', 'Full-time', 'دوام كامل'],
    ['PART_TIME', 'Part-time', 'دوام جزئي'],
    ['CONTRACT', 'Contract', 'عقد'],
    ['INTERNSHIP', 'Internship', 'تدريب'],
    ['TEMPORARY', 'Temporary', 'مؤقت'],
  ] as const)('maps the canonical %s code in both languages', (jobType, english, arabic) => {
    expect(jobTypeLabel(jobType, 'en')).toBe(english);
    expect(jobTypeLabel(jobType, 'ar-SA')).toBe(arabic);
  });
});
