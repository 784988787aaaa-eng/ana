import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

function createMockKv() {
  const store = new Map();
  const options = new Map();
  return {
    store,
    options,
    async get(key, type) {
      const val = store.get(key);
      if (val === undefined) return null;
      return type === "json" ? JSON.parse(val) : val;
    },
    async put(key, value, opts) {
      store.set(key, String(value));
      if (opts) options.set(key, opts);
    },
    async delete(key) {
      store.delete(key);
      options.delete(key);
    },
    async list({ prefix = "" } = {}) {
      const keys = [];
      for (const name of store.keys()) {
        if (name.startsWith(prefix)) keys.push({ name });
      }
      return { keys, list_complete: true, cursor: undefined };
    }
  };
}

function bytesToBase64(bytes) {
  let binary = "";
  const input = bytes instanceof ArrayBuffer ? new Uint8Array(bytes) : bytes;
  for (let i = 0; i < input.length; i++) binary += String.fromCharCode(input[i]);
  return btoa(binary);
}

function toPem(pkcs8Bytes) {
  const b64 = bytesToBase64(pkcs8Bytes).match(/.{1,64}/g).join("\n");
  return `-----BEGIN PRIVATE KEY-----\n${b64}\n-----END PRIVATE KEY-----`;
}

async function generateRsaPair() {
  return crypto.subtle.generateKey(
    {
      name: "RSASSA-PKCS1-v1_5",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256"
    },
    true,
    ["sign", "verify"]
  );
}

async function exportSpkiBase64(key) {
  return bytesToBase64(await crypto.subtle.exportKey("spki", key));
}

async function signMessageBase64(privateKey, message) {
  const sig = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    new TextEncoder().encode(message)
  );
  return bytesToBase64(sig);
}

async function createTestEnv() {
  const signingPair = await generateRsaPair();
  const pkcs8 = await crypto.subtle.exportKey("pkcs8", signingPair.privateKey);
  const kv = createMockKv();
  return {
    kv,
    signingPair,
    env: {
      SMARTLEDGER_KV: kv,
      SMARTLEDGER_ADMIN_SECRET: "test-admin-secret-value-123456",
      SMARTLEDGER_RATE_LIMIT_SALT: "test-rate-limit-salt-abcdef",
      SMARTLEDGER_ACCOUNT_LICENSE_PRIVATE_KEY: toPem(pkcs8),
      GOOGLE_CLIENT_ID: "test-google-client-id.apps.googleusercontent.com",
      GOOGLE_CLIENT_SECRET: "test-google-client-secret"
    }
  };
}

function post(path, body, headers = {}, ip = "198.51.100.1") {
  return new Request(`https://api.example.com${path}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "CF-Connecting-IP": ip,
      ...headers
    },
    body: JSON.stringify(body)
  });
}

async function callJson(env, request) {
  const res = await worker.fetch(request, env);
  return { status: res.status, data: await res.json(), res };
}

test("GET / returns service health", async () => {
  const { env } = await createTestEnv();
  const res = await worker.fetch(new Request("https://api.example.com/"), env);
  assert.equal(res.status, 200);
  const data = await res.json();
  assert.equal(data.ok, true);
  assert.equal(data.version, 2);
});

test("rejects non-object JSON bodies with 400", async () => {
  const { env } = await createTestEnv();
  for (const raw of ["null", "[]", '"hello"']) {
    const req = new Request("https://api.example.com/license/activate", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: raw
    });
    const { status, data } = await callJson(env, req);
    assert.equal(status, 400);
    assert.equal(data.error, "invalid_json");
  }
});

test("admin endpoints require valid secret and reject wrong/missing secret", async () => {
  const { env } = await createTestEnv();
  const unauth = await callJson(env, post("/admin/ping", {}, {}));
  assert.equal(unauth.status, 401);

  const wrong = await callJson(env, post("/admin/ping", {}, { "X-SMARTLEDGER-ADMIN": "wrong" }));
  assert.equal(wrong.status, 401);

  const ok = await callJson(env, post("/admin/ping", {}, { "X-SMARTLEDGER-ADMIN": env.SMARTLEDGER_ADMIN_SECRET }));
  assert.equal(ok.status, 200);
  assert.equal(ok.data.ok, true);
});

test("issue -> activate -> verify -> replay rejected", async () => {
  const { env } = await createTestEnv();
  const adminHeaders = { "X-SMARTLEDGER-ADMIN": env.SMARTLEDGER_ADMIN_SECRET };

  const issued = await callJson(
    env,
    post("/admin/licenses/issue", { email: "owner@example.com", licenseType: "LIFETIME", maxDevices: 1 }, adminHeaders)
  );
  assert.equal(issued.status, 200);
  assert.equal(issued.data.ok, true);
  const { accountCode, activationCode } = issued.data;

  // Duplicate accountCode without reissue must fail with 409
  const dupCode = await callJson(
    env,
    post("/admin/licenses/issue", { email: "other@example.com", accountCode }, adminHeaders)
  );
  assert.equal(dupCode.status, 409);
  assert.equal(dupCode.data.error, "account_code_already_exists");

  // Malformed base64 public key returns 400 instead of 500
  const badKey = await callJson(
    env,
    post("/license/activate", { accountCode, activationCode, devicePublicKey: "%%%NOT_BASE64%%%" })
  );
  assert.equal(badKey.status, 400);
  assert.equal(badKey.data.error, "invalid_device_key");

  const device1 = await generateRsaPair();
  const device1Pub = await exportSpkiBase64(device1.publicKey);
  const act = await callJson(
    env,
    post("/license/activate", { accountCode, activationCode, devicePublicKey: device1Pub })
  );
  assert.equal(act.status, 200);
  assert.equal(act.data.licensed, true);
  assert.ok(act.data.token.split(".").length === 3);

  const payload = JSON.parse(atob(act.data.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
  const fingerprint = payload.deviceFingerprint;

  const challenge = `${Date.now()}:nonce-1234567890-abcdefghijklmnop`;
  const signature = await signMessageBase64(device1.privateKey, challenge);

  const verified = await callJson(
    env,
    post("/license/verify", { accountCode, deviceFingerprint: fingerprint, challenge, signature })
  );
  assert.equal(verified.status, 200);
  assert.equal(verified.data.active, true);

  // Replaying the exact same challenge must be rejected
  const replay = await callJson(
    env,
    post("/license/verify", { accountCode, deviceFingerprint: fingerprint, challenge, signature })
  );
  assert.equal(replay.status, 403);
  assert.equal(replay.data.error, "challenge_replayed");
});

test("device eviction trims excess devices when maxDevices is lowered", async () => {
  const { env } = await createTestEnv();
  const adminHeaders = { "X-SMARTLEDGER-ADMIN": env.SMARTLEDGER_ADMIN_SECRET };

  const issued = await callJson(
    env,
    post("/admin/licenses/issue", { email: "multi@example.com", licenseType: "LIFETIME", maxDevices: 2 }, adminHeaders)
  );
  const { accountCode, activationCode } = issued.data;

  const d1 = await generateRsaPair();
  const d2 = await generateRsaPair();
  const d1Pub = await exportSpkiBase64(d1.publicKey);
  const d2Pub = await exportSpkiBase64(d2.publicKey);

  assert.equal((await callJson(env, post("/license/activate", { accountCode, activationCode, devicePublicKey: d1Pub }))).status, 200);
  assert.equal((await callJson(env, post("/license/activate", { accountCode, activationCode, devicePublicKey: d2Pub }))).status, 200);

  // Lower maxDevices to 1 and re-activate d2; d1 should be evicted
  assert.equal((await callJson(env, post("/admin/licenses/update", { accountCode, maxDevices: 1 }, adminHeaders))).status, 200);
  assert.equal((await callJson(env, post("/license/activate", { accountCode, activationCode, devicePublicKey: d2Pub }))).status, 200);

  const info = await callJson(env, post("/admin/licenses/get", { accountCode }, adminHeaders));
  const activeDevices = info.data.devices.filter(d => !d.revoked);
  assert.equal(activeDevices.length, 1);
});

test("reissue deactivates previous license for the same email", async () => {
  const { env } = await createTestEnv();
  const adminHeaders = { "X-SMARTLEDGER-ADMIN": env.SMARTLEDGER_ADMIN_SECRET };

  const first = await callJson(
    env,
    post("/admin/licenses/issue", { email: "reissue@example.com", licenseType: "LIFETIME" }, adminHeaders)
  );
  const oldCode = first.data.accountCode;

  const second = await callJson(
    env,
    post("/admin/licenses/issue", { email: "reissue@example.com", licenseType: "LIFETIME", reissue: true }, adminHeaders)
  );
  assert.equal(second.status, 200);
  assert.notEqual(second.data.accountCode, oldCode);

  const oldCheck = await callJson(env, post("/admin/licenses/get", { accountCode: oldCode }, adminHeaders));
  assert.equal(oldCheck.data.license.active, false);
  assert.equal(oldCheck.data.license.revoked, true);
});

test("auto-activate rejects unauthenticated requests without Google ID token", async () => {
  const { env } = await createTestEnv();
  const d1 = await generateRsaPair();
  const d1Pub = await exportSpkiBase64(d1.publicKey);

  const res = await callJson(
    env,
    post("/license/auto-activate", { email: "victim@example.com", devicePublicKey: d1Pub })
  );
  assert.equal(res.status, 401);
  assert.equal(res.data.error, "auth_proof_required");
});

test("switching LIFETIME to TRIAL sets future trialEndsAt from now", async () => {
  const { env } = await createTestEnv();
  const adminHeaders = { "X-SMARTLEDGER-ADMIN": env.SMARTLEDGER_ADMIN_SECRET };

  const issued = await callJson(
    env,
    post("/admin/licenses/issue", { email: "switch@example.com", licenseType: "LIFETIME" }, adminHeaders)
  );
  const { accountCode, activationCode } = issued.data;

  const d1 = await generateRsaPair();
  const d1Pub = await exportSpkiBase64(d1.publicKey);
  await callJson(env, post("/license/activate", { accountCode, activationCode, devicePublicKey: d1Pub }));

  const before = Date.now();
  const updated = await callJson(
    env,
    post("/admin/licenses/update", { accountCode, licenseType: "TRIAL", trialDays: 14 }, adminHeaders)
  );
  assert.equal(updated.status, 200);
  assert.equal(updated.data.license.licenseType, "TRIAL");
  assert.ok(updated.data.license.trialEndsAt >= before + 13 * 24 * 60 * 60 * 1000);
});

test("driveUpload rejects malformed URL-encoded filename with 400", async () => {
  const { env } = await createTestEnv();
  const req = new Request("https://api.example.com/driveApi/upload", {
    method: "POST",
    headers: {
      "X-SmartLedger-Cloud-Token": "tok",
      "X-SmartLedger-File-Name": "%E0%A4%A"
    },
    body: new Uint8Array([1, 2, 3])
  });
  const { status, data } = await callJson(env, req);
  assert.equal(status, 400);
  assert.equal(data.error, "invalid_name");
});

test("driveStatus sets 180-day expirationTtl on created session", async () => {
  const { env, kv } = await createTestEnv();
  const connectionId = "valid_connection_id_1234567890";

  const sha = async s => Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s))), b => b.toString(16).padStart(2, "0")).join("").toUpperCase();
  const connHash = await sha(connectionId);
  const stateHash = await sha("state_1234567890");

  await kv.put(`oauth-connection:${connHash}`, stateHash);
  await kv.put(`oauth:${stateHash}`, JSON.stringify({ connectionId, createdAt: Date.now(), status: "connected", refreshToken: "enc.tok" }));

  const res = await callJson(env, post("/driveApi/connect/status", { connectionId }));
  assert.equal(res.status, 200);
  assert.equal(res.data.status, "connected");
  const sessionKey = `session:${await sha(res.data.cloudToken)}`;
  assert.equal(kv.options.get(sessionKey)?.expirationTtl, 60 * 60 * 24 * 180);
});

test("driveConnect fails closed with 503 when encryption secret is missing", async () => {
  const { kv } = await createTestEnv();
  const envNoSecret = {
    SMARTLEDGER_KV: kv,
    GOOGLE_CLIENT_ID: "id",
    GOOGLE_CLIENT_SECRET: "secret"
  };

  const origFetch = globalThis.fetch;
  globalThis.fetch = async () => new Response(JSON.stringify({ refresh_token: "rt_123" }), { status: 200 });
  try {
    const res = await callJson(envNoSecret, post("/driveApi/connect/google-signin", { serverAuthCode: "code_123" }));
    assert.equal(res.status, 503);
    assert.equal(res.data.error, "server_secret_missing");
  } finally {
    globalThis.fetch = origFetch;
  }
});
