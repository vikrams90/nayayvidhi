const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const MIN_ADMIN_PASSCODE_LENGTH = 12;
const MAX_ADMIN_PASSCODE_LENGTH = 128;
const LEGACY_DEFAULT_PASSCODE = 'FOLIO2026';

function hashPassword(password) {
  const cleanPassword = String(password || '');
  if (cleanPassword.length > MAX_ADMIN_PASSCODE_LENGTH) {
    throw new Error(`Admin passcodes must be no more than ${MAX_ADMIN_PASSCODE_LENGTH} characters.`);
  }
  const salt = crypto.randomBytes(16);
  const digest = crypto.scryptSync(cleanPassword, salt, 64);
  return `scrypt$${salt.toString('hex')}$${digest.toString('hex')}`;
}

function legacyHashPassword(password) {
  return crypto
    .createHash('sha256')
    .update(`FOLIO_PRESS_DB_SALT_2026::${String(password || '')}`)
    .digest('hex');
}

function verifyPassword(password, storedHash) {
  if (typeof storedHash !== 'string') return false;
  const cleanPassword = String(password || '');
  if (cleanPassword.length > MAX_ADMIN_PASSCODE_LENGTH) return false;
  const parts = storedHash.split('$');
  if (parts.length === 3 && parts[0] === 'scrypt') {
    const salt = Buffer.from(parts[1], 'hex');
    const storedDigest = Buffer.from(parts[2], 'hex');
    if (salt.length !== 16 || storedDigest.length !== 64) return false;
    const candidate = crypto.scryptSync(cleanPassword, salt, storedDigest.length);
    return crypto.timingSafeEqual(candidate, storedDigest);
  }

  const legacyDigest = Buffer.from(legacyHashPassword(cleanPassword), 'hex');
  const storedDigest = Buffer.from(storedHash, 'hex');
  return storedDigest.length === legacyDigest.length &&
    crypto.timingSafeEqual(legacyDigest, storedDigest);
}

const DEFAULT_ISSUES = [
  {
    id: 'issue-01',
    number: '01',
    type: 'DIGITAL',
    title: 'The Architecture of Silence',
    subtitle: 'Why quiet spaces, tactile paper, and unhurried craft endure in a loud decade.',
    date: 'NOV 2026',
    coverStyle: 'SWISS',
    accentHex: '#B83A2D',
    coverImagePath: '',
    featuredQuote: 'Silence is not the absence of thought—it is the acoustic room where thought becomes legible.',
    featuredQuoteAuthor: 'Julian Vance, Architectural Critic',
    articles: [
      {
        id: 'art-101',
        category: 'ARCHITECTURE',
        title: 'Concrete, Timber & Acoustic Calm',
        deck: 'Inside studios where daylight, lime plaster, and measured stillness replace open-plan noise.',
        author: 'Julian Vance',
        date: 'NOV 2026',
        backgroundStyle: 'WARM_PARCHMENT',
        frameStyle: 'DOUBLE_PRINT',
        accentHex: '#B83A2D',
        fontChoice: 'SERIF',
        dropCapEnabled: true,
        pullQuote: 'A room should never shout for your attention; it should lower your pulse the moment the latch clicks shut.',
        blocks: [
          {
            id: 'b-101-1',
            type: 'PARAGRAPH',
            text: 'For half a century, modern interiors treated silence as an afterthought—something to be patched later with acoustic foam rather than designed from the first elevation drawing.'
          },
          {
            id: 'b-101-2',
            type: 'HEADING',
            text: 'Material Honesty'
          },
          {
            id: 'b-101-3',
            type: 'PARAGRAPH',
            text: 'In Kyoto and rural Switzerland, a quieter school of architects has spent the last decade reversing that equation. By pairing porous lime plaster with deeply recessed timber mullions, they treat silence not as the mere absence of sound, but as a tangible building material with weight, warmth, and grain.'
          },
          {
            id: 'b-101-4',
            type: 'QUOTE',
            text: 'A room should never shout for your attention; it should lower your pulse the moment the latch clicks shut.'
          },
          {
            id: 'b-101-5',
            type: 'CALLOUT',
            title: 'STUDIO PRINCIPLE',
            text: 'Porous lime plaster absorbs harsh mid-frequency chatter while narrow vertical daylight reveals anchor the eye to the slow arc of the sun.'
          }
        ]
      },
      {
        id: 'art-102',
        category: 'ANALOG CRAFT',
        title: 'In Praise of Mechanical Resistance',
        deck: 'Why switches that click, dials with weighted inertia, and paper pages outlast frictionless glass.',
        author: 'Clara Lindqvist',
        date: 'NOV 2026',
        backgroundStyle: 'DEFAULT',
        frameStyle: 'CLASSIC_HAIRLINE',
        accentHex: '#B83A2D',
        fontChoice: 'SERIF',
        dropCapEnabled: true,
        pullQuote: 'When every interaction requires zero effort, nothing we touch leaves a memory.',
        body: 'For twenty years, industrial design chased a single dogma: remove every ounce of friction between human intent and machine execution.\n\n## Tactile Memory\n\nYet human hands evolved to read texture, detent, and mass. Deliberate resistance is not inefficiency—it is feedback, presence, and respect for human attention.'
      }
    ]
  },
  {
    id: 'issue-02',
    number: '02',
    type: 'DIGITAL',
    title: 'Future Craft & Minimal Systems',
    subtitle: 'Tools built with zero clutter, pitch-black OLED discipline, and human-scale longevity.',
    date: 'DEC 2026',
    coverStyle: 'NOCTURNE',
    accentHex: '#D97706',
    coverImagePath: '',
    featuredQuote: 'The best tool disappears in the hand until the exact second you need its edge.',
    featuredQuoteAuthor: 'Elena Rostova, Systems Essayist',
    articles: [
      {
        id: 'art-201',
        category: 'SYSTEMS PHILOSOPHY',
        title: 'Zero-Bloat Software & The Black Canvas',
        deck: 'Why pure black pixels, single-file architectures, and offline-first thinking feel radical again.',
        author: 'Elena Rostova',
        date: 'DEC 2026',
        backgroundStyle: 'OBSIDIAN_NOIR',
        frameStyle: 'CORNER_BRACKETS',
        accentHex: '#D97706',
        fontChoice: 'SERIF',
        dropCapEnabled: true,
        pullQuote: 'Every unnecessary border, badge, and background sync is a tax on clarity.',
        body: 'Open most modern applications and you are greeted by a committee of competing demands: onboarding pop-ups, notification badges, cloud sync spinners, and three rows of navigation icons.\n\n## True-Black Ergonomics\n\nContrast that with an OLED canvas stripped back to pure black and crisp white typography. Battery consumption drops, eye strain vanishes at midnight, and the reader becomes the brightest presence in the room.'
      }
    ]
  }
];

class FolioDatabase {
  constructor(dataDir) {
    this.dataDir = dataDir;
    this.mediaDir = path.join(dataDir, 'media');
    this.dbFile = path.join(dataDir, 'folio_db.json');
    this.ensureReady();
  }

  ensureReady() {
    if (!fs.existsSync(this.dataDir)) fs.mkdirSync(this.dataDir, { recursive: true });
    if (!fs.existsSync(this.mediaDir)) fs.mkdirSync(this.mediaDir, { recursive: true });

    const adminUser = String(process.env.ADMIN_USER || '').trim();
    const adminPass = String(process.env.ADMIN_PASSCODE || '');
    if (adminPass && adminPass.length < MIN_ADMIN_PASSCODE_LENGTH) {
      throw new Error(`ADMIN_PASSCODE must be at least ${MIN_ADMIN_PASSCODE_LENGTH} characters.`);
    }
    if (adminPass.length > MAX_ADMIN_PASSCODE_LENGTH) {
      throw new Error(`ADMIN_PASSCODE must be no more than ${MAX_ADMIN_PASSCODE_LENGTH} characters.`);
    }
    const canSeedAdmin = Boolean(adminUser && adminPass.length >= MIN_ADMIN_PASSCODE_LENGTH);

    if (!fs.existsSync(this.dbFile)) {
      const initial = {
        admins: canSeedAdmin ? [{
            id: 'usr-admin',
            email: adminUser.toLowerCase(),
            name: 'Studio Admin',
            role: 'admin',
            passwordHash: hashPassword(adminPass),
            createdAt: Date.now()
          }] : [],
        sessions: [],
        issues: DEFAULT_ISSUES
      };
      this.write(initial);
      return;
    }

    const db = this.read();
    let changed = false;
    const legacyDefaultHash = legacyHashPassword(LEGACY_DEFAULT_PASSCODE);
    for (const admin of db.admins || []) {
      if (admin.passwordHash !== legacyDefaultHash) continue;
      if (canSeedAdmin) {
        admin.email = adminUser.toLowerCase();
        admin.passwordHash = hashPassword(adminPass);
        admin.disabled = false;
      } else {
        admin.disabled = true;
      }
      changed = true;
    }

    if (canSeedAdmin && !(db.admins || []).some((admin) => !admin.disabled)) {
      db.admins = db.admins || [];
      db.admins.push({
        id: `usr-admin-${crypto.randomBytes(6).toString('hex')}`,
        email: adminUser.toLowerCase(),
        name: 'Studio Admin',
        role: 'admin',
        passwordHash: hashPassword(adminPass),
        createdAt: Date.now()
      });
      changed = true;
    }
    if (changed) {
      db.sessions = [];
      this.write(db);
    }
  }

  read() {
    try {
      const raw = fs.readFileSync(this.dbFile, 'utf8');
      const parsed = JSON.parse(raw);
      // Migrate smoothly if db previously used `users`
      if (!parsed.admins && Array.isArray(parsed.users)) {
        parsed.admins = parsed.users.filter((u) => u.role === 'admin');
        delete parsed.users;
      }
      if (parsed && Array.isArray(parsed.issues)) return parsed;
    } catch {}
    return { admins: [], sessions: [], issues: [] };
  }

  write(data) {
    const tmp = `${this.dbFile}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(data, null, 2), 'utf8');
    fs.renameSync(tmp, this.dbFile);
  }

  sanitizeUser(user) {
    if (!user) return null;
    const { passwordHash, ...safe } = user;
    return safe;
  }

  authenticateAdmin(identifier, password) {
    const cleanId = String(identifier || '').trim().toLowerCase();
    const db = this.read();
    const admin = (db.admins || []).find(
      (u) => !u.disabled && (u.email === cleanId || u.name.toLowerCase() === cleanId)
    );
    if (!admin || !verifyPassword(password, admin.passwordHash)) {
      return null;
    }
    if (!admin.passwordHash.startsWith('scrypt$')) {
      admin.passwordHash = hashPassword(password);
    }
    const token = crypto.randomBytes(24).toString('hex');
    const now = Date.now();
    db.sessions = (db.sessions || []).filter((s) => s.expiresAt > now);
    db.sessions.push({
      token,
      userId: admin.id,
      expiresAt: now + 30 * 24 * 60 * 60 * 1000
    });
    this.write(db);
    return { token, user: this.sanitizeUser(admin) };
  }

  getSessionAdmin(token) {
    if (!token) return null;
    const db = this.read();
    const now = Date.now();
    const sess = (db.sessions || []).find((s) => s.token === token && s.expiresAt > now);
    if (!sess) return null;
    const admin = (db.admins || []).find((u) => u.id === sess.userId);
    if (!admin || admin.disabled) return null;
    return this.sanitizeUser(admin);
  }

  revokeSession(token) {
    if (!token) return;
    const db = this.read();
    db.sessions = (db.sessions || []).filter((s) => s.token !== token);
    this.write(db);
  }

  changeAdminPassword(userId, currentPassword, newPassword, currentToken = '') {
    if (!newPassword || String(newPassword).length < MIN_ADMIN_PASSCODE_LENGTH) {
      return { error: `New passcode must be at least ${MIN_ADMIN_PASSCODE_LENGTH} characters` };
    }
    if (String(newPassword).length > MAX_ADMIN_PASSCODE_LENGTH) {
      return { error: `New passcode must be no more than ${MAX_ADMIN_PASSCODE_LENGTH} characters` };
    }
    const db = this.read();
    const admin = (db.admins || []).find((u) => u.id === userId);
    if (!admin || admin.disabled || !verifyPassword(currentPassword, admin.passwordHash)) {
      return { error: 'Current passcode is incorrect' };
    }
    admin.passwordHash = hashPassword(newPassword);
    db.sessions = (db.sessions || []).filter(
      (session) => session.userId !== userId || session.token === currentToken
    );
    this.write(db);
    return { ok: true };
  }

  getIssues() {
    return this.read().issues || [];
  }

  hasAdminConfigured() {
    return (this.read().admins || []).some((admin) => !admin.disabled);
  }

  upsertIssue(issueObj) {
    const db = this.read();
    const idx = db.issues.findIndex((i) => i.id === issueObj.id);
    if (idx >= 0) db.issues[idx] = issueObj;
    else db.issues.push(issueObj);
    this.write(db);
    return issueObj;
  }

  deleteIssue(issueId) {
    const db = this.read();
    const prevLen = db.issues.length;
    db.issues = db.issues.filter((i) => i.id !== issueId);
    if (db.issues.length === prevLen) return false;
    this.write(db);
    return true;
  }
}

module.exports = { FolioDatabase, hashPassword };
