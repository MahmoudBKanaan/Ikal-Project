# Controlled rollout and rollback

Status: **procedure defined; platform not approved**

Each environment must expose two immutable slots, `current` and `candidate`, or an
equivalent provider-native controlled-rollout mechanism. Both slots reference existing
checksum-verified artifacts; neither rebuilds source.

## Promotion

1. Record the candidate frontend SHA, backend release, OpenAPI SHA-256, enabled flags,
   previous artifact and approver.
2. Reject the candidate unless the combination is approved in
   `config/release-compatibility.json`.
3. Deploy to the inactive slot and validate headers, cache rules, SPA fallback and
   backend reachability.
4. Run the approved staging post-deploy smoke checklist with safe scoped data.
5. Shift only the approved pilot percentage or named pilot audience.
6. Observe the approved window and rollback thresholds before full promotion.

## Rollback

Rollback switches traffic/configuration to the recorded previous immutable artifact.
It must not rebuild, mutate the failed artifact, silently change backend compatibility,
or enable additional features. If the backend contract has already contracted,
rollback is prohibited until compatibility is restored through the approved
expand/migrate/contract sequence.

The platform owner must record trigger, decision maker, time to rollback, artifact
digests, feature-flag changes, backend state, validation result and incident reference.
