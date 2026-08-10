import {
  beginCvCompletion,
  clearedCvAttachment,
  CV_EPHEMERAL_GRANT_FIELDS,
  discardEphemeralGrantState,
  finishCvCompletion,
  resetCvGrantLifecycleForTests,
  wasCvCompletionConsumed,
} from './cv-grant-lifecycle';

describe('cv-grant-lifecycle (S-016, S-017)', () => {
  beforeEach(() => {
    resetCvGrantLifecycleForTests();
  });

  it('prevents duplicate completion for the same upload request id', () => {
    expect(beginCvCompletion('req-1')).toBe(true);
    expect(beginCvCompletion('req-1')).toBe(false);
    finishCvCompletion('req-1', true);
    expect(wasCvCompletionConsumed('req-1')).toBe(true);
    expect(beginCvCompletion('req-1')).toBe(false);
  });

  it('allows a new completion after a failed attempt', () => {
    expect(beginCvCompletion('req-2')).toBe(true);
    finishCvCompletion('req-2', false);
    expect(wasCvCompletionConsumed('req-2')).toBe(false);
    expect(beginCvCompletion('req-2')).toBe(true);
  });

  it('clears attachment without grant fields and lists ephemeral secrets', () => {
    expect(clearedCvAttachment()).toEqual({
      cvFileName: '',
      cvFileId: '',
      cvScanStatus: '',
      cvAssetStatus: '',
    });
    expect(CV_EPHEMERAL_GRANT_FIELDS).toContain('completionToken');
    expect(CV_EPHEMERAL_GRANT_FIELDS).toContain('uploadUrl');
    discardEphemeralGrantState();
  });
});
