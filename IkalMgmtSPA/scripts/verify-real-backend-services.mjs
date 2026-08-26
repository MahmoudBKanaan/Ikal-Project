#!/usr/bin/env node
import { mkdirSync, writeFileSync } from "node:fs";
import net from "node:net";

const timeoutMs = Number(process.env.IKAL_E2E_PREFLIGHT_TIMEOUT_MS ?? 300_000);
const pollMs = 1_000;

const services = [
  http(
    "backend",
    process.env.IKAL_BACKEND_HEALTH_URL ??
      "http://127.0.0.1:8080/actuator/health",
    true,
  ),
  tcp(
    "postgresql",
    process.env.IKAL_POSTGRES_HOST ?? "127.0.0.1",
    Number(process.env.IKAL_POSTGRES_PORT ?? 5433),
  ),
  tcp(
    "redis",
    process.env.IKAL_REDIS_HOST ?? "127.0.0.1",
    Number(process.env.IKAL_REDIS_PORT ?? 6380),
  ),
  http(
    "keycloak",
    process.env.IKAL_KEYCLOAK_HEALTH_URL ??
      "http://127.0.0.1:18080/realms/ikal-dev/.well-known/openid-configuration",
  ),
  http(
    "minio",
    process.env.IKAL_MINIO_HEALTH_URL ??
      "http://127.0.0.1:10000/minio/health/live",
  ),
  tcp(
    "clamav",
    process.env.IKAL_CLAMAV_HOST ?? "127.0.0.1",
    Number(process.env.IKAL_CLAMAV_PORT ?? 3310),
  ),
  tcp(
    "message",
    process.env.IKAL_SMTP_HOST ?? "127.0.0.1",
    Number(process.env.IKAL_SMTP_PORT ?? 1025),
  ),
  http(
    "payment",
    process.env.IKAL_PAYMENT_HEALTH_URL ?? "http://127.0.0.1:18090/health",
    true,
  ),
  http(
    "captcha",
    process.env.IKAL_CAPTCHA_HEALTH_URL ?? "http://127.0.0.1:18091/health",
    true,
  ),
];

function http(name, endpoint, verifyCorrelation = false) {
  return { name, kind: "http", endpoint, verifyCorrelation };
}

function tcp(name, host, port) {
  return { name, kind: "tcp", endpoint: `${host}:${String(port)}`, host, port };
}

async function probe(service) {
  if (service.kind === "http") {
    const requestId = crypto.randomUUID();
    const correlationId = crypto.randomUUID();
    const response = await fetch(service.endpoint, {
      headers: {
        "X-Request-Id": requestId,
        "X-Correlation-Id": correlationId,
      },
      signal: AbortSignal.timeout(3_000),
    });
    if (!response.ok) throw new Error(`HTTP ${String(response.status)}`);
    if (service.verifyCorrelation) {
      if (response.headers.get("X-Request-Id") !== requestId) {
        throw new Error("request ID was not propagated");
      }
      if (response.headers.get("X-Correlation-Id") !== correlationId) {
        throw new Error("correlation ID was not propagated");
      }
    }
    return {
      requestId,
      correlationId,
      correlationVerified: service.verifyCorrelation,
    };
  }
  await new Promise((resolve, reject) => {
    const socket = net.createConnection({
      host: service.host,
      port: service.port,
    });
    socket.setTimeout(3_000);
    socket.once("connect", () => {
      socket.destroy();
      resolve();
    });
    socket.once("timeout", () => {
      socket.destroy();
      reject(new Error("timeout"));
    });
    socket.once("error", reject);
  });
}

async function waitFor(service) {
  const deadline = Date.now() + timeoutMs;
  let error = "not probed";
  while (Date.now() < deadline) {
    try {
      const probeEvidence = await probe(service);
      return {
        name: service.name,
        kind: service.kind,
        endpoint: service.endpoint,
        status: "UP",
        ...(probeEvidence ?? {}),
      };
    } catch (cause) {
      error = cause instanceof Error ? cause.message : String(cause);
      await new Promise((resolve) => setTimeout(resolve, pollMs));
    }
  }
  return {
    name: service.name,
    kind: service.kind,
    endpoint: service.endpoint,
    status: "DOWN",
    error,
  };
}

const results = await Promise.all(services.map(waitFor));
const evidence = {
  schemaVersion: 1,
  suite: "real-backend",
  generatedAt: new Date().toISOString(),
  requiredServices: results,
  allRequiredServicesUp: results.every((service) => service.status === "UP"),
};
mkdirSync("reports", { recursive: true });
writeFileSync(
  "reports/ifm-real-backend-services.json",
  `${JSON.stringify(evidence, null, 2)}\n`,
  "utf8",
);
for (const service of results)
  console.log(
    `${service.status.padEnd(4)} ${service.name.padEnd(12)} ${service.endpoint}`,
  );
if (!evidence.allRequiredServicesUp) {
  console.error(
    "Real-backend E2E refused: the complete required local stack is not reachable.",
  );
  process.exit(1);
}
