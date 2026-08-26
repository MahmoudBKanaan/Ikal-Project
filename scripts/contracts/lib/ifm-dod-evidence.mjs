/** KB §64 Client Definition of Done evidence classification. */

export const SYNTHETIC_DIR = "IkalMgmtSPA/e2e/";
export const REAL_BACKEND_DIR = "IkalMgmtSPA/e2e-real/";

/**
 * Screens that already have a real-backend Playwright spec touching the
 * screen's API or authenticated route. Mapping is not Client DoD satisfaction.
 */
export const REAL_BACKEND_E2E_FILES = Object.fromEntries(
  Array.from({ length: 48 }, (_, index) => [
    `IFM-${String(index + 1).padStart(2, "0")}`,
    ["IkalMgmtSPA/e2e-real/ifm-bilingual-workflows.spec.ts"],
  ]),
);

export function isSyntheticPath(file) {
  return file.startsWith(SYNTHETIC_DIR) && !file.startsWith(REAL_BACKEND_DIR);
}

export function isRealBackendPath(file) {
  return file.startsWith(REAL_BACKEND_DIR);
}

export function classifyScreen(screen) {
  const n = String(screen.id).slice(4);
  const listed = screen.e2eFiles ?? [];
  const syntheticFiles = listed.filter((file) => isSyntheticPath(file));
  const mappedReal = REAL_BACKEND_E2E_FILES[screen.id] ?? [];
  const e2eFiles =
    mappedReal.length > 0 ? mappedReal : listed.filter(isRealBackendPath);
  const dodEvidenceClass =
    e2eFiles.length > 0
      ? "real-backend-mapped"
      : syntheticFiles.length > 0
        ? "synthetic-only"
        : "missing";

  return {
    ...screen,
    syntheticTestIds: syntheticFiles.length > 0 ? [`IFM-SYN-${n}`] : [],
    syntheticFiles,
    e2eTestIds: e2eFiles.length > 0 ? [`IFM-E2E-${n}`] : [],
    e2eFiles,
    dodEvidenceClass,
    clientDodSatisfied: false,
  };
}

export function buildDodEvidenceReport(
  screens,
  { commit = "", generatedAt = "" } = {},
) {
  const rows = screens.map((screen) => {
    const classified =
      screen.dodEvidenceClass === undefined ? classifyScreen(screen) : screen;
    return {
      id: classified.id,
      title: classified.title,
      dodEvidenceClass: classified.dodEvidenceClass,
      syntheticTestIds: classified.syntheticTestIds,
      syntheticFiles: classified.syntheticFiles,
      e2eTestIds: classified.e2eTestIds,
      e2eFiles: classified.e2eFiles,
      clientDodSatisfied: false,
      reason:
        classified.dodEvidenceClass === "real-backend-mapped"
          ? "Real-backend specs are mapped but KB §64 still requires executed Arabic/English real-backend E2E. A synthetic suite pass does not satisfy this row."
          : classified.dodEvidenceClass === "synthetic-only"
            ? "Only synthetic Vitest/Playwright chrome coverage exists. Synthetic passes never satisfy Client Definition of Done."
            : "No synthetic or real-backend automated screen evidence is recorded.",
    };
  });

  const counts = {
    screens: rows.length,
    syntheticOnly: rows.filter(
      (row) => row.dodEvidenceClass === "synthetic-only",
    ).length,
    realBackendMapped: rows.filter(
      (row) => row.dodEvidenceClass === "real-backend-mapped",
    ).length,
    missing: rows.filter((row) => row.dodEvidenceClass === "missing").length,
    clientDodSatisfied: rows.filter((row) => row.clientDodSatisfied).length,
  };

  return {
    generatedAt,
    commit,
    authority: "Knowledge Base v3.1 §54, §62, §64",
    rule: "Synthetic component tests and synthetic Playwright (IkalMgmtSPA/e2e) must not satisfy an IFM Client Definition of Done row. Only executed real-backend E2E (IkalMgmtSPA/e2e-real) may.",
    suites: {
      "pnpm test": { class: "synthetic", maySatisfyClientDod: false },
      "pnpm test:e2e:synthetic": {
        class: "synthetic",
        maySatisfyClientDod: false,
      },
      "pnpm test:e2e:a11y": { class: "synthetic", maySatisfyClientDod: false },
      "pnpm test:e2e:real": {
        class: "real-backend",
        maySatisfyClientDod: true,
      },
    },
    counts,
    screens: rows,
  };
}
