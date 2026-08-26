import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { decideHrRequest, loadHrRequestDetail, loadHrRequests, sendHrRequestMessage } from "./api";
import { HrRequestsPage } from "./HrRequestsPage";

export function HrRequestsRuntimePage(props: { readonly view: "queue" | "detail"; readonly requestId: string | null; readonly locale: "ar" | "en"; readonly scope: CurrentScope; readonly session: CurrentUserSession | null; }) {
  const [generation,setGeneration]=useState(0); const [submitting,setSubmitting]=useState(false); const [error,setError]=useState<string|null>(null);
  const result=useBackendResource(JSON.stringify([props.view,props.requestId,props.locale,props.scope,generation]),signal=>props.view==="detail"&&props.requestId?loadHrRequestDetail(props.locale,props.requestId,signal):loadHrRequests(props.locale,signal));
  const mutate=async(action:()=>Promise<unknown>)=>{if(submitting)return;setSubmitting(true);setError(null);try{await action();setGeneration(value=>value+1);}catch{setError(props.locale==="ar"?"تعذر إكمال الإجراء":"The action could not be completed");}finally{setSubmitting(false);}};
  return <HrRequestsPage locale={props.locale} scope={props.scope} permissions={new Set(props.session?.effectivePermissions??[])} view={props.view}
    requests={props.view==="queue"&&result.kind==="success"&&Array.isArray(result.value)?result.value:[]}
    detail={props.view==="detail"&&result.kind==="success"&&!Array.isArray(result.value)?result.value:null}
    loading={result.kind==="loading"} submitting={submitting} error={error}
    onApprove={(id,reason)=>mutate(()=>decideHrRequest(props.locale,id,"approve",reason))}
    onReject={(id,reason)=>mutate(()=>decideHrRequest(props.locale,id,"reject",reason))}
    onMessage={(id,body)=>mutate(()=>sendHrRequestMessage(props.locale,id,body))}/>;
}
export default HrRequestsRuntimePage;
