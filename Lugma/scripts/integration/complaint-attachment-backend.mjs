import crypto from 'node:crypto';
import { Buffer } from 'node:buffer';

const baseUrl = (process.env.LUGMA_API_URL ?? 'http://127.0.0.1:8080').replace(
  /\/$/,
  '',
);
const runId = `${Date.now()}-${crypto.randomBytes(3).toString('hex')}`;
const password = `Complaint-${crypto.randomBytes(12).toString('base64url')}!`;
const email = `complaint-${runId}@dev.ikal.test`;
const phone = `+9665${crypto.randomInt(10_000_000, 100_000_000)}`;

async function jsonRequest(path, init = {}, authorization) {
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  headers.set('Accept-Language', 'en');
  if (authorization) headers.set('Authorization', authorization);
  const response = await fetch(`${baseUrl}${path}`, { ...init, headers });
  const payload = await response.json().catch(() => undefined);
  if (!response.ok || payload?.success === false) {
    throw new Error(
      `${init.method ?? 'GET'} ${path} failed with HTTP ${response.status}: ${JSON.stringify(payload?.error ?? payload)}`,
    );
  }
  return { response, data: payload?.data };
}

function postJson(path, value, authorization, idempotent = false) {
  const headers = { 'Content-Type': 'application/json' };
  if (idempotent) headers['Idempotency-Key'] = crypto.randomUUID();
  return jsonRequest(
    path,
    { method: 'POST', headers, body: JSON.stringify(value) },
    authorization,
  );
}

await postJson('/api/v1/auth/register', {
  email,
  password,
  displayName: `Complaint Test ${runId}`,
  phone,
  consentAccepted: true,
});
const login = await postJson('/api/v1/auth/customer/login', {
  identifier: email,
  password,
});
const credentials = login.data;
if (!credentials?.accessToken || !credentials?.tokenType) {
  throw new Error(
    'Customer login did not issue an access token for the integration flow',
  );
}
const authorization = `${credentials.tokenType} ${credentials.accessToken}`;

const catalog = await jsonRequest('/api/v1/public/brands/LUQMA/menu');
const brandId = catalog.data?.menus?.[0]?.brandId;
if (typeof brandId !== 'string')
  throw new Error('Luqma catalog did not expose a brand ID');

// Visible 320x180 PNG. Keeping this fixture visibly identifiable prevents a
// successful attachment open from looking like a blank page while the full
// upload still exercises the backend grant, MinIO PUT, completion/scan,
// complaint creation, and attachment link APIs.
const image = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAUAAAAC0CAYAAADl5PURAAACq0lEQVR42u3bPQ2AMBRGUVQhggUDbJhgIThgxQYOsMKGAsJYLBDS8JN3hmPga3OntiirIQFEVBgBEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBATQEIAAAggggAACCCCAAAIIIIAAAggggAACCCCAAAIIIIAAAggggAACCCCAAAIIIIAAAggggAACCCCAAAJcDOB+pAQQkQACAggggAACCCCAAAIIIIAAAggggAACCCCAAAIIIIAAAggggAACCCCAAAIIIIAAAggggAD/COC6AdwjgIAACiAggAIICKAAAgIogIAACiAggAIICKAAAgIogIAACiAggAIICKAAAgIogIAACiAggAIICOD7AWy7JRSXHwRQAEEABVAA86ibHrITQAEUQARQAAVQABFAARRAAUQABVAABRABFEABFEAEUAAFUAARQAEUQAFEAAVQAAUQARRAARRABFAABRB8hRNAAQQBFEABBAEUQAEEARRAAQQBFEABBAEUQAEEARRAAQQBFEABBAEUQAEEARRAAQQBFEABBAEUwDgBHKeZAARQAAVQAAVQAAVQAAVQAAVQAAVQHARQAAVQABFAARRAAUQABVAABRABFEABFEAEUAAF0ENoEEABFEAQQAEUQBBAARRAEEABFEAQQAEUQBBAARRAEEABFEAQQIcICCCAAAIIIIAAAggggAACCCAggAIICKAAAgIogIAACiAggAIICKAAAgIogIAACiAggM8HEOCrBBAQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEEEAAAQQQQAABBBBAAAEEBNAIgAAChHICe7r+TgfCXbkAAAAASUVORK5CYII=',
  'base64',
);
const uploadRequest = await postJson(
  '/api/v1/customer/complaints/attachments/upload-request',
  {
    originalFilename: 'complaint-e2e-evidence.png',
    contentType: 'image/png',
    sizeBytes: image.length,
  },
  authorization,
  true,
);
const grant = uploadRequest.data;
const uploadResponse = await fetch(grant.upload.uploadUrl, {
  method: 'PUT',
  headers: grant.upload.requiredHeaders,
  body: image,
});
if (!uploadResponse.ok) {
  throw new Error(
    `MinIO attachment PUT failed with HTTP ${uploadResponse.status}: ${await uploadResponse.text()}`,
  );
}
const completed = await postJson(
  `/api/v1/customer/complaints/attachments/upload-request/${encodeURIComponent(grant.uploadRequestId)}/complete`,
  undefined,
  authorization,
  true,
);
const complaint = await postJson(
  '/api/v1/customer/complaints',
  {
    brandId,
    category: 'SERVICE',
    subject: `Attachment integration ${runId}`,
    description:
      'A real local-backend complaint created with a scanned PNG attachment.',
  },
  authorization,
  true,
);
const attached = await postJson(
  `/api/v1/customer/complaints/${encodeURIComponent(complaint.data.id)}/attachments`,
  { fileAssetId: completed.data.fileAssetId },
  authorization,
  true,
);
if (attached.data?.fileAssetId !== completed.data.fileAssetId) {
  throw new Error(
    'Complaint attachment response did not reference the completed file',
  );
}

const customerComplaints = await jsonRequest(
  '/api/v1/customer/complaints',
  {},
  authorization,
);
const customerRows =
  customerComplaints.data?.content ?? customerComplaints.data;
if (
  !Array.isArray(customerRows) ||
  !customerRows.some((row) => row.id === complaint.data.id)
) {
  throw new Error(
    'Created complaint was not visible through the customer complaint API',
  );
}

let managementVerification =
  'not requested (set IKAL_DEV_ADMIN_PASSWORD to exercise IFM API visibility)';
if (process.env.IKAL_DEV_ADMIN_PASSWORD) {
  const admin = await postJson('/api/v1/auth/login', {
    email: process.env.IKAL_DEV_ADMIN_EMAIL ?? 'admin@ikal.test',
    password: process.env.IKAL_DEV_ADMIN_PASSWORD,
  });
  const cookies = admin.response.headers.getSetCookie?.() ?? [];
  const cookie = cookies.map((value) => value.split(';', 1)[0]).join('; ');
  if (!cookie)
    throw new Error('Internal login did not establish the IFM cookie session');
  const management = await jsonRequest(
    `/api/v1/complaints/${encodeURIComponent(complaint.data.id)}`,
    { headers: { Cookie: cookie } },
  );
  if (
    management.data?.description !==
      'A real local-backend complaint created with a scanned PNG attachment.' ||
    management.data?.attachments?.[0]?.fileAssetId !==
      completed.data.fileAssetId
  ) {
    throw new Error(
      'IFM complaint detail did not expose the message and linked attachment metadata',
    );
  }
  managementVerification = 'passed';
}

console.log(
  `Complaint attachment integration passed. complaintId=${complaint.data.id}; fileAssetId=${completed.data.fileAssetId}; IFM verification=${managementVerification}.`,
);
