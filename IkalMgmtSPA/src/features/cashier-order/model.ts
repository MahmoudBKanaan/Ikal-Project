export interface CashierMenuCategory {
  readonly id: string;
  readonly name: string;
  readonly iconUrl: string | null;
  readonly sortOrder: number | null;
}

export interface CashierMenuOption {
  readonly id: string;
  readonly name: string;
  readonly priceDelta: string;
  readonly defaultOption?: boolean;
}

export interface CashierSelectionGroup {
  readonly id: string;
  readonly name: string;
  readonly required: boolean;
  readonly minSelections: number;
  readonly maxSelections: number;
  readonly options: readonly CashierMenuOption[];
}

export interface CashierMenuItem {
  readonly id: string;
  readonly categoryId: string;
  readonly name: string;
  readonly description: string | null;
  readonly imageUrl: string | null;
  readonly price: string;
  readonly currency: string;
  readonly modifierGroups: readonly CashierSelectionGroup[];
  readonly specifications: readonly CashierSelectionGroup[];
}

export interface CashierMenu {
  readonly brandId: string;
  readonly outletId: string;
  readonly salesChannelId: string;
  readonly categories: readonly CashierMenuCategory[];
  readonly items: readonly CashierMenuItem[];
}

export interface CartLine {
  readonly key: string;
  readonly item: CashierMenuItem;
  readonly quantity: number;
  readonly modifierIds: readonly string[];
  readonly specificationOptionIds: readonly string[];
  readonly selectionNames: readonly string[];
  readonly unitEstimate: number;
}

export interface CreatedCashierOrder {
  readonly id: string;
  readonly orderNumber: string;
  readonly status: string;
  readonly subtotal: string;
  readonly discountTotal: string;
  readonly taxTotal: string;
  readonly grandTotal: string;
  readonly currency: string;
  readonly payment: null | {
    readonly id: string;
    readonly method: string;
    readonly status: string;
    readonly amount: string;
    readonly currency: string;
  };
  readonly billPrint: null | {
    readonly jobId: string;
    readonly status: "QUEUED" | "RETRYING" | "PRINTED" | "WAITING_FOR_PRINTER";
    readonly printerName: string | null;
  };
}

export const cashierPaymentMethods = Object.freeze(["CASH", "MADA"] as const);
export type CashierPaymentMethod = (typeof cashierPaymentMethods)[number];

export function cartLineKey(
  itemId: string,
  modifierIds: readonly string[],
  specificationOptionIds: readonly string[],
): string {
  return [
    itemId,
    [...modifierIds].sort().join(","),
    [...specificationOptionIds].sort().join(","),
  ].join("|");
}
