import { execFileSync } from 'node:child_process';
import crypto from 'node:crypto';
import { Buffer } from 'node:buffer';

const baseUrl = (process.env.LUGMA_API_URL ?? 'http://127.0.0.1:8080').replace(
  /\/$/,
  '',
);
const runId = `${Date.now()}-${crypto.randomBytes(3).toString('hex')}`;
const password = `Profile-${crypto.randomBytes(12).toString('base64url')}!`;
const email = `profile-image-${runId}@dev.ikal.test`;
const phone = `+9665${crypto.randomInt(10_000_000, 100_000_000)}`;

const jpeg = Buffer.from(
  'ffd8ffe000104a46494600010100000100010000ffdb00430001010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101010101ffc0000b080001000101011100ffc40014000100000000000000000000000000000000ffc40014100100000000000000000000000000000000ffda00080001000100003f00fbffd9',
  'hex',
);
const png = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=',
  'base64',
);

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

function queryDevDatabase(sql) {
  return execFileSync(
    'docker',
    [
      'exec',
      'ikal-ops-postgres',
      'psql',
      '-U',
      'ikal',
      '-d',
      'ikal_ops_dev',
      '-t',
      '-A',
      '-c',
      sql,
    ],
    { encoding: 'utf8' },
  ).trim();
}

async function putObject(upload, body) {
  const headers = { ...upload.requiredHeaders };
  delete headers['Content-Length'];
  delete headers['content-length'];
  const response = await fetch(upload.uploadUrl, {
    method: 'PUT',
    headers,
    body,
  });
  if (!response.ok) {
    throw new Error(
      `MinIO profile-image PUT failed with HTTP ${response.status}: ${await response.text()}`,
    );
  }
}

async function uploadAndComplete(authorization, filename, contentType, body) {
  const request = await postJson(
    '/api/v1/customer/profile/image/upload-request',
    {
      originalFilename: filename,
      contentType,
      sizeBytes: body.length,
    },
    authorization,
    true,
  );
  const grant = request.data;
  if (grant.upload.requiredHeaders['Content-Length']) {
    throw new Error(
      'Signed upload grant must not require a client Content-Length header',
    );
  }
  if (grant.upload.requiredHeaders['Content-Type'] !== contentType) {
    throw new Error('Signed upload grant is missing the declared Content-Type');
  }
  await putObject(grant.upload, body);
  const completed = await postJson(
    `/api/v1/customer/profile/image/upload-request/${encodeURIComponent(grant.uploadRequestId)}/complete`,
    undefined,
    authorization,
    true,
  );
  return { grant, completed: completed.data };
}

await postJson('/api/v1/auth/register', {
  email,
  password,
  displayName: `Profile Image ${runId}`,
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

const wrongSize = await postJson(
  '/api/v1/customer/profile/image/upload-request',
  {
    originalFilename: 'stale-picker.jpg',
    contentType: 'image/jpeg',
    sizeBytes: jpeg.length + 128,
  },
  authorization,
  true,
);
await putObject(wrongSize.data.upload, jpeg);
const mismatched = await fetch(
  `${baseUrl}/api/v1/customer/profile/image/upload-request/${encodeURIComponent(wrongSize.data.uploadRequestId)}/complete`,
  {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      Authorization: authorization,
      'Idempotency-Key': crypto.randomUUID(),
    },
  },
);
if (mismatched.status === 200) {
  throw new Error(
    'Completion must reject a picker-declared size that does not match the stored object',
  );
}

const beforeReplacement = await jsonRequest(
  '/api/v1/customer/profile',
  {},
  authorization,
);
if (beforeReplacement.data?.profileImageFileId) {
  throw new Error(
    'A failed size-mismatch completion replaced the customer profile image',
  );
}

const jpegUpload = await uploadAndComplete(
  authorization,
  'profile-e2e.jpg',
  'image/jpeg',
  jpeg,
);
if (!jpegUpload.completed.profileImageFileId || !jpegUpload.completed.profileImageUrl) {
  throw new Error('JPEG completion did not return a signed profile image');
}

const afterJpeg = await jsonRequest('/api/v1/customer/profile', {}, authorization);
if (afterJpeg.data?.profileImageFileId !== jpegUpload.completed.profileImageFileId) {
  throw new Error('Reloaded profile did not reference the completed JPEG FileAsset');
}
const jpegDownload = await fetch(afterJpeg.data.profileImageUrl);
if (!jpegDownload.ok) {
  throw new Error(
    `Signed JPEG profileImageUrl was not usable: HTTP ${jpegDownload.status}`,
  );
}

const pngUpload = await uploadAndComplete(
  authorization,
  'profile-e2e.png',
  'image/png',
  png,
);
const afterPng = await jsonRequest('/api/v1/customer/profile', {}, authorization);
if (afterPng.data?.profileImageFileId !== pngUpload.completed.profileImageFileId) {
  throw new Error('Reloaded profile did not reference the replacement PNG FileAsset');
}
if (afterPng.data?.profileImageFileId === jpegUpload.completed.profileImageFileId) {
  throw new Error('PNG replacement left the previous JPEG FileAsset attached');
}
const pngDownload = await fetch(afterPng.data.profileImageUrl);
if (!pngDownload.ok) {
  throw new Error(
    `Signed PNG profileImageUrl was not usable: HTTP ${pngDownload.status}`,
  );
}

const jpegTicketStatus = queryDevDatabase(
  `SELECT status FROM file_upload_tickets WHERE id = '${jpegUpload.grant.uploadRequestId}'`,
);
const pngTicketStatus = queryDevDatabase(
  `SELECT status FROM file_upload_tickets WHERE id = '${pngUpload.grant.uploadRequestId}'`,
);
if (jpegTicketStatus !== 'COMPLETED' || pngTicketStatus !== 'COMPLETED') {
  throw new Error(
    `Upload tickets were not COMPLETED (jpeg=${jpegTicketStatus}, png=${pngTicketStatus})`,
  );
}

const customerFileId = queryDevDatabase(
  `SELECT profile_image_file_id FROM customers WHERE email = '${email}'`,
);
if (customerFileId !== pngUpload.completed.profileImageFileId) {
  throw new Error(
    'Customer row does not reference the completed replacement FileAsset',
  );
}

console.log(
  JSON.stringify({
    ok: true,
    email,
    jpegFileId: jpegUpload.completed.profileImageFileId,
    pngFileId: pngUpload.completed.profileImageFileId,
    jpegTicket: jpegTicketStatus,
    pngTicket: pngTicketStatus,
  }),
);
