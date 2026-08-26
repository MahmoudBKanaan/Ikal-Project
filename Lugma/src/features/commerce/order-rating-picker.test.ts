import { describe, expect, it } from 'vitest';
import type { CustomerOrderItem } from './commerce-api';
import {
  canRateOrder,
  ratingItemRoute,
  ratingPickerRows,
} from './order-rating-picker';

describe('canRateOrder', () => {
  it('allows only completed orders', () => {
    expect(canRateOrder('COMPLETED')).toBe(true);
    expect(canRateOrder('PREPARING')).toBe(false);
    expect(canRateOrder('CANCELLED')).toBe(false);
  });
});

describe('ratingItemRoute', () => {
  it('opens the item reviews page with the completed order id', () => {
    expect(ratingItemRoute('LQ-COMPLETE', 'ITEM-2')).toEqual({
      pathname: '/menu/items/[id]/reviews',
      params: { id: 'ITEM-2', orderId: 'LQ-COMPLETE' },
    });
  });
});

describe('ratingPickerRows', () => {
  it('keeps one row per menu item and uses the order snapshot name', () => {
    expect(
      ratingPickerRows(
        [
          line('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
          line('LINE-2', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 2),
          line('LINE-3', 'ITEM-2', 'French Fries', 'بطاطس مقلية', 1),
        ],
        [
          {
            item: {
              id: 'ITEM-2',
              imageFileId: '/catalog/v1/luqma/images/fries.webp',
              displayNameEn: 'Fries',
            },
            detail: {},
          },
        ],
        'en',
      ),
    ).toEqual([
      {
        lineId: 'LINE-1',
        menuItemId: 'ITEM-1',
        name: 'Chicken Burger',
        quantity: 3,
        catalogItem: { id: 'ITEM-1' },
      },
      {
        lineId: 'LINE-3',
        menuItemId: 'ITEM-2',
        name: 'French Fries',
        quantity: 1,
        catalogItem: {
          id: 'ITEM-2',
          imageFileId: '/catalog/v1/luqma/images/fries.webp',
          displayNameEn: 'Fries',
        },
      },
    ]);
  });

  it('uses Arabic snapshot names and skips cancelled lines', () => {
    expect(
      ratingPickerRows(
        [
          line('LINE-1', 'ITEM-1', 'Chicken Burger', 'برجر دجاج', 1),
          {
            ...line('LINE-2', 'ITEM-2', 'French Fries', 'بطاطس مقلية', 1),
            status: 'CANCELLED',
          },
        ],
        undefined,
        'ar',
      ),
    ).toEqual([
      {
        lineId: 'LINE-1',
        menuItemId: 'ITEM-1',
        name: 'برجر دجاج',
        quantity: 1,
        catalogItem: { id: 'ITEM-1' },
      },
    ]);
  });

  it('falls back to the live catalog name when the order has no snapshot', () => {
    expect(
      ratingPickerRows(
        [line('LINE-1', 'ITEM-1', '', '', 1)],
        [
          {
            item: {
              id: 'ITEM-1',
              displayNameEn: 'Server Burger',
              displayNameAr: 'برجر الخادم',
            },
            detail: {},
          },
        ],
        'en',
      ),
    ).toMatchObject([{ name: 'Server Burger', menuItemId: 'ITEM-1' }]);
  });
});

function line(
  id: string,
  menuItemId: string,
  nameEn: string,
  nameAr: string,
  quantity: number,
): CustomerOrderItem {
  return {
    id,
    menuItemId,
    nameEn,
    nameAr,
    quantity,
    unitPrice: '20.00',
    totalPrice: '20.00',
    status: 'COMPLETED',
    modifiers: [],
  };
}
