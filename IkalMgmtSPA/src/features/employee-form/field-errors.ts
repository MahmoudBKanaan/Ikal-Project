import type { ApiError, ApiLocale } from "@shared/api/contracts/api-response";
import { mapServerFormErrors } from "@shared/forms/server-errors";

export const employeeFormFieldIds = Object.freeze({
  employeeNumber: "employee-number",
  fullNameEn: "employee-name-en",
  fullNameAr: "employee-name-ar",
  phone: "employee-phone",
  email: "employee-email",
  hireDate: "employee-hire-date",
  legalEntityId: "employee-legal-entity",
  brandId: "employee-brand",
});

export function mapEmployeeFormErrors(error: ApiError, locale: ApiLocale) {
  return mapServerFormErrors(error, locale, employeeFormFieldIds);
}
