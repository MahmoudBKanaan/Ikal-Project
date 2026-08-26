import { useBackendResource } from "@shared/api/use-backend-resource";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import { AuthPolicyPage } from "./AuthPolicyPage";
import {
  adaptAuthenticationPolicy,
  adaptIdentityProviderHealth,
} from "./auth-policy-model";

export function AuthPolicyRuntimePage(props: { readonly locale: "ar" | "en" }) {
  const policy = useBackendResource(
    JSON.stringify(["auth-policy", props.locale]),
    (signal) =>
      apiRequest({
        operationKey: "security.auth-policy",
        path: generatedOperationPath("authPolicy"),
        locale: props.locale,
        parseData: adaptAuthenticationPolicy,
        retryMode: "safe-read",
        signal,
      }).then((result) => result.data),
  );
  const health = useBackendResource(
    JSON.stringify(["identity-health", props.locale]),
    (signal) =>
      apiRequest({
        operationKey: "integrations.identity.health",
        path: generatedOperationPath("identityHealth"),
        locale: props.locale,
        parseData: adaptIdentityProviderHealth,
        retryMode: "safe-read",
        signal,
      }).then((result) => result.data),
  );
  return (
    <AuthPolicyPage
      identityHealth={health.kind === "success" ? health.value : null}
      identityHealthFailed={
        health.kind !== "loading" && health.kind !== "success"
      }
      locale={props.locale}
      policy={policy.kind === "success" ? policy.value : null}
      policyFailed={policy.kind !== "loading" && policy.kind !== "success"}
    />
  );
}

export default AuthPolicyRuntimePage;
