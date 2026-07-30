# Test correctness evidence

Generated Maven reports under `target/surefire-reports` and `target/failsafe-reports`
are diagnostic output from one specific execution. Their presence, timestamps, or
previous contents are not proof that the current source tree is correct.

The authoritative clean-checkout signal is a successful execution of:

```text
./mvnw -B -ntp clean verify -Dspring.profiles.active=test
```

The `clean` phase removes prior build output before compilation and test execution.

Do not infer a green result from an existing `target` directory. If the commands were not
executed for the current source tree, describe them as **not run**.
CI report artifacts may be uploaded only after their producing Maven command runs.
Uploaded reports help diagnose that run; they do not replace its exit status.

The Ikal Project monorepo executes these gates from the repository-level
`.github/workflows/ci.yml`, using `backend` as the Maven working directory. Workflow
definitions retained below `backend/.github/workflows` are architecture-test fixtures,
not additional GitHub Actions entry points.

When tests are intentionally not executed, describe them as **not run**. Do not infer
a green result from an existing `target` directory, IDE history, cached console output,
or previously uploaded CI artifacts.
