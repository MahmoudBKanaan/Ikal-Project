import {
  generatedOperations,
  type GeneratedOperation,
} from "../generated/operations";
import type { components } from "../generated/schema";

export type GeneratedOperationId = GeneratedOperation["operationId"];
export type GeneratedSchemaName = keyof components["schemas"];
export type GeneratedSchema<K extends GeneratedSchemaName> =
  components["schemas"][K];

export type GeneratedQueryValue = string | number | boolean | null | undefined;

export interface GeneratedPathOptions {
  readonly path?: Readonly<Record<string, string>>;
  readonly query?:
    Readonly<Record<string, GeneratedQueryValue>> | URLSearchParams;
}

const operationsById = new Map<GeneratedOperationId, GeneratedOperation>(
  generatedOperations.map((operation) => [operation.operationId, operation]),
);

export function generatedOperation(
  operationId: GeneratedOperationId,
): GeneratedOperation {
  const operation = operationsById.get(operationId);
  if (operation === undefined) {
    throw new Error(`Unknown generated operation: ${operationId}`);
  }
  return operation;
}

export function generatedOperationDescriptor(
  operationId: GeneratedOperationId,
): `${string} ${string}` {
  const operation = generatedOperation(operationId);
  return `${operation.method} ${operation.path}`;
}

export function generatedOperationPath(
  operationId: GeneratedOperationId,
  options: GeneratedPathOptions = {},
): `/${string}` {
  const operation = generatedOperation(operationId);
  let pathname = operation.path as string;
  const placeholders = pathname.match(/\{[^}]+\}/g) ?? [];
  const provided = options.path ?? {};
  for (const placeholder of placeholders) {
    const name = placeholder.slice(1, -1);
    const value = provided[name];
    if (value === undefined || value === "") {
      throw new Error(
        `Missing path parameter "${name}" for generated operation ${operationId}`,
      );
    }
    pathname = pathname.replace(placeholder, encodeURIComponent(value));
  }
  if (pathname.includes("{")) {
    throw new Error(
      `Unresolved path template for generated operation ${operationId}: ${pathname}`,
    );
  }
  const query = serializeQuery(options.query);
  const resolved = query === "" ? pathname : `${pathname}?${query}`;
  if (!resolved.startsWith("/")) {
    throw new Error(
      `Generated operation ${operationId} resolved to a non-absolute path`,
    );
  }
  return resolved as `/${string}`;
}

function serializeQuery(query: GeneratedPathOptions["query"]): string {
  if (query === undefined) return "";
  if (query instanceof URLSearchParams) return query.toString();
  const parameters = new URLSearchParams();
  for (const [name, value] of Object.entries(query)) {
    if (value === undefined || value === null || value === "") continue;
    parameters.set(name, String(value));
  }
  return parameters.toString();
}
