package com.ikal.ops.inventory.domain;

public enum StockMovementType {
  ADJUSTMENT,
  TRANSFER_OUT,
  TRANSFER_IN,
  COUNT_RECONCILIATION,
  RECEIPT,
  SALE,
  WASTE;

  public boolean accepts(BigDecimalSign sign) {
    return switch (this) {
      case RECEIPT, TRANSFER_IN -> sign == BigDecimalSign.POSITIVE;
      case SALE, WASTE, TRANSFER_OUT -> sign == BigDecimalSign.NEGATIVE;
      case ADJUSTMENT, COUNT_RECONCILIATION -> sign != BigDecimalSign.ZERO;
    };
  }

  public enum BigDecimalSign {
    NEGATIVE,
    ZERO,
    POSITIVE;

    public static BigDecimalSign of(int signum) {
      return signum < 0 ? NEGATIVE : signum > 0 ? POSITIVE : ZERO;
    }
  }
}
