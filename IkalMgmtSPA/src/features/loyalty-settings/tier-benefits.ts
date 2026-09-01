export type TierBenefits = Readonly<Record<string, unknown>>;

const value = (data: FormData, name: string): string => {
  const entry = data.get(name);
  return typeof entry === "string" ? entry.trim() : "";
};

function optionalNumber(
  data: FormData,
  name: string,
  minimum: number,
  maximum: number,
): number | undefined {
  const raw = value(data, name);
  if (raw === "") return undefined;
  const parsed = Number(raw);
  if (!Number.isFinite(parsed) || parsed < minimum || parsed > maximum) {
    throw new TypeError(
      `${name} must be between ${String(minimum)} and ${String(maximum)}`,
    );
  }
  return parsed;
}

function optionalBoolean(data: FormData, name: string): boolean | undefined {
  const raw = value(data, name);
  if (raw === "") return undefined;
  if (raw === "true") return true;
  if (raw === "false") return false;
  throw new TypeError(`${name} must be a boolean`);
}

function optionalInteger(
  data: FormData,
  name: string,
  minimum: number,
  maximum: number,
): number | undefined {
  const parsed = optionalNumber(data, name, minimum, maximum);
  if (parsed !== undefined && !Number.isInteger(parsed)) {
    throw new TypeError(`${name} must be a whole number`);
  }
  return parsed;
}

export function buildTierBenefits(data: FormData): TierBenefits {
  const benefits: Record<string, unknown> = {};
  const pointsMultiplier = optionalNumber(data, "pointsMultiplier", 1, 10);
  const orderDiscountPercent = optionalNumber(
    data,
    "orderDiscountPercent",
    0,
    100,
  );
  const birthdayBonusPoints = optionalInteger(
    data,
    "birthdayBonusPoints",
    0,
    1_000_000,
  );
  const freeDelivery = optionalBoolean(data, "freeDelivery");
  const exclusiveOffers = optionalBoolean(data, "exclusiveOffers");
  const prioritySupport = optionalBoolean(data, "prioritySupport");
  const descriptionEn = value(data, "benefitDescriptionEn");
  const descriptionAr = value(data, "benefitDescriptionAr");

  if (pointsMultiplier !== undefined)
    benefits["pointsMultiplier"] = pointsMultiplier;
  if (orderDiscountPercent !== undefined)
    benefits["orderDiscountPercent"] = orderDiscountPercent;
  if (birthdayBonusPoints !== undefined)
    benefits["birthdayBonusPoints"] = birthdayBonusPoints;
  if (freeDelivery !== undefined) benefits["freeDelivery"] = freeDelivery;
  if (exclusiveOffers !== undefined)
    benefits["exclusiveOffers"] = exclusiveOffers;
  if (prioritySupport !== undefined)
    benefits["prioritySupport"] = prioritySupport;
  if (descriptionEn !== "") benefits["descriptionEn"] = descriptionEn;
  if (descriptionAr !== "") benefits["descriptionAr"] = descriptionAr;
  return Object.freeze(benefits);
}

export function tierBenefitLabels(
  benefits: Readonly<Record<string, unknown>>,
  ar: boolean,
): readonly string[] {
  const labels: string[] = [];
  if (typeof benefits["pointsMultiplier"] === "number") {
    labels.push(
      ar
        ? `مضاعف نقاط ×${String(benefits["pointsMultiplier"])}`
        : `${String(benefits["pointsMultiplier"])}× points multiplier`,
    );
  }
  if (typeof benefits["orderDiscountPercent"] === "number") {
    labels.push(
      ar
        ? `خصم ${String(benefits["orderDiscountPercent"])}٪`
        : `${String(benefits["orderDiscountPercent"])}% order discount`,
    );
  }
  const birthdayBonusPoints = benefits["birthdayBonusPoints"];
  if (typeof birthdayBonusPoints === "number") {
    labels.push(
      ar
        ? `${String(birthdayBonusPoints)} نقطة مكافأة ميلاد`
        : `${String(birthdayBonusPoints)} birthday bonus points`,
    );
  }
  if (benefits["freeDelivery"] === true)
    labels.push(ar ? "توصيل مجاني" : "Free delivery");
  if (benefits["exclusiveOffers"] === true)
    labels.push(ar ? "عروض حصرية" : "Exclusive offers");
  if (benefits["prioritySupport"] === true)
    labels.push(ar ? "دعم بأولوية" : "Priority support");
  const description =
    benefits[ar ? "descriptionAr" : "descriptionEn"] ??
    benefits[ar ? "descriptionEn" : "descriptionAr"];
  if (typeof description === "string" && description.trim() !== "")
    labels.push(description);
  return Object.freeze(labels);
}
