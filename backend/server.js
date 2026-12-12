const crypto = require('crypto');
const fs = require('fs');
const http = require('http');
const os = require('os');
const path = require('path');
const { URL } = require('url');
const { FolioDatabase } = require('./db');

const PORT = Number(process.env.PORT || 8787);
const PUBLIC_DIR = path.join(__dirname, 'public');

const MIME_MAP = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.gif': 'image/gif'
};

const ALLOWED_IMAGE_EXTS = new Set(['.jpg', '.jpeg', '.png', '.webp', '.gif']);
const ADMIN_LOGIN_MAX_FAILURES = 5;
const ADMIN_LOGIN_WINDOW_MS = 15 * 60 * 1000;

function sendJson(res, status, data) {
  const json = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization, X-Filename',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS'
  });
  res.end(json);
}

function readRawBody(req, maxBytes = 100 * 1024 * 1024) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        reject(new Error('Payload too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks)));
    req.on('error', reject);
  });
}

async function readJsonBody(req) {
  const buf = await readRawBody(req, 10 * 1024 * 1024);
  if (!buf.length) return {};
  return JSON.parse(buf.toString('utf8'));
}

function streamFileWithRanges(req, res, filePath) {
  if (!fs.existsSync(filePath)) {
    res.writeHead(404, { 'Access-Control-Allow-Origin': '*' });
    return res.end('Not Found');
  }
  const stat = fs.statSync(filePath);
  if (!stat.isFile()) {
    res.writeHead(404, { 'Access-Control-Allow-Origin': '*' });
    return res.end('Not Found');
  }
  const total = stat.size;
  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_MAP[ext] || 'application/octet-stream';
  const range = req.headers.range;

  if (range) {
    const match = /^bytes=(\d*)-(\d*)$/i.exec(range.trim());
    if (!match || (!match[1] && !match[2])) {
      return rejectByteRange(res, total);
    }

    let start;
    let end;
    if (!match[1]) {
      const suffixLength = Number(match[2]);
      if (!Number.isSafeInteger(suffixLength) || suffixLength <= 0) {
        return rejectByteRange(res, total);
      }
      start = Math.max(total - suffixLength, 0);
      end = total - 1;
    } else {
      start = Number(match[1]);
      end = match[2] ? Number(match[2]) : total - 1;
    }

    if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) ||
        start < 0 || start >= total || end < start) {
      return rejectByteRange(res, total);
    }

    const chunkEnd = Math.min(end, total - 1);
    res.writeHead(206, {
      'Content-Range': `bytes ${start}-${chunkEnd}/${total}`,
      'Accept-Ranges': 'bytes',
      'Content-Length': chunkEnd - start + 1,
      'Content-Type': contentType,
      'Access-Control-Allow-Origin': '*'
    });
    return pipeFileStream(filePath, res, { start, end: chunkEnd });
  }

  res.writeHead(200, {
    'Content-Length': total,
    'Content-Type': contentType,
    'Accept-Ranges': 'bytes',
    'Access-Control-Allow-Origin': '*'
  });
  return pipeFileStream(filePath, res);
}

function rejectByteRange(res, total) {
  res.writeHead(416, {
    'Content-Range': `bytes */${total}`,
    'Accept-Ranges': 'bytes',
    'Content-Length': 0,
    'Access-Control-Allow-Origin': '*'
  });
  return res.end();
}

function pipeFileStream(filePath, res, options) {
  const stream = fs.createReadStream(filePath, options);
  stream.on('error', () => {
    if (res.headersSent) {
      res.destroy();
    } else {
      res.writeHead(500, { 'Access-Control-Allow-Origin': '*' });
      res.end('Internal Server Error');
    }
  });
  return stream.pipe(res);
}

function getBaseUrl(req) {
  const proto = req.headers['x-forwarded-proto'] || 'http';
  const host = req.headers.host || `localhost:${PORT}`;
  return `${proto}://${host}`;
}

function relativizeMediaUrl(val) {
  if (!val) return '';
  const match = /^https?:\/\/[^/]+(\/media\/.+)$/i.exec(String(val).trim());
  return match ? match[1] : String(val).trim();
}

function relativizeIssueUrls(issue) {
  return {
    ...issue,
    type: 'DIGITAL',
    coverImagePath: relativizeMediaUrl(issue.coverImagePath),
    articles: (issue.articles || []).map((a) => ({
      ...a,
      imagePath: relativizeMediaUrl(a.imagePath),
      backgroundImagePath: relativizeMediaUrl(a.backgroundImagePath),
      blocks: (a.blocks || []).map((b) => ({
        ...b,
        mediaUrl: relativizeMediaUrl(b.mediaUrl)
      }))
    }))
  };
}

function computeIssueSizeBytes(issue, mediaDir) {
  let bytes = Buffer.byteLength(JSON.stringify(issue), 'utf8');
  if (!mediaDir) return bytes;
  const seen = new Set();
  const addMedia = (val) => {
    const rel = relativizeMediaUrl(val);
    if (!rel.startsWith('/media/')) return;
    const fileName = path.basename(decodeURIComponent(rel.slice('/media/'.length)));
    if (seen.has(fileName)) return;
    seen.add(fileName);
    const fullPath = path.join(mediaDir, fileName);
    try {
      if (fs.existsSync(fullPath)) bytes += fs.statSync(fullPath).size;
    } catch {}
  };
  addMedia(issue.coverImagePath);
  for (const a of issue.articles || []) {
    addMedia(a.imagePath);
    addMedia(a.backgroundImagePath);
    for (const b of a.blocks || []) {
      addMedia(b.mediaUrl);
    }
  }
  return bytes;
}

function absolutizeIssueUrls(issue, baseUrl, mediaDir) {
  const fixUrl = (val) => {
    if (!val) return '';
    const rel = relativizeMediaUrl(val);
    if (rel.startsWith('/media/')) {
      return `${baseUrl}${rel}`;
    }
    return val;
  };
  return {
    ...issue,
    sizeBytes: computeIssueSizeBytes(issue, mediaDir),
    coverImagePath: fixUrl(issue.coverImagePath),
    articles: (issue.articles || []).map((a) => ({
      ...a,
      imagePath: fixUrl(a.imagePath),
      backgroundImagePath: fixUrl(a.backgroundImagePath),
      blocks: (a.blocks || []).map((b) => ({
        ...b,
        mediaUrl: fixUrl(b.mediaUrl)
      }))
    }))
  };
}

function extractBearerToken(req) {
  const h = req.headers.authorization || '';
  if (!h.startsWith('Bearer ')) return '';
  return h.slice(7).trim();
}

function isLoopbackAddress(address) {
  const normalized = String(address || '').toLowerCase().split('%')[0];
  return normalized === '::1' ||
    normalized === '0:0:0:0:0:0:0:1' ||
    normalized.startsWith('127.') ||
    normalized.startsWith('::ffff:127.');
}

function isAdminTransportSecure(req) {
  const forwardedProto = String(req.headers['x-forwarded-proto'] || '').split(',')[0].trim().toLowerCase();
  return Boolean(req.socket && req.socket.encrypted) ||
    forwardedProto === 'https' ||
    isLoopbackAddress(req.socket && req.socket.remoteAddress);
}

function getLocalLanIps() {
  const nets = os.networkInterfaces();
  const ips = [];
  for (const name of Object.keys(nets)) {
    for (const net of nets[name] || []) {
      if (net.family === 'IPv4' && !net.internal) {
        ips.push(net.address);
      }
    }
  }
  return ips;
}

function createServer(overrideDataDir) {
  const dataDir = overrideDataDir || process.env.DATA_DIR || path.join(__dirname, 'data');
  const db = new FolioDatabase(dataDir);
  const failedAdminLogins = new Map();

  let syncVersion = 1;
  let lastSignal = {
    version: syncVersion,
    event: 'ready',
    issueId: null,
    title: '',
    timestamp: Date.now()
  };
  const sseClients = new Set();

  const emitSyncSignal = (eventName, issueSummary = {}) => {
    syncVersion += 1;
    lastSignal = {
      version: syncVersion,
      event: eventName,
      issueId: issueSummary.id || null,
      title: issueSummary.title || '',
      timestamp: Date.now()
    };
    const payload = `id: ${syncVersion}\nevent: sync\ndata: ${JSON.stringify(lastSignal)}\n\n`;
    for (const clientRes of Array.from(sseClients)) {
      try {
        clientRes.write(payload);
      } catch {
        sseClients.delete(clientRes);
      }
    }
  };

  const sseHeartbeat = setInterval(() => {
    for (const clientRes of Array.from(sseClients)) {
      try {
        clientRes.write(': ping\n\n');
      } catch {
        sseClients.delete(clientRes);
      }
    }
  }, 25000);
  if (typeof sseHeartbeat.unref === 'function') sseHeartbeat.unref();

  const requestHandler = async (req, res) => {
    if (req.method === 'OPTIONS') {
      res.writeHead(204, {
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Headers': 'Content-Type, Authorization, X-Filename',
        'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS'
      });
      return res.end();
    }

    const urlObj = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
    const pathname = urlObj.pathname;

    try {
      // Desktop / Mac Web Design Studio UI
      if (req.method === 'GET' && (pathname === '/' || pathname === '/studio')) {
        if (!isAdminTransportSecure(req)) {
          res.writeHead(403, {
            'Content-Type': 'text/plain; charset=utf-8',
            'Cache-Control': 'no-store'
          });
          return res.end('Open the Studio locally or through an HTTPS reverse proxy.');
        }
        const htmlPath = path.join(PUBLIC_DIR, 'studio.html');
        if (fs.existsSync(htmlPath)) {
          res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
          return fs.createReadStream(htmlPath).pipe(res);
        }
      }

      if (req.method === 'GET' && pathname === '/api/server-info') {
        const lanIps = getLocalLanIps();
        return sendJson(res, 200, {
          port: PORT,
          emulatorUrl: `http://10.0.2.2:${PORT}`,
          localUrl: `http://localhost:${PORT}`,
          lanUrls: lanIps.map((ip) => `http://${ip}:${PORT}`)
        });
      }

      if (req.method === 'GET' && pathname === '/api/health') {
        return sendJson(res, 200, {
          status: 'ok',
          service: 'folio-press-backend',
          issueCount: db.getIssues().length,
          syncVersion,
          timestamp: Date.now()
        });
      }

      // Lightweight signal state probe for instant change checks
      if (req.method === 'GET' && pathname === '/api/sync-status') {
        return sendJson(res, 200, lastSignal);
      }

      // Real-time Server-Sent Events (SSE) push stream: notifies readers when new issues publish
      if (req.method === 'GET' && pathname === '/api/sync-stream') {
        res.writeHead(200, {
          'Content-Type': 'text/event-stream; charset=utf-8',
          'Cache-Control': 'no-cache, no-transform',
          Connection: 'keep-alive',
          'Access-Control-Allow-Origin': '*'
        });
        res.write(`id: ${syncVersion}\nevent: connected\ndata: ${JSON.stringify(lastSignal)}\n\n`);
        sseClients.add(res);
        req.on('close', () => {
          sseClients.delete(res);
        });
        return;
      }

      // ---- PUBLIC VIEWER ENDPOINTS (No reader login needed; reading state stays on phone) ----
      if (req.method === 'GET' && pathname === '/api/issues') {
        const baseUrl = getBaseUrl(req);
        const issues = db.getIssues().map((item) => absolutizeIssueUrls(item, baseUrl, db.mediaDir));
        return sendJson(res, 200, { issues });
      }

      if (req.method === 'GET' && pathname.startsWith('/media/')) {
        const safeName = path.basename(decodeURIComponent(pathname.slice('/media/'.length)));
        return streamFileWithRanges(req, res, path.join(db.mediaDir, safeName));
      }

      // ---- ADMIN-ONLY AUTHENTICATION FOR DESIGN STUDIO ----
      if (req.method === 'POST' && pathname === '/api/admin/login') {
        if (!isAdminTransportSecure(req)) {
          return sendJson(res, 403, {
            error: 'Admin sign-in requires HTTPS. Open the Studio locally or through an HTTPS reverse proxy.'
          });
        }
        if (!db.hasAdminConfigured()) {
          return sendJson(res, 503, {
            error: 'Admin is not configured. Set ADMIN_USER and a 12+ character ADMIN_PASSCODE, then restart the server.'
          });
        }
        const clientKey = req.socket.remoteAddress || 'unknown';
        const now = Date.now();
        for (const [key, state] of failedAdminLogins) {
          if (now >= state.windowEndsAt) failedAdminLogins.delete(key);
        }
        const attemptState = failedAdminLogins.get(clientKey);
        if (attemptState && attemptState.failures >= ADMIN_LOGIN_MAX_FAILURES && now < attemptState.windowEndsAt) {
          return sendJson(res, 429, {
            error: 'Too many failed sign-in attempts. Try again later.',
            retryAfterSeconds: Math.ceil((attemptState.windowEndsAt - now) / 1000)
          });
        }
        const body = await readJsonBody(req);
        const identifier = body.username || body.email || '';
        const passcode = body.passcode || body.password || '';
        const session = db.authenticateAdmin(identifier, passcode);
        if (!session) {
          const current = failedAdminLogins.get(clientKey);
          if (!current || now >= current.windowEndsAt) {
            failedAdminLogins.set(clientKey, {
              failures: 1,
              windowEndsAt: now + ADMIN_LOGIN_WINDOW_MS
            });
          } else {
            current.failures += 1;
          }
          return sendJson(res, 401, { error: 'Invalid Admin credentials' });
        }
        failedAdminLogins.delete(clientKey);
        return sendJson(res, 200, session);
      }

      if (req.method === 'GET' && pathname === '/api/auth/me') {
        if (!isAdminTransportSecure(req)) {
          return sendJson(res, 403, { error: 'Admin API requires HTTPS for remote clients.' });
        }
        const admin = db.getSessionAdmin(extractBearerToken(req));
        if (!admin) return sendJson(res, 401, { error: 'Admin session expired' });
        return sendJson(res, 200, { user: admin });
      }

      if (req.method === 'POST' && pathname === '/api/auth/logout') {
        if (!isAdminTransportSecure(req)) {
          return sendJson(res, 403, { error: 'Admin API requires HTTPS for remote clients.' });
        }
        db.revokeSession(extractBearerToken(req));
        return sendJson(res, 200, { ok: true });
      }

      // Protect all mutating / design studio endpoints with Admin session
      if (!isAdminTransportSecure(req)) {
        return sendJson(res, 403, { error: 'Admin API requires HTTPS for remote clients.' });
      }
      const adminUser = db.getSessionAdmin(extractBearerToken(req));
      if (!adminUser) {
        return sendJson(res, 401, { error: 'Admin login required' });
      }

      if (req.method === 'POST' && pathname === '/api/admin/passcode') {
        const { currentPasscode, newPasscode } = await readJsonBody(req);
        const out = db.changeAdminPassword(
          adminUser.id,
          currentPasscode,
          newPasscode,
          extractBearerToken(req)
        );
        if (out.error) return sendJson(res, 400, { error: out.error });
        return sendJson(res, 200, { ok: true });
      }

      if (req.method === 'POST' && pathname === '/api/media/upload') {
        const rawName = String(req.headers['x-filename'] || 'upload.bin');
        const ext = path.extname(rawName).toLowerCase() || '.bin';
        if (!ALLOWED_IMAGE_EXTS.has(ext)) {
          return sendJson(res, 400, {
            error: 'Only image uploads (.jpg, .png, .webp, .gif) are allowed. Use YouTube or Vimeo links for video.'
          });
        }
        const safeBase = path.basename(rawName, ext).replace(/[^a-zA-Z0-9_-]+/g, '_').slice(0, 32) || 'image';
        const storedName = `${safeBase}_${Date.now()}_${crypto.randomBytes(3).toString('hex')}${ext}`;
        const destPath = path.join(db.mediaDir, storedName);
        const buf = await readRawBody(req, 15 * 1024 * 1024);
        fs.writeFileSync(destPath, buf);

        const baseUrl = getBaseUrl(req);
        return sendJson(res, 201, {
          url: `${baseUrl}/media/${storedName}`,
          relativePath: `/media/${storedName}`,
          kind: 'image',
          size: buf.length
        });
      }

      if (req.method === 'POST' && pathname === '/api/issues') {
        const incoming = await readJsonBody(req);
        if (!incoming || !incoming.title) {
          return sendJson(res, 400, { error: 'Issue title required' });
        }
        const clean = relativizeIssueUrls({
          id: incoming.id || `issue-${Date.now()}`,
          number: incoming.number || '01',
          type: 'DIGITAL',
          title: incoming.title,
          subtitle: incoming.subtitle || '',
          date: incoming.date || 'DEC 2026',
          coverStyle: incoming.coverStyle || 'SWISS',
          accentHex: incoming.accentHex || '#B83A2D',
          coverImagePath: incoming.coverImagePath || '',
          coverSvg: typeof incoming.coverSvg === 'string' ? incoming.coverSvg : '',
          featuredQuote: incoming.featuredQuote || '',
          featuredQuoteAuthor: incoming.featuredQuoteAuthor || '',
          articles: Array.isArray(incoming.articles) ? incoming.articles : [],
          updatedAt: Date.now()
        });
        const saved = db.upsertIssue(clean);
        emitSyncSignal('issue_published', saved);
        return sendJson(res, 201, {
          issue: absolutizeIssueUrls(saved, getBaseUrl(req), db.mediaDir),
          syncVersion
        });
      }

      if (req.method === 'DELETE' && pathname.startsWith('/api/issues/')) {
        const id = decodeURIComponent(pathname.slice('/api/issues/'.length));
        const deleted = db.deleteIssue(id);
        if (!deleted) return sendJson(res, 404, { error: 'Issue not found' });
        emitSyncSignal('issue_deleted', { id });
        return sendJson(res, 200, { ok: true, syncVersion });
      }

      sendJson(res, 404, { error: 'Endpoint not found' });
    } catch (err) {
      sendJson(res, 500, { error: err.message || 'Internal server error' });
    }
  };
  const server = http.createServer(requestHandler);

  server.on('close', () => {
    clearInterval(sseHeartbeat);
    for (const clientRes of Array.from(sseClients)) {
      try {
        clientRes.end();
      } catch {}
    }
    sseClients.clear();
  });

  return server;
}

if (require.main === module) {
  const server = createServer();
  server.listen(PORT, '0.0.0.0', () => {
    console.log(`FOLIO // PRESS backend + Web Studio listening on http://localhost:${PORT}`);
    console.log(`Android Emulator URL: http://10.0.2.2:${PORT}`);
    for (const ip of getLocalLanIps()) {
      console.log(`Phone / Mac on same Wi-Fi URL: http://${ip}:${PORT}`);
    }
  });
}

module.exports = { createServer, isAdminTransportSecure };

