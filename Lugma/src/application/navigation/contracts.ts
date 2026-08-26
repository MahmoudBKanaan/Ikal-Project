export type Access = 'public' | 'guest' | 'customer';
export interface ScreenContract {
  id: `MOB-${string}`;
  path: string;
  access: Access;
  title: string;
  endpoints: readonly string[];
}

export const screenContracts = [
  {
    id: 'MOB-01',
    path: '/',
    access: 'public',
    title: 'Splash',
    endpoints: [
      '/api/v1/public/brands/LUQMA',
      '/api/v1/public/mobile-config/LUQMA',
    ],
  },
  {
    id: 'MOB-02',
    path: '/language',
    access: 'public',
    title: 'Language Selection',
    endpoints: ['/api/v1/public/mobile-config/LUQMA'],
  },
  {
    id: 'MOB-03',
    path: '/onboarding',
    access: 'public',
    title: 'Onboarding',
    endpoints: ['/api/v1/public/mobile-onboarding/LUQMA'],
  },
  {
    id: 'MOB-04',
    path: '/auth',
    access: 'guest',
    title: 'Login / Register',
    endpoints: [
      '/api/v1/auth/register',
      '/api/v1/auth/customer/login',
      '/api/v1/auth/biometric/challenge',
      '/api/v1/auth/biometric/login',
      '/api/v1/auth/otp/whatsapp/request',
      '/api/v1/auth/otp/whatsapp/verify',
    ],
  },
  {
    id: 'MOB-05',
    path: '/auth/otp',
    access: 'guest',
    title: 'OTP Verification',
    endpoints: ['/api/v1/auth/otp/request', '/api/v1/auth/otp/verify'],
  },
  {
    id: 'MOB-06',
    path: '/auth/reset',
    access: 'guest',
    title: 'Forgot Password',
    endpoints: [
      '/api/v1/auth/password-reset/request',
      '/api/v1/auth/password-reset/confirm',
    ],
  },
  {
    id: 'MOB-07',
    path: '/location',
    access: 'public',
    title: 'Location and Outlet',
    endpoints: [
      '/api/v1/public/brands/LUQMA/outlets',
      '/api/v1/public/serviceability/quote',
    ],
  },
  {
    id: 'MOB-08',
    path: '/home',
    access: 'public',
    title: 'Home',
    endpoints: [
      '/api/v1/public/brands/LUQMA/menu',
      '/api/v1/public/menu-items/{id}',
    ],
  },
  {
    id: 'MOB-09',
    path: '/menu',
    access: 'public',
    title: 'Menu Categories',
    endpoints: ['/api/v1/public/brands/LUQMA/menu'],
  },
  {
    id: 'MOB-10',
    path: '/menu/items/[id]',
    access: 'public',
    title: 'Item Details',
    endpoints: ['/api/v1/public/menu-items/{id}'],
  },
  {
    id: 'MOB-11',
    path: '/menu/items/[id]/reviews',
    access: 'public',
    title: 'Ratings and Comments',
    endpoints: [
      '/api/v1/public/menu-items/{id}/ratings',
      '/api/v1/customer/rating-eligibility',
    ],
  },
  {
    id: 'MOB-12',
    path: '/cart',
    access: 'guest',
    title: 'Cart',
    endpoints: ['/api/v1/customer/quotes', '/api/v1/public/guest-quotes'],
  },
  {
    id: 'MOB-13',
    path: '/checkout',
    access: 'customer',
    title: 'Checkout',
    endpoints: [
      '/api/v1/customer/quotes',
      '/api/v1/customer/addresses',
      '/api/v1/customer/profile',
      '/api/v1/customer/orders',
    ],
  },
  {
    id: 'MOB-14',
    path: '/orders/[id]/payment',
    access: 'customer',
    title: 'Payment Result',
    endpoints: ['/api/v1/customer/orders/{id}/payment'],
  },
  {
    id: 'MOB-15',
    path: '/orders/[id]/track',
    access: 'customer',
    title: 'Order Tracking',
    endpoints: ['/api/v1/customer/orders/{id}/tracking'],
  },
  {
    id: 'MOB-16',
    path: '/orders/[id]/status',
    access: 'customer',
    title: 'Order Status',
    endpoints: ['/api/v1/customer/orders/{id}/status'],
  },
  {
    id: 'MOB-17',
    path: '/orders',
    access: 'customer',
    title: 'Order History',
    endpoints: ['/api/v1/customer/orders'],
  },
  {
    id: 'MOB-18',
    path: '/orders/[id]',
    access: 'customer',
    title: 'Order Detail',
    endpoints: ['/api/v1/customer/orders/{id}'],
  },
  {
    id: 'MOB-19',
    path: '/rewards',
    access: 'customer',
    title: 'Loyalty and Offers',
    endpoints: [
      '/api/v1/customer/loyalty',
      '/api/v1/public/offers?brandCode=LUQMA',
    ],
  },
  {
    id: 'MOB-20',
    path: '/profile',
    access: 'customer',
    title: 'Profile',
    endpoints: ['/api/v1/customer/profile'],
  },
  {
    id: 'MOB-21',
    path: '/settings',
    access: 'customer',
    title: 'Settings',
    endpoints: [
      '/api/v1/customer/preferences',
      '/api/v1/auth/biometric/enroll',
    ],
  },
  {
    id: 'MOB-22',
    path: '/support',
    access: 'customer',
    title: 'Help / Complaints',
    endpoints: [
      '/api/v1/public/faqs',
      '/api/v1/customer/complaints',
      '/api/v1/customer/complaints/attachments/upload-request',
    ],
  },
  {
    id: 'MOB-23',
    path: '/legal',
    access: 'public',
    title: 'Privacy / Terms',
    endpoints: [
      '/api/v1/public/legal-documents',
      '/api/v1/public/legal-documents/{type}',
      '/api/v1/public/brands/LUQMA/contact',
      '/api/v1/customer/consents',
    ],
  },
] as const satisfies readonly ScreenContract[];

export const findScreen = (path: string) =>
  screenContracts.find((screen) => screen.path === path);
