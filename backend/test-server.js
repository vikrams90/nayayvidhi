const assert = require('assert');
const crypto = require('crypto');
const fs = require('fs');
const os = require('os');
const path = require('path');

const tmpData = fs.mkdtempSync(path.join(os.tmpdir(), 'folio-test-'));
process.env.DATA_DIR = tmpData;
process.env.PORT = '0';
process.env.ADMIN_USER = 'admin';
process.env.ADMIN_PASSCODE = 'Folio-Press-Test-2026!';

const { createServer, isAdminTransportSecure } = require('./server');
const { FolioDatabase } = require('./db');

async function runTests() {
  assert.strictEqual(isAdminTransportSecure({ socket: { remoteAddress: '127.0.0.1' } }), true);
  assert.strictEqual(isAdminTransportSecure({ socket: { remoteAddress: '::1' } }), true);
  assert.strictEqual(isAdminTransportSecure({ socket: { remoteAddress: '192.168.1.20' } }), false);
  assert.strictEqual(isAdminTransportSecure({ socket: { remoteAddress: '192.168.1.20', encrypted: true } }), true);

  const unconfiguredData = fs.mkdtempSync(path.join(os.tmpdir(), 'folio-unconfigured-test-'));
  const legacyDefaultData = fs.mkdtempSync(path.join(os.tmpdir(), 'folio-legacy-default-test-'));
  const legacyUpgradeData = fs.mkdtempSync(path.join(os.tmpdir(), 'folio-legacy-upgrade-test-'));
  const configuredUser = process.env.ADMIN_USER;
  const configuredPasscode = process.env.ADMIN_PASSCODE;
  const legacyAdminData = {
    admins: [{
      id: 'usr-admin',
      email: 'admin',
      name: 'Studio Admin',
      role: 'admin',
      passwordHash: crypto
        .createHash('sha256')
        .update('FOLIO_PRESS_DB_SALT_2026::FOLIO2026')
        .digest('hex')
    }],
    sessions: [{ token: 'legacy-session', userId: 'usr-admin', expiresAt: Date.now() + 60000 }],
    issues: []
  };
  delete process.env.ADMIN_USER;
  delete process.env.ADMIN_PASSCODE;
  try {
    const unconfiguredDb = new FolioDatabase(unconfiguredData);
    assert.strictEqual(unconfiguredDb.hasAdminConfigured(), false);
    fs.writeFileSync(
      path.join(legacyDefaultData, 'folio_db.json'),
      JSON.stringify(legacyAdminData)
    );
    const disabledLegacyDb = new FolioDatabase(legacyDefaultData);
    assert.strictEqual(disabledLegacyDb.hasAdminConfigured(), false);
    assert.strictEqual(JSON.parse(
      fs.readFileSync(path.join(legacyDefaultData, 'folio_db.json'), 'utf8')
    ).sessions.length, 0);
  } finally {
    process.env.ADMIN_USER = configuredUser;
    process.env.ADMIN_PASSCODE = configuredPasscode;
    fs.rmSync(unconfiguredData, { recursive: true, force: true });
    fs.rmSync(legacyDefaultData, { recursive: true, force: true });
  }
  fs.writeFileSync(
    path.join(legacyUpgradeData, 'folio_db.json'),
    JSON.stringify(legacyAdminData)
  );
  const upgradedLegacyDb = new FolioDatabase(legacyUpgradeData);
  const upgradedAdminData = JSON.parse(
    fs.readFileSync(path.join(legacyUpgradeData, 'folio_db.json'), 'utf8')
  );
  assert.strictEqual(upgradedLegacyDb.hasAdminConfigured(), true);
  assert.strictEqual(upgradedAdminData.admins[0].email, configuredUser);
  assert.ok(upgradedAdminData.admins[0].passwordHash.startsWith('scrypt$'));
  assert.strictEqual(upgradedAdminData.sessions.length, 0);
  fs.rmSync(legacyUpgradeData, { recursive: true, force: true });

  const server = createServer(tmpData);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const port = server.address().port;
  const base = `http://127.0.0.1:${port}`;

  try {
    // 1. Web Studio HTML + server-info + health
    const studioHtml = await fetch(`${base}/`).then((r) => r.text());
    assert.ok(studioHtml.includes('FOLIO'));

    const info = await fetch(`${base}/api/server-info`).then((r) => r.json());
    assert.ok(info.emulatorUrl && info.localUrl);

    const health = await fetch(`${base}/api/health`).then((r) => r.json());
    assert.strictEqual(health.status, 'ok');
    assert.ok(health.issueCount >= 2);

    // 2. Public readers fetch issues WITHOUT login
    const publicIssuesRes = await fetch(`${base}/api/issues`);
    assert.strictEqual(publicIssuesRes.status, 200);
    const catalog = await publicIssuesRes.json();
    assert.ok(Array.isArray(catalog.issues) && catalog.issues.length >= 2);

    // 3. Unauthenticated studio mutations are rejected with 401
    const unauthPub = await fetch(`${base}/api/issues`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: 'Blocked' })
    });
    assert.strictEqual(unauthPub.status, 401);

    // 4. Admin login succeeds
    const adminLoginRes = await fetch(`${base}/api/admin/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'admin', passcode: process.env.ADMIN_PASSCODE })
    });
    assert.strictEqual(adminLoginRes.status, 200);
    const { token: adminToken, user } = await adminLoginRes.json();
    assert.ok(adminToken);
    assert.strictEqual(user.role, 'admin');

    // Verify /api/auth/me validates Admin token
    const meRes = await fetch(`${base}/api/auth/me`, {
      headers: { Authorization: `Bearer ${adminToken}` }
    });
    assert.strictEqual(meRes.status, 200);

    const weakPasscodeRes = await fetch(`${base}/api/admin/passcode`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        currentPasscode: process.env.ADMIN_PASSCODE,
        newPasscode: 'short'
      })
    });
    assert.strictEqual(weakPasscodeRes.status, 400);

    // PDF and heavy MP4 video uploads must be rejected with 400 (images-only storage)
    const pdfRejectRes = await fetch(`${base}/api/media/upload`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'X-Filename': 'magazine.pdf'
      },
      body: Buffer.from('%PDF-1.4')
    });
    assert.strictEqual(pdfRejectRes.status, 400);

    const mp4RejectRes = await fetch(`${base}/api/media/upload`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'X-Filename': 'heavy-clip.mp4'
      },
      body: Buffer.from('00000018ftypmp42')
    });
    assert.strictEqual(mp4RejectRes.status, 400);

    // 5. Upload sample image binary and verify Range 206 / GET serving
    const sampleBytes = Buffer.from('0123456789ABCDEF');
    const upRes = await fetch(`${base}/api/media/upload`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'X-Filename': 'editorial-cover.png'
      },
      body: sampleBytes
    });
    assert.strictEqual(upRes.status, 201);
    const upData = await upRes.json();
    assert.strictEqual(upData.kind, 'image');

    const rangeRes = await fetch(upData.url, { headers: { Range: 'bytes=0-3' } });
    assert.strictEqual(rangeRes.status, 206);
    const partial = Buffer.from(await rangeRes.arrayBuffer()).toString('utf8');
    assert.strictEqual(partial, '0123');

    const suffixRangeRes = await fetch(upData.url, { headers: { Range: 'bytes=-3' } });
    assert.strictEqual(suffixRangeRes.status, 206);
    assert.strictEqual(Buffer.from(await suffixRangeRes.arrayBuffer()).toString('utf8'), 'DEF');

    for (const invalidRange of ['bytes=5-3', 'bytes=invalid', 'bytes=16-']) {
      const invalidRangeRes = await fetch(upData.url, { headers: { Range: invalidRange } });
      assert.strictEqual(invalidRangeRes.status, 416);
    }

    fs.mkdirSync(path.join(tmpData, 'media', 'not-a-file'));
    const directoryMediaRes = await fetch(`${base}/media/not-a-file`);
    assert.strictEqual(directoryMediaRes.status, 404);
    assert.strictEqual((await fetch(`${base}/api/health`).then((r) => r.json())).status, 'ok');

    // 6. Real-time SSE sync signal stream + publish notification
    const sseAbort = new AbortController();
    const sseRes = await fetch(`${base}/api/sync-stream`, { signal: sseAbort.signal });
    assert.strictEqual(sseRes.status, 200);
    const sseReader = sseRes.body.getReader();
    const decoder = new TextDecoder();
    let sseBuffer = '';
    const readNextEventChunk = async () => {
      while (!sseBuffer.includes('\n\n')) {
        const { value, done } = await sseReader.read();
        if (done) break;
        sseBuffer += decoder.decode(value, { stream: true });
      }
      const idx = sseBuffer.indexOf('\n\n');
      const frame = sseBuffer.slice(0, idx);
      sseBuffer = sseBuffer.slice(idx + 2);
      return frame;
    };

    const helloFrame = await readNextEventChunk();
    assert.ok(helloFrame.includes('event: connected'));

    // Admin publishes new issue with typography & scrim metadata; public reader fetches it
    const pubRes = await fetch(`${base}/api/issues`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${adminToken}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        number: '03',
        type: 'DIGITAL',
        title: 'Shared Cloud Issue',
        subtitle: 'Designed on Web Studio',
        coverSvg: '<svg viewBox="0 0 200 200"><circle cx="100" cy="100" r="60" stroke="accent" fill="none"/></svg>',
        articles: [
          {
            id: 'art_cloud_1',
            category: 'DESIGN',
            title: 'Glass & Brass',
            deck: 'Live scrim control',
            author: 'Studio',
            readTimeMinutes: 3,
            bgScrimAlpha: 0.62,
            fontChoice: 'SANS',
            dropCapEnabled: false,
            blocks: []
          }
        ]
      })
    });
    assert.strictEqual(pubRes.status, 201);
    const pubJson = await pubRes.json();
    const created = pubJson.issue;
    assert.ok(pubJson.syncVersion >= 2);

    const publishSignalFrame = await readNextEventChunk();
    assert.ok(publishSignalFrame.includes('event: sync'));
    assert.ok(publishSignalFrame.includes('issue_published'));
    assert.ok(publishSignalFrame.includes(created.id));
    sseAbort.abort();

    const syncStatus = await fetch(`${base}/api/sync-status`).then((r) => r.json());
    assert.strictEqual(syncStatus.event, 'issue_published');
    assert.strictEqual(syncStatus.issueId, created.id);

    const afterCatalog = await fetch(`${base}/api/issues`).then((r) => r.json());
    const found = afterCatalog.issues.find((i) => i.id === created.id);
    assert.ok(found);
    assert.ok(typeof found.sizeBytes === 'number' && found.sizeBytes > 100);
    assert.ok(found.coverSvg && found.coverSvg.includes('<circle'));
    assert.strictEqual(found.articles[0].bgScrimAlpha, 0.62);
    assert.strictEqual(found.articles[0].fontChoice, 'SANS');
    assert.strictEqual(found.articles[0].dropCapEnabled, false);

    for (let attempt = 0; attempt < 5; attempt += 1) {
      const failedLogin = await fetch(`${base}/api/admin/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: 'admin', passcode: 'incorrect' })
      });
      assert.strictEqual(failedLogin.status, 401);
    }
    const rateLimitedLogin = await fetch(`${base}/api/admin/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'admin', passcode: 'incorrect' })
    });
    assert.strictEqual(rateLimitedLogin.status, 429);

    // 7. Delete issue & logout admin token
    const delRes = await fetch(`${base}/api/issues/${created.id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${adminToken}` }
    });
    assert.strictEqual(delRes.status, 200);

    await fetch(`${base}/api/auth/logout`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${adminToken}` }
    });
    const afterLogoutMe = await fetch(`${base}/api/auth/me`, {
      headers: { Authorization: `Bearer ${adminToken}` }
    });
    assert.strictEqual(afterLogoutMe.status, 401);

    console.log('ALL BACKEND TESTS PASSED');
  } finally {
    server.close();
    fs.rmSync(tmpData, { recursive: true, force: true });
  }
}

runTests().catch((err) => {
  console.error(err);
  process.exit(1);
});

