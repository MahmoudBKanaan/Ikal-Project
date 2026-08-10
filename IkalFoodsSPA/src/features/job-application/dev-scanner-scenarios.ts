/**
 * S-014: Deterministic local/dev scanner scenarios (backend-owned).
 *
 * Source of truth:
 * - `ikal.file.dev-scanner` on local/dev profiles (`DEV_SCANNER_ENABLED`, default AUTO)
 * - DeterministicDevMalwareScannerConfig filename prefixes
 * - docs/controlled/local-development/CONDITIONAL_DEPENDENCIES.md
 *
 * The SPA never invents scan outcomes — it only maps filename conventions for
 * local verification and interprets the real completion receipt.
 */

export type DevScannerScenarioId = 'clean' | 'pending' | 'rejected' | 'failure';

export type DevScannerScenario = Readonly<{
  id: DevScannerScenarioId;
  /** Fake originalFilename prefixes that trigger the outcome when default-outcome=AUTO. */
  filenamePrefixes: readonly string[];
  exampleFilename: string;
  expectedScanStatus: 'CLEAN' | 'PENDING' | 'INFECTED' | 'FAILED';
  expectedFileStatus: 'ACTIVE' | 'PENDING' | 'REJECTED' | 'QUARANTINED';
  usableForApplication: boolean;
}>;

const CLEAN_SCENARIO: DevScannerScenario = Object.freeze({
  id: 'clean',
  filenamePrefixes: Object.freeze([] as string[]),
  exampleFilename: 'candidate-resume.pdf',
  expectedScanStatus: 'CLEAN',
  expectedFileStatus: 'ACTIVE',
  usableForApplication: true,
});

/**
 * Controlled scenarios aligned with the in-process dev scanner (profile-guarded).
 * Outside local/dev, the backend adapter is not active.
 */
export const DEV_SCANNER_SCENARIOS: readonly DevScannerScenario[] = Object.freeze([
  CLEAN_SCENARIO,
  Object.freeze({
    id: 'pending' as const,
    filenamePrefixes: Object.freeze(['pending-']),
    exampleFilename: 'pending-candidate.pdf',
    expectedScanStatus: 'PENDING' as const,
    expectedFileStatus: 'PENDING' as const,
    usableForApplication: false,
  }),
  Object.freeze({
    id: 'rejected' as const,
    filenamePrefixes: Object.freeze(['rejected-', 'infected-']),
    exampleFilename: 'rejected-candidate.pdf',
    expectedScanStatus: 'INFECTED' as const,
    expectedFileStatus: 'REJECTED' as const,
    usableForApplication: false,
  }),
  Object.freeze({
    id: 'failure' as const,
    filenamePrefixes: Object.freeze(['failure-', 'failed-']),
    exampleFilename: 'failure-candidate.pdf',
    expectedScanStatus: 'FAILED' as const,
    expectedFileStatus: 'QUARANTINED' as const,
    usableForApplication: false,
  }),
]);

/**
 * Resolves which controlled scenario a fake filename would hit under AUTO mode.
 * Ordinary names → clean. Does not claim a live scan result.
 */
export function resolveDevScannerScenarioFromFilename(
  originalFilename: string,
): DevScannerScenario {
  const lower = originalFilename.trim().toLowerCase();
  for (const scenario of DEV_SCANNER_SCENARIOS) {
    if (scenario.id === 'clean') continue;
    if (scenario.filenamePrefixes.some((prefix) => lower.startsWith(prefix))) {
      return scenario;
    }
  }
  return CLEAN_SCENARIO;
}

export const DEV_SCANNER_CONFIG_NOTES = Object.freeze({
  propertyPrefix: 'ikal.file.dev-scanner',
  enabledEnv: 'DEV_SCANNER_ENABLED',
  defaultOutcomeEnv: 'DEV_SCANNER_DEFAULT_OUTCOME',
  defaultOutcome: 'AUTO',
  profiles: Object.freeze(['local', 'dev'] as const),
  productionReady: false as const,
});
