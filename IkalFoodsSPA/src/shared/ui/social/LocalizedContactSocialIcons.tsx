import { classNames } from '@shared/ui/class-names';

import instagramEnglishUrl from '../../../../Assets/InstaIcon-01-EN.webp?url';
import instagramArabicUrl from '../../../../Assets/InstaIcon-01.webp?url';
import snapchatEnglishUrl from '../../../../Assets/SnapIcon-04-EN.webp?url';
import snapchatArabicUrl from '../../../../Assets/SnapIcon-04.webp?url';
import tiktokEnglishUrl from '../../../../Assets/TiktokIcon-02-EN.webp?url';
import tiktokArabicUrl from '../../../../Assets/TiktokIcon-02.webp?url';
import whatsappEnglishUrl from '../../../../Assets/WhatsAppIcon-03-EN.webp?url';
import whatsappArabicUrl from '../../../../Assets/WhatsAppIcon-03.webp?url';

export type LocalizedContactSocialIconsProps = {
  className?: string;
  destinations?: Partial<Record<SocialPlatform, string>>;
  locale: string;
  testId?: string;
};

type SocialPlatform = 'instagram' | 'tiktok' | 'whatsapp' | 'snapchat';

const socialIcons = {
  ar: [
    ['instagram', instagramArabicUrl, 'إنستغرام إكال فودز'],
    ['tiktok', tiktokArabicUrl, 'تيك توك إكال فودز'],
    ['whatsapp', whatsappArabicUrl, 'واتساب إكال فودز'],
    ['snapchat', snapchatArabicUrl, 'سناب شات إكال فودز'],
  ],
  en: [
    ['instagram', instagramEnglishUrl, 'Ikal Foods on Instagram'],
    ['tiktok', tiktokEnglishUrl, 'Ikal Foods on TikTok'],
    ['whatsapp', whatsappEnglishUrl, 'Ikal Foods on WhatsApp'],
    ['snapchat', snapchatEnglishUrl, 'Ikal Foods on Snapchat'],
  ],
} as const;

const socialDestinations = {
  instagram: 'https://www.instagram.com/ikal.foods.demo',
  snapchat: 'https://www.snapchat.com/add/ikal.foods.demo',
  tiktok: 'https://www.tiktok.com/@ikal.foods.demo',
  whatsapp: 'https://wa.me/000000000000',
} as const;

/** Shared localized social artwork used by public Contact Us call-to-action cards. */
export function LocalizedContactSocialIcons({
  className,
  destinations,
  locale,
  testId,
}: LocalizedContactSocialIconsProps) {
  const iconLanguage = locale.toLowerCase().startsWith('ar') ? 'ar' : 'en';

  return (
    <div
      className={classNames('contact-social-icons', className)}
      data-icon-language={iconLanguage}
      data-testid={testId}
    >
      {socialIcons[iconLanguage]
        .filter(([platform]) => destinations === undefined || Boolean(destinations[platform]))
        .map(([platform, src, label]) => (
          <a
            aria-label={label}
            className="contact-social-icons__link"
            data-social-platform={platform}
            href={destinations?.[platform] ?? socialDestinations[platform]}
            key={platform}
            rel="noopener noreferrer"
            target="_blank"
          >
            <img
              alt=""
              className="contact-social-icons__icon"
              decoding="async"
              loading="lazy"
              src={src}
            />
          </a>
        ))}
    </div>
  );
}
