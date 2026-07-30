# ADR-005: OTP masked destination contract

Status: Proposed

SCR-03-021 requires displaying only a masked Saudi destination returned by the backend.
The implemented challenge response contains only `verificationId` and `expiresAt`.
Deriving a mask from submitted input would contradict server-metadata authority and
unnecessarily retain personal data.

The adapter accepts an optional future `maskedDestination`, and the UI renders it only
when present. Until the backend adds that field, the destination is omitted and
SCR-03-021 remains blocked.
