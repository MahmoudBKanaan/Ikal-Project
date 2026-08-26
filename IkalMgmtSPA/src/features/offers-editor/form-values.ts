const value = (data: FormData, key: string) => {
  const field = data.get(key);
  return typeof field === "string" ? field.trim() : "";
};
const optional = (data: FormData, key: string) => value(data, key) || null;

export function campaignFormValues(
  data: FormData,
  brandId: string,
  version?: number,
) {
  const salesChannelId = optional(data, "salesChannelId");
  const menuItemIds = data
    .getAll("menuItemIds")
    .filter((item): item is string => typeof item === "string")
    .map((item) => item.trim())
    .filter(Boolean);
  const audienceSegmentCode = optional(data, "audienceSegmentCode");
  const endsAt = optional(data, "endsAt");
  const perCustomerLimit = optional(data, "perCustomerLimit");
  const totalRedemptionLimit = optional(data, "totalRedemptionLimit");
  return {
    brandId,
    ...(salesChannelId === null ? {} : { salesChannelId }),
    code: value(data, "code").toUpperCase(),
    titleEn: value(data, "titleEn"),
    titleAr: value(data, "titleAr"),
    descriptionEn: value(data, "descriptionEn"),
    descriptionAr: value(data, "descriptionAr"),
    promotionType: value(data, "promotionType"),
    discountType: value(data, "discountType"),
    discountValue: value(data, "discountValue"),
    minimumSubtotal: value(data, "minimumSubtotal"),
    priority: Number(value(data, "priority")),
    combinable: data.get("combinable") === "on",
    automaticApply: data.get("automaticApply") === "on",
    menuItemIds,
    audienceType: value(data, "audienceType"),
    ...(audienceSegmentCode === null ? {} : { audienceSegmentCode }),
    conditions: JSON.parse(value(data, "conditions") || "{}") as object,
    effectRules: JSON.parse(value(data, "effectRules") || "{}") as object,
    startsAt: new Date(value(data, "startsAt")).toISOString(),
    ...(endsAt === null ? {} : { endsAt: new Date(endsAt).toISOString() }),
    ...(perCustomerLimit === null
      ? {}
      : { perCustomerLimit: Number(perCustomerLimit) }),
    ...(totalRedemptionLimit === null
      ? {}
      : { totalRedemptionLimit: Number(totalRedemptionLimit) }),
    ...(version === undefined ? {} : { version }),
  };
}
