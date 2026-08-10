export const iconRegistry = {
  article: 'article',
  back: 'arrow_back',
  business: 'business',
  clear: 'close',
  close: 'close',
  contact: 'contact_page',
  chevron: 'chevron_right',
  error: 'error',
  externalLink: 'open_in_new',
  forward: 'arrow_forward',
  information: 'info',
  language: 'language',
  location: 'location_on',
  menu: 'menu',
  more: 'more_horiz',
  policy: 'policy',
  progressActivity: 'progress_activity',
  search: 'search',
  share: 'share',
  storefront: 'storefront',
  success: 'check_circle',
  textSize: 'text_fields',
  uploadFile: 'upload_file',
  warning: 'warning',
  work: 'work',
} as const;

export type IconName = keyof typeof iconRegistry;

export const businessIconNames = [
  'business',
  'storefront',
  'work',
  'contact',
  'language',
  'policy',
  'article',
  'search',
  'location',
  'uploadFile',
  'externalLink',
] as const satisfies readonly IconName[];

export const directionalIconNames = [
  'back',
  'chevron',
  'forward',
] as const satisfies readonly IconName[];

export function isDirectionalIcon(name: IconName): boolean {
  return (directionalIconNames as readonly IconName[]).includes(name);
}
