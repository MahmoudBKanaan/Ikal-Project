import {
  DEV_SCANNER_CONFIG_NOTES,
  DEV_SCANNER_SCENARIOS,
  resolveDevScannerScenarioFromFilename,
} from './dev-scanner-scenarios';

describe('dev-scanner-scenarios (S-014)', () => {
  it('covers clean, pending, rejected, and failure outcomes', () => {
    expect(DEV_SCANNER_SCENARIOS.map((s) => s.id)).toEqual([
      'clean',
      'pending',
      'rejected',
      'failure',
    ]);
    expect(DEV_SCANNER_CONFIG_NOTES.defaultOutcome).toBe('AUTO');
    expect(DEV_SCANNER_CONFIG_NOTES.productionReady).toBe(false);
  });

  it('maps filename prefixes like the backend AUTO scanner', () => {
    expect(resolveDevScannerScenarioFromFilename('resume.pdf').id).toBe('clean');
    expect(resolveDevScannerScenarioFromFilename('pending-x.pdf').expectedScanStatus).toBe(
      'PENDING',
    );
    expect(resolveDevScannerScenarioFromFilename('rejected-x.pdf').usableForApplication).toBe(
      false,
    );
    expect(resolveDevScannerScenarioFromFilename('infected-x.pdf').id).toBe('rejected');
    expect(resolveDevScannerScenarioFromFilename('failure-x.pdf').expectedScanStatus).toBe(
      'FAILED',
    );
    expect(resolveDevScannerScenarioFromFilename('failed-x.pdf').id).toBe('failure');
  });
});

describe('X-007 dev scanner scenario table is exhaustive for local drills', () => {
  it('lists only local/dev deterministic outcomes', () => {
    for (const scenario of DEV_SCANNER_SCENARIOS) {
      expect(['clean', 'pending', 'rejected', 'failure']).toContain(scenario.id);
      expect(typeof scenario.usableForApplication).toBe('boolean');
      expect(scenario.usableForApplication).toBe(scenario.id === 'clean');
    }
  });
});
