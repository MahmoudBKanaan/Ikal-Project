import { useMemo, useRef, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import {
  scopeSelectionLabel,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { loadBranchChoices } from "@features/branch-selector/api";
import { PageMeta } from "@shared/ui/PageMeta";
import { navigateTo } from "@routes/navigation";
import { environment } from "@shared/config/environment";
import { createCashierOrder, loadCashierMenu } from "./api";
import { cashierOrderErrorMessage } from "./create-order-error";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  cartLineKey,
  type CartLine,
  type CashierMenuItem,
  type CashierMenuOption,
  type CashierSelectionGroup,
  cashierPaymentMethods,
  type CashierPaymentMethod,
  type CreatedCashierOrder,
} from "./model";

type OrderType = "DINE_IN" | "PICKUP" | "DRIVE_THROUGH";
interface CashierOutletOption {
  readonly id: string;
  readonly brandId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly brandName: Readonly<{ ar: string; en: string }> | null;
}

export function CashierOrderRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const ar = props.locale === "ar";
  const companyId =
    props.scope.company?.id ?? props.session?.ikalCompanyId ?? "";
  const hasDirectOutletContext = props.scope.outlet !== null;
  const branches = useBackendResource(
    JSON.stringify([
      "cashier-outlets",
      companyId,
      props.scope.brand?.id,
      props.scope.outlet?.id,
    ]),
    (signal) =>
      hasDirectOutletContext
        ? Promise.resolve({ outlets: [], kitchens: [] })
        : companyId
          ? loadBranchChoices(
              props.locale,
              companyId,
              props.scope.brand?.id ?? null,
              signal,
            )
          : Promise.resolve({ outlets: [], kitchens: [] }),
  );
  const outlets = useMemo(() => {
    const discovered =
      branches.kind === "success"
        ? branches.value.outlets
            .filter((outlet) => outlet.status === "ACTIVE")
            .map((outlet) => ({
              id: outlet.id,
              brandId: outlet.brandId,
              name: outlet.name,
              brandName: outlet.brandName,
            }))
        : [];
    if (
      props.scope.outlet === null ||
      discovered.some((outlet) => outlet.id === props.scope.outlet?.id)
    ) {
      return discovered;
    }
    return [
      {
        id: props.scope.outlet.id,
        brandId: props.scope.brand?.id ?? null,
        name: {
          ar: scopeSelectionLabel(props.scope.outlet, "ar", "outlet"),
          en: scopeSelectionLabel(props.scope.outlet, "en", "outlet"),
        },
        brandName:
          props.scope.brand === null
            ? null
            : {
                ar: scopeSelectionLabel(props.scope.brand, "ar", "brand"),
                en: scopeSelectionLabel(props.scope.brand, "en", "brand"),
              },
      },
      ...discovered,
    ];
  }, [branches, props.scope.brand, props.scope.outlet]);
  const [requestedOutletId, setRequestedOutletId] = useState(
    props.scope.outlet?.id ?? "",
  );
  const outletId = outlets.some((outlet) => outlet.id === requestedOutletId)
    ? requestedOutletId
    : (outlets.find((outlet) => outlet.id === props.scope.outlet?.id)?.id ??
      outlets[0]?.id ??
      "");
  const outlet = outlets.find((candidate) => candidate.id === outletId) ?? null;
  const menu = useBackendResource(
    JSON.stringify(["cashier-menu", props.locale, outletId]),
    (signal) =>
      outletId
        ? loadCashierMenu(props.locale, outletId, signal)
        : Promise.resolve(null),
  );
  return (
    <CashierOrderPage
      ar={ar}
      key={outletId}
      locale={props.locale}
      outlets={outlets}
      outlet={outlet}
      outletId={outletId}
      onOutletChange={setRequestedOutletId}
      branchesLoading={branches.kind === "loading"}
      branchDiscoveryFailed={
        branches.kind !== "loading" && branches.kind !== "success"
      }
      menuState={menu}
    />
  );
}

function CashierOrderPage(props: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly outlets: readonly CashierOutletOption[];
  readonly outlet: CashierOutletOption | null;
  readonly outletId: string;
  readonly onOutletChange: (id: string) => void;
  readonly branchesLoading: boolean;
  readonly branchDiscoveryFailed: boolean;
  readonly menuState: ReturnType<
    typeof useBackendResource<Awaited<
      ReturnType<typeof loadCashierMenu>
    > | null>
  >;
}) {
  const { ar } = props;
  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState<string | null>(null);
  const [cart, setCart] = useState<readonly CartLine[]>([]);
  const [customizing, setCustomizing] = useState<CashierMenuItem | null>(null);
  const [customSelections, setCustomSelections] = useState<
    Readonly<Record<string, readonly string[]>>
  >({});
  const [customQuantity, setCustomQuantity] = useState(1);
  const [customError, setCustomError] = useState<string | null>(null);
  const [orderType, setOrderType] = useState<OrderType>("DINE_IN");
  const [paymentMethod, setPaymentMethod] =
    useState<CashierPaymentMethod>("CASH");
  const [customerName, setCustomerName] = useState("");
  const [customerPhone, setCustomerPhone] = useState("");
  const [customerEmail, setCustomerEmail] = useState("");
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submissionError, setSubmissionError] = useState<string | null>(null);
  const [created, setCreated] = useState<CreatedCashierOrder | null>(null);
  const submissionAttempt = useRef<{
    readonly fingerprint: string;
    readonly idempotencyKey: string;
  } | null>(null);
  const menu =
    props.menuState.kind === "success" ? props.menuState.value : null;

  const visibleItems = (menu?.items ?? []).filter((item) => {
    const query = search.trim().toLocaleLowerCase(props.locale);
    return (
      (categoryId === null || item.categoryId === categoryId) &&
      (query.length === 0 ||
        item.name.toLocaleLowerCase(props.locale).includes(query) ||
        item.description?.toLocaleLowerCase(props.locale).includes(query))
    );
  });
  const itemCount = cart.reduce((sum, line) => sum + line.quantity, 0);
  const estimate = cart.reduce(
    (sum, line) => sum + line.unitEstimate * line.quantity,
    0,
  );
  const currency = cart[0]?.item.currency ?? menu?.items[0]?.currency ?? "SAR";

  if (created !== null) {
    return <CreatedOrderView ar={ar} locale={props.locale} order={created} />;
  }

  const openItem = (item: CashierMenuItem) => {
    const groups = [...item.modifierGroups, ...item.specifications];
    if (groups.length === 0) {
      addLine(item, [], [], 1, [], Number(item.price));
      return;
    }
    const defaults = Object.fromEntries(
      groups.map((group) => [
        group.id,
        group.options
          .filter((option) => option.defaultOption === true)
          .map((option) => option.id),
      ]),
    );
    setCustomSelections(defaults);
    setCustomQuantity(1);
    setCustomError(null);
    setCustomizing(item);
  };

  const addLine = (
    item: CashierMenuItem,
    modifierIds: readonly string[],
    specificationOptionIds: readonly string[],
    quantity: number,
    selectionNames: readonly string[],
    unitEstimate: number,
  ) => {
    const key = cartLineKey(item.id, modifierIds, specificationOptionIds);
    setCart((current) => {
      const existing = current.find((line) => line.key === key);
      if (existing === undefined) {
        return [
          ...current,
          {
            key,
            item,
            quantity,
            modifierIds,
            specificationOptionIds,
            selectionNames,
            unitEstimate,
          },
        ];
      }
      return current.map((line) =>
        line.key === key
          ? { ...line, quantity: Math.min(99, line.quantity + quantity) }
          : line,
      );
    });
  };

  const confirmCustomization = () => {
    if (customizing === null) return;
    const allGroups = [
      ...customizing.modifierGroups,
      ...customizing.specifications,
    ];
    const invalid = allGroups.find((group) => {
      const count = customSelections[group.id]?.length ?? 0;
      return count < group.minSelections || count > group.maxSelections;
    });
    if (invalid !== undefined) {
      setCustomError(
        ar
          ? `اختر من ${String(invalid.minSelections)} إلى ${String(invalid.maxSelections)} من ${invalid.name}`
          : `Choose ${String(invalid.minSelections)}–${String(invalid.maxSelections)} from ${invalid.name}`,
      );
      return;
    }
    const modifierIds = selectedIds(
      customizing.modifierGroups,
      customSelections,
    );
    const specificationOptionIds = selectedIds(
      customizing.specifications,
      customSelections,
    );
    const selectedOptions = selectedOptionValues(allGroups, customSelections);
    const unitEstimate =
      Number(customizing.price) +
      selectedOptions.reduce(
        (sum, option) => sum + Number(option.priceDelta),
        0,
      );
    addLine(
      customizing,
      modifierIds,
      specificationOptionIds,
      customQuantity,
      selectedOptions.map((option) => option.name),
      unitEstimate,
    );
    setCustomizing(null);
  };

  const submit = async () => {
    if (
      props.outlet === null ||
      menu === null ||
      cart.length === 0 ||
      submitting
    )
      return;
    const hasAnyContact = Boolean(
      customerName.trim() || customerPhone.trim() || customerEmail.trim(),
    );
    if (hasAnyContact && (!customerName.trim() || !customerPhone.trim())) {
      setSubmissionError(
        ar
          ? "الاسم ورقم الهاتف مطلوبان عند إضافة بيانات العميل."
          : "Customer name and phone are both required when adding contact details.",
      );
      return;
    }
    setSubmitting(true);
    setSubmissionError(null);
    try {
      const request = {
        brandId: menu.brandId,
        outletId: props.outlet.id,
        orderType,
        paymentMethod,
        customerName: customerName.trim() || null,
        customerPhone: customerPhone.trim() || null,
        customerEmail: customerEmail.trim() || null,
        customerNote: note.trim() || null,
        items: cart.map((line) => ({
          menuItemId: line.item.id,
          quantity: line.quantity,
          modifierIds: line.modifierIds,
          specificationOptionIds: line.specificationOptionIds,
        })),
      } as const;
      const fingerprint = JSON.stringify(request);
      const idempotencyKey =
        submissionAttempt.current?.fingerprint === fingerprint
          ? submissionAttempt.current.idempotencyKey
          : crypto.randomUUID();
      submissionAttempt.current = { fingerprint, idempotencyKey };
      const order = await createCashierOrder(
        props.locale,
        request,
        idempotencyKey,
      );
      setCreated(order);
    } catch (error) {
      setSubmissionError(cashierOrderErrorMessage(error, props.locale));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section
      className="cashier-order-page"
      aria-labelledby="cashier-order-title"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الطلبات", "طلب جديد"]
            : ["Home", "Orders", "New order"]
        }
        title={ar ? "إنشاء طلب" : "Create New Order"}
      />
      <header className="cashier-order-header">
        <div>
          <button
            className="cashier-back-button"
            type="button"
            onClick={() => {
              navigateTo("/orders");
            }}
          >
            <span aria-hidden="true">{ar ? "→" : "←"}</span>
            {ar ? "الطلبات" : "Orders"}
          </button>
          <h1 id="cashier-order-title">
            {ar ? "إنشاء طلب جديد" : "Create New Order"}
          </h1>
          <p>{ar ? "نقطة بيع داخل الفرع" : "In-outlet cashier order"}</p>
        </div>
        <label className="cashier-outlet-field">
          <span>{ar ? "الفرع" : "Outlet"}</span>
          <select
            value={props.outletId}
            disabled={props.branchesLoading || props.outlets.length === 0}
            onChange={(event) => {
              props.onOutletChange(event.currentTarget.value);
            }}
          >
            {props.outlets.length === 0 ? (
              <option value="">
                {ar ? "لا توجد فروع متاحة" : "No available outlets"}
              </option>
            ) : null}
            {props.outlets.map((outlet) => (
              <option key={outlet.id} value={outlet.id}>
                {outlet.name[props.locale]}
                {outlet.brandName === null
                  ? ""
                  : ` · ${outlet.brandName[props.locale]}`}
              </option>
            ))}
          </select>
        </label>
      </header>

      <div className="cashier-order-layout">
        <section className="cashier-menu-panel">
          <div className="cashier-menu-tools">
            <div className="cashier-search" role="search">
              <svg
                className="cashier-search-icon"
                aria-hidden="true"
                viewBox="0 0 24 24"
              >
                <path d="M9.5 3a6.5 6.5 0 1 0 3.98 11.64L18.85 20 20 18.85l-5.36-5.37A6.5 6.5 0 0 0 9.5 3Zm0 1.75a4.75 4.75 0 1 1 0 9.5 4.75 4.75 0 0 1 0-9.5Z" />
              </svg>
              <input
                className="cashier-search-input"
                type="search"
                value={search}
                placeholder={ar ? "ابحث في القائمة" : "Search the menu"}
                aria-label={ar ? "ابحث في القائمة" : "Search the menu"}
                onChange={(event) => {
                  setSearch(event.currentTarget.value);
                }}
              />
              {search ? (
                <button
                  className="cashier-search-clear"
                  type="button"
                  aria-label={ar ? "مسح البحث" : "Clear search"}
                  onClick={() => {
                    setSearch("");
                  }}
                >
                  <svg aria-hidden="true" viewBox="0 0 24 24">
                    <path d="m6.4 5.2 5.6 5.6 5.6-5.6 1.2 1.2-5.6 5.6 5.6 5.6-1.2 1.2-5.6-5.6-5.6 5.6-1.2-1.2 5.6-5.6-5.6-5.6 1.2-1.2Z" />
                  </svg>
                </button>
              ) : null}
            </div>
            <span className="cashier-menu-count">
              {ar
                ? `${String(visibleItems.length)} صنف`
                : `${String(visibleItems.length)} items`}
            </span>
          </div>
          {menu !== null ? (
            <div
              className="cashier-category-chips"
              aria-label={ar ? "فئات القائمة" : "Menu categories"}
            >
              <button
                className={categoryId === null ? "is-selected" : ""}
                type="button"
                onClick={() => {
                  setCategoryId(null);
                }}
              >
                {ar ? "الكل" : "All"}
              </button>
              {menu.categories.map((category) => (
                <button
                  className={categoryId === category.id ? "is-selected" : ""}
                  key={category.id}
                  type="button"
                  onClick={() => {
                    setCategoryId(category.id);
                  }}
                >
                  {category.name}
                </button>
              ))}
            </div>
          ) : null}
          {props.menuState.kind === "loading" || props.branchesLoading ? (
            <MenuSkeleton />
          ) : props.branchDiscoveryFailed ||
            props.menuState.kind !== "success" ? (
            <div className="cashier-empty-state" role="alert">
              <span aria-hidden="true">!</span>
              <h2>{ar ? "تعذر تحميل القائمة" : "Menu unavailable"}</h2>
              <p>
                {ar
                  ? "تحقق من نطاق الفرع والصلاحيات."
                  : "Check the outlet scope and permissions."}
              </p>
            </div>
          ) : props.outlet === null ? (
            <div className="cashier-empty-state" role="alert">
              <span aria-hidden="true">!</span>
              <h2>{ar ? "تعذر تحديد الفرع" : "Outlet context unavailable"}</h2>
              <p>
                {ar
                  ? "اختر نطاق فرع مخول ثم أعد فتح الصفحة."
                  : "Select an authorized outlet scope, then reopen this page."}
              </p>
            </div>
          ) : menu === null || menu.items.length === 0 ? (
            <div className="cashier-empty-state" role="status">
              <span aria-hidden="true">◇</span>
              <h2>{ar ? "لا توجد أصناف متاحة" : "No sellable items"}</h2>
              <p>
                {ar
                  ? "لا توجد أصناف متاحة ومسعّرة لهذا الفرع حاليًا."
                  : "No currently available, priced items exist for this outlet."}
              </p>
            </div>
          ) : visibleItems.length === 0 ? (
            <p className="cashier-no-results" role="status">
              {ar ? "لا توجد نتائج مطابقة." : "No matching items."}
            </p>
          ) : (
            <div className="cashier-menu-grid">
              {visibleItems.map((item) => (
                <MenuCard
                  key={item.id}
                  item={item}
                  locale={props.locale}
                  ar={ar}
                  onAdd={() => {
                    openItem(item);
                  }}
                />
              ))}
            </div>
          )}
        </section>

        <aside
          className="cashier-cart-panel"
          aria-label={ar ? "الطلب الحالي" : "Current order"}
        >
          <div className="cashier-cart-title">
            <div>
              <h2>{ar ? "الطلب الحالي" : "Current order"}</h2>
              <p>
                {props.outlet?.name[props.locale] ??
                  (ar ? "اختر فرعًا" : "Select an outlet")}
              </p>
            </div>
            <span>{itemCount}</span>
          </div>
          <div
            className="cashier-segmented"
            role="radiogroup"
            aria-label={ar ? "نوع الطلب" : "Order type"}
          >
            {(["DINE_IN", "PICKUP", "DRIVE_THROUGH"] as const).map((value) => (
              <button
                aria-checked={orderType === value}
                className={orderType === value ? "is-selected" : ""}
                key={value}
                role="radio"
                type="button"
                onClick={() => {
                  setOrderType(value);
                }}
              >
                {orderTypeLabel(value, ar)}
              </button>
            ))}
          </div>
          {cart.length === 0 ? (
            <div className="cashier-cart-empty">
              <span aria-hidden="true">🛍</span>
              <strong>{ar ? "الطلب فارغ" : "Your order is empty"}</strong>
              <p>
                {ar
                  ? "اختر صنفًا من القائمة للبدء."
                  : "Select an item from the menu to begin."}
              </p>
            </div>
          ) : (
            <ul className="cashier-cart-lines">
              {cart.map((line) => (
                <li key={line.key}>
                  <div className="cashier-cart-line-heading">
                    <strong>{line.item.name}</strong>
                    <button
                      aria-label={
                        ar
                          ? `حذف ${line.item.name}`
                          : `Remove ${line.item.name}`
                      }
                      type="button"
                      onClick={() => {
                        setCart((current) =>
                          current.filter((value) => value.key !== line.key),
                        );
                      }}
                    >
                      ×
                    </button>
                  </div>
                  {line.selectionNames.length > 0 ? (
                    <small>{line.selectionNames.join(" · ")}</small>
                  ) : null}
                  <div className="cashier-cart-line-footer">
                    <QuantityControl
                      ar={ar}
                      value={line.quantity}
                      onChange={(quantity) => {
                        setCart((current) =>
                          current.map((value) =>
                            value.key === line.key
                              ? { ...value, quantity }
                              : value,
                          ),
                        );
                      }}
                    />
                    <strong>
                      {formatCurrencyAmount(
                        (line.unitEstimate * line.quantity).toFixed(4),
                        line.item.currency,
                        props.locale,
                      )}
                    </strong>
                  </div>
                </li>
              ))}
            </ul>
          )}
          <details className="cashier-customer-details">
            <summary>
              {ar ? "بيانات العميل (اختياري)" : "Customer details (optional)"}
            </summary>
            <div>
              <label>
                <span>{ar ? "الاسم" : "Name"}</span>
                <input
                  value={customerName}
                  maxLength={255}
                  onChange={(event) => {
                    setCustomerName(event.currentTarget.value);
                  }}
                />
              </label>
              <label>
                <span>{ar ? "الهاتف" : "Phone"}</span>
                <input
                  value={customerPhone}
                  maxLength={50}
                  inputMode="tel"
                  onChange={(event) => {
                    setCustomerPhone(event.currentTarget.value);
                  }}
                />
              </label>
              <label>
                <span>{ar ? "البريد الإلكتروني" : "Email"}</span>
                <input
                  value={customerEmail}
                  maxLength={255}
                  type="email"
                  onChange={(event) => {
                    setCustomerEmail(event.currentTarget.value);
                  }}
                />
              </label>
              <label>
                <span>{ar ? "ملاحظة الطلب" : "Order note"}</span>
                <textarea
                  value={note}
                  maxLength={1000}
                  rows={2}
                  onChange={(event) => {
                    setNote(event.currentTarget.value);
                  }}
                />
              </label>
            </div>
          </details>
          <fieldset className="cashier-payment-methods">
            <legend>{ar ? "طريقة الدفع" : "Payment method"}</legend>
            {cashierPaymentMethods.map((method) => (
              <label
                className={paymentMethod === method ? "is-selected" : ""}
                key={method}
              >
                <input
                  type="radio"
                  name="payment-method"
                  checked={paymentMethod === method}
                  onChange={() => {
                    setPaymentMethod(method);
                  }}
                />
                <span aria-hidden="true">
                  {method === "CASH" ? "ر.س" : "M"}
                </span>
                <strong>{paymentLabel(method, ar)}</strong>
              </label>
            ))}
          </fieldset>
          <div className="cashier-cart-total">
            <span>{ar ? "الإجمالي التقديري" : "Estimated total"}</span>
            <strong>
              {formatCurrencyAmount(
                estimate.toFixed(4),
                currency,
                props.locale,
              )}
            </strong>
            <small>
              {ar
                ? "يحسب الخادم السعر النهائي والضريبة عند الإنشاء."
                : "Final price and tax are calculated by the server at creation."}
            </small>
          </div>
          {submissionError !== null ? (
            <p className="cashier-submit-error" role="alert">
              {submissionError}
            </p>
          ) : null}
          <button
            className="cashier-submit-button"
            type="button"
            disabled={cart.length === 0 || props.outlet === null || submitting}
            onClick={() => void submit()}
          >
            {submitting
              ? ar
                ? "جارٍ إنشاء الطلب…"
                : "Creating order…"
              : ar
                ? "إنشاء الطلب وبدء الفاتورة"
                : "Create order & initiate bill"}
          </button>
        </aside>
      </div>

      {customizing !== null ? (
        <div
          className="cashier-customization-backdrop"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setCustomizing(null);
          }}
        >
          <section
            className="cashier-customization-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="customization-title"
          >
            <header>
              <div>
                <span>{ar ? "تخصيص الصنف" : "Customize item"}</span>
                <h2 id="customization-title">{customizing.name}</h2>
              </div>
              <button
                className="cashier-customization-close"
                aria-label={ar ? "إغلاق" : "Close"}
                type="button"
                onClick={() => {
                  setCustomizing(null);
                }}
              >
                ×
              </button>
            </header>
            <div className="cashier-customization-content">
              {[
                ...customizing.modifierGroups,
                ...customizing.specifications,
              ].map((group) => (
                <SelectionGroup
                  ar={ar}
                  currency={customizing.currency}
                  group={group}
                  key={group.id}
                  locale={props.locale}
                  selected={customSelections[group.id] ?? []}
                  onChange={(selected) => {
                    setCustomSelections((current) => ({
                      ...current,
                      [group.id]: selected,
                    }));
                  }}
                />
              ))}
            </div>
            {customError !== null ? (
              <p className="cashier-submit-error" role="alert">
                {customError}
              </p>
            ) : null}
            <footer>
              <QuantityControl
                ar={ar}
                value={customQuantity}
                onChange={setCustomQuantity}
              />
              <button
                className="cashier-submit-button"
                type="button"
                onClick={confirmCustomization}
              >
                {ar ? "إضافة إلى الطلب" : "Add to order"}
              </button>
            </footer>
          </section>
        </div>
      ) : null}
    </section>
  );
}

function MenuCard(props: {
  readonly item: CashierMenuItem;
  readonly locale: "ar" | "en";
  readonly ar: boolean;
  readonly onAdd: () => void;
}) {
  const image =
    props.item.imageUrl === null
      ? null
      : new URL(props.item.imageUrl, environment.apiBaseUrl).toString();
  return (
    <article className="cashier-menu-card">
      <div className="cashier-menu-image">
        {image === null ? (
          <span aria-hidden="true">◇</span>
        ) : (
          <img
            src={image}
            alt=""
            loading="lazy"
            onError={(event) => {
              event.currentTarget.hidden = true;
            }}
          />
        )}
      </div>
      <div className="cashier-menu-card-body">
        <h3>{props.item.name}</h3>
        {props.item.description !== null ? (
          <p>{props.item.description}</p>
        ) : null}
        <div>
          <strong>
            {formatCurrencyAmount(
              props.item.price,
              props.item.currency,
              props.locale,
            )}
          </strong>
          <button type="button" onClick={props.onAdd}>
            {props.ar ? "إضافة" : "Add"}
            <span aria-hidden="true">＋</span>
          </button>
        </div>
      </div>
    </article>
  );
}

function SelectionGroup(props: {
  readonly ar: boolean;
  readonly currency: string;
  readonly group: CashierSelectionGroup;
  readonly locale: "ar" | "en";
  readonly selected: readonly string[];
  readonly onChange: (ids: readonly string[]) => void;
}) {
  const single = props.group.maxSelections === 1;
  const titleId = `cashier-selection-title-${props.group.id}`;
  return (
    <section
      aria-labelledby={titleId}
      className="cashier-selection-group"
      role="group"
    >
      <div className="cashier-selection-heading">
        <span className="cashier-selection-title" id={titleId}>
          {props.group.name}
        </span>
        <span className="cashier-selection-requirement">
          {props.group.required
            ? props.ar
              ? "مطلوب"
              : "Required"
            : props.ar
              ? "اختياري"
              : "Optional"}
        </span>
      </div>
      <small>
        {props.ar
          ? `اختر حتى ${String(props.group.maxSelections)}`
          : `Choose up to ${String(props.group.maxSelections)}`}
      </small>
      {props.group.options.map((option) => {
        const checked = props.selected.includes(option.id);
        const disabled =
          !single &&
          !checked &&
          props.selected.length >= props.group.maxSelections;
        return (
          <label
            className="cashier-selection-option"
            data-disabled={disabled ? "true" : "false"}
            data-selected={checked ? "true" : "false"}
            key={option.id}
          >
            <input
              type={single ? "radio" : "checkbox"}
              name={props.group.id}
              checked={checked}
              disabled={disabled}
              onChange={() => {
                if (single) props.onChange([option.id]);
                else if (checked)
                  props.onChange(
                    props.selected.filter((id) => id !== option.id),
                  );
                else if (props.selected.length < props.group.maxSelections)
                  props.onChange([...props.selected, option.id]);
              }}
            />
            <span
              aria-hidden="true"
              className={`cashier-selection-control ${single ? "cashier-selection-radio" : "cashier-selection-checkbox"}`}
            />
            <span className="cashier-selection-option-name">{option.name}</span>
            {Number(option.priceDelta) !== 0 ? (
              <em>
                +
                {formatCurrencyAmount(
                  option.priceDelta,
                  props.currency,
                  props.locale,
                )}
              </em>
            ) : null}
          </label>
        );
      })}
    </section>
  );
}

function QuantityControl(props: {
  readonly ar: boolean;
  readonly value: number;
  readonly onChange: (value: number) => void;
}) {
  return (
    <div
      className="cashier-quantity"
      aria-label={props.ar ? "الكمية" : "Quantity"}
    >
      <button
        aria-label={props.ar ? "تقليل" : "Decrease"}
        type="button"
        disabled={props.value <= 1}
        onClick={() => {
          props.onChange(Math.max(1, props.value - 1));
        }}
      >
        −
      </button>
      <output>{props.value}</output>
      <button
        aria-label={props.ar ? "زيادة" : "Increase"}
        type="button"
        disabled={props.value >= 99}
        onClick={() => {
          props.onChange(Math.min(99, props.value + 1));
        }}
      >
        ＋
      </button>
    </div>
  );
}

function CreatedOrderView(props: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly order: CreatedCashierOrder;
}) {
  return (
    <section
      className="cashier-created-order"
      aria-labelledby="created-order-title"
    >
      <PageMeta
        breadcrumbs={
          props.ar ? ["الطلبات", "تم الإنشاء"] : ["Orders", "Created"]
        }
        title={props.ar ? "تم إنشاء الطلب" : "Order created"}
      />
      <div className="cashier-success-icon" aria-hidden="true">
        ✓
      </div>
      <p>
        {props.ar
          ? "تم إنشاء الطلب وبدء الفاتورة بنجاح"
          : "The order was created and the bill was initiated"}
      </p>
      <p
        className={`cashier-bill-print-status cashier-bill-print-status--${props.order.billPrint?.status.toLocaleLowerCase() ?? "unknown"}`}
        role="status"
      >
        {billPrintMessage(props.order, props.ar)}
      </p>
      <h1 id="created-order-title">
        <bdi>{props.order.orderNumber}</bdi>
      </h1>
      <dl>
        <div>
          <dt>{props.ar ? "حالة الطلب" : "Order status"}</dt>
          <dd>{operationalValueLabel(props.order.status, props.ar)}</dd>
        </div>
        <div>
          <dt>{props.ar ? "حالة الدفع" : "Payment status"}</dt>
          <dd>
            {props.order.payment?.status
              ? operationalValueLabel(props.order.payment.status, props.ar)
              : props.ar
                ? "لا يوجد دفع"
                : "No payment"}
          </dd>
        </div>
        <div>
          <dt>{props.ar ? "الضريبة" : "Tax"}</dt>
          <dd>
            {formatCurrencyAmount(
              props.order.taxTotal,
              props.order.currency,
              props.locale,
            )}
          </dd>
        </div>
        <div>
          <dt>{props.ar ? "الإجمالي النهائي" : "Final total"}</dt>
          <dd>
            {formatCurrencyAmount(
              props.order.grandTotal,
              props.order.currency,
              props.locale,
            )}
          </dd>
        </div>
      </dl>
      <div className="cashier-created-order-actions">
        <button
          className="cashier-submit-button"
          type="button"
          onClick={() => {
            navigateTo(`/orders/${props.order.id}`);
          }}
        >
          {props.ar ? "عرض الطلب" : "View order"}
        </button>
        <button
          className="cashier-secondary-button"
          type="button"
          onClick={() => {
            window.location.reload();
          }}
        >
          {props.ar ? "إنشاء طلب آخر" : "Create another order"}
        </button>
        <button
          className="cashier-text-button"
          type="button"
          onClick={() => {
            navigateTo("/orders");
          }}
        >
          {props.ar ? "العودة إلى الطلبات" : "Back to orders"}
        </button>
      </div>
    </section>
  );
}

function MenuSkeleton() {
  return (
    <div
      className="cashier-menu-grid"
      aria-busy="true"
      aria-label="Loading menu"
    >
      {Array.from({ length: 6 }, (_, index) => (
        <div className="cashier-menu-skeleton" key={index}>
          <span />
          <i />
          <i />
        </div>
      ))}
    </div>
  );
}

function selectedIds(
  groups: readonly CashierSelectionGroup[],
  values: Readonly<Record<string, readonly string[]>>,
): readonly string[] {
  return groups.flatMap((group) => values[group.id] ?? []);
}
function selectedOptionValues(
  groups: readonly CashierSelectionGroup[],
  values: Readonly<Record<string, readonly string[]>>,
): readonly CashierMenuOption[] {
  const ids = new Set(groups.flatMap((group) => values[group.id] ?? []));
  return groups
    .flatMap((group) => group.options)
    .filter((option) => ids.has(option.id));
}
function orderTypeLabel(value: OrderType, ar: boolean): string {
  if (value === "DINE_IN") return ar ? "محلي" : "Dine in";
  if (value === "PICKUP") return ar ? "استلام" : "Pickup";
  return ar ? "سيارة" : "Drive-through";
}

function billPrintMessage(order: CreatedCashierOrder, ar: boolean): string {
  if (order.billPrint === null) {
    return ar
      ? "تم إنشاء الطلب. تعذر تأكيد حالة طباعة الفاتورة؛ لا تُعد إرسال الطلب."
      : "The order was created. Bill printing status could not be confirmed; do not submit the order again.";
  }
  const printer = order.billPrint.printerName;
  if (order.billPrint.status === "PRINTED") {
    return ar
      ? `تمت طباعة الفاتورة الحرارية${printer === null ? "" : ` على ${printer}`}.`
      : `The thermal bill was printed${printer === null ? "" : ` on ${printer}`}.`;
  }
  if (
    order.billPrint.status === "QUEUED" ||
    order.billPrint.status === "RETRYING"
  ) {
    return ar
      ? `تم إنشاء الفاتورة الحرارية وستُطبع تلقائيًا${printer === null ? "" : ` على ${printer}`}.`
      : `The thermal bill was created and will print automatically${printer === null ? "" : ` on ${printer}`}.`;
  }
  return ar
    ? "تم إنشاء الفاتورة. اختر طابعة الفرع الافتراضية وفعّلها من الإعدادات لتُطبع تلقائيًا."
    : "The bill was created. Select and enable the outlet's default printer in Settings and it will print automatically.";
}

function paymentLabel(value: CashierPaymentMethod, ar: boolean): string {
  if (value === "CASH") return ar ? "نقدي" : "Cash";
  return ar ? "مدى" : "Mada";
}

export default CashierOrderRuntimePage;
