import {
  assertOpenApiBaselineExists,
  loadComparisonBaseline,
  loadOpenApiDocument,
  resolveOpenApiSnapshot,
} from "./baseline.mjs";

const [baselineArg, candidateArg] = process.argv.slice(2);
const comparisonRef = process.env.IFM_OPENAPI_BASELINE_REF ?? "HEAD";
const candidatePath = await assertOpenApiBaselineExists(
  candidateArg ?? resolveOpenApiSnapshot(),
);

let baseline;
let baselineLabel;
if (baselineArg) {
  baseline = await loadOpenApiDocument(baselineArg);
  baselineLabel = baselineArg;
} else {
  const comparison = await loadComparisonBaseline(comparisonRef, candidatePath);
  baseline = comparison.document;
  baselineLabel = comparison.label;
}

const candidate = await loadOpenApiDocument(candidatePath);
const breaking = [];
const methods = ["get", "post", "put", "patch", "delete", "options", "head"];

function compareSchema(label, oldSchema, newSchema) {
  if (!oldSchema || !newSchema) return;
  if (oldSchema.type && oldSchema.type !== newSchema.type) {
    breaking.push(
      `changed type ${label}: ${oldSchema.type} -> ${newSchema.type}`,
    );
  }
  if (oldSchema.format && oldSchema.format !== newSchema.format) {
    breaking.push(
      `changed format ${label}: ${oldSchema.format} -> ${newSchema.format}`,
    );
  }
  if (Array.isArray(oldSchema.enum) && Array.isArray(newSchema.enum)) {
    for (const value of oldSchema.enum) {
      if (!newSchema.enum.includes(value)) {
        breaking.push(`removed enum value ${label}: ${JSON.stringify(value)}`);
      }
    }
  }
}

for (const [path, pathItem] of Object.entries(baseline.paths ?? {})) {
  const candidatePathItem = candidate.paths?.[path];
  if (!candidatePathItem) {
    breaking.push(`removed path ${path}`);
    continue;
  }
  for (const method of methods) {
    if (pathItem[method] && !candidatePathItem[method]) {
      breaking.push(`removed operation ${method.toUpperCase()} ${path}`);
      continue;
    }
    const oldOperation = pathItem[method];
    const newOperation = candidatePathItem[method];
    if (!oldOperation || !newOperation) continue;

    const oldParameters = new Set(
      (oldOperation.parameters ?? [])
        .filter((parameter) => parameter.required)
        .map((parameter) => `${parameter.in}:${parameter.name}`),
    );
    for (const parameter of newOperation.parameters ?? []) {
      const key = `${parameter.in}:${parameter.name}`;
      if (parameter.required && !oldParameters.has(key)) {
        breaking.push(
          `new required parameter ${method.toUpperCase()} ${path}: ${key}`,
        );
      }
    }
    for (const status of Object.keys(oldOperation.responses ?? {})) {
      if (!(status in (newOperation.responses ?? {}))) {
        breaking.push(
          `removed response ${method.toUpperCase()} ${path}: ${status}`,
        );
      }
    }
    if (
      JSON.stringify(oldOperation.security ?? null) !==
      JSON.stringify(newOperation.security ?? null)
    ) {
      breaking.push(`changed security ${method.toUpperCase()} ${path}`);
    }
  }
}

for (const [name, schema] of Object.entries(
  baseline.components?.schemas ?? {},
)) {
  const candidateSchema = candidate.components?.schemas?.[name];
  if (!candidateSchema) {
    breaking.push(`removed schema ${name}`);
    continue;
  }
  compareSchema(name, schema, candidateSchema);
  for (const property of Object.keys(schema.properties ?? {})) {
    if (!(property in (candidateSchema.properties ?? {}))) {
      breaking.push(`removed property ${name}.${property}`);
    } else {
      compareSchema(
        `${name}.${property}`,
        schema.properties[property],
        candidateSchema.properties[property],
      );
    }
  }
  const oldRequired = new Set(schema.required ?? []);
  for (const property of candidateSchema.required ?? []) {
    if (!oldRequired.has(property)) {
      breaking.push(`new required property ${name}.${property}`);
    }
  }
}

if (breaking.length > 0) {
  throw new Error(
    `Unreviewed potentially breaking OpenAPI changes versus ${baselineLabel}:\n${breaking.join("\n")}`,
  );
}
console.log(`No structural breaking changes detected versus ${baselineLabel}.`);
