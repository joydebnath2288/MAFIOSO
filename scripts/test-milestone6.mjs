import { execSync } from 'node:child_process';
import http from 'node:http';
import pkg from '../e2e/node_modules/playwright/index.js';
const { chromium } = pkg;

const BASE_URL = process.env.MAFIOSO_TEST_BASE_URL || 'http://localhost';

async function apiSession(email, password) {
  const cookieJar = new Map();

  function updateCookies(headers) {
    const setCookies = headers.getSetCookie ? headers.getSetCookie() : [];
    for (const sc of setCookies) {
      const pair = sc.split(';')[0];
      const eq = pair.indexOf('=');
      if (eq > 0) {
        const name = pair.slice(0, eq).trim();
        const val = pair.slice(eq + 1).trim();
        if (val) {
          cookieJar.set(name, val);
        } else {
          cookieJar.delete(name);
        }
      }
    }
  }

  function cookieHeader() {
    return Array.from(cookieJar.entries())
      .map(([k, v]) => `${k}=${v}`)
      .join('; ');
  }

  let csrfToken = null;

  async function req(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = { ...(options.headers || {}) };
    const cookie = cookieHeader();
    if (cookie) {
      headers['Cookie'] = cookie;
    }
    if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method) && csrfToken) {
      headers['X-CSRF-Token'] = csrfToken;
    }
    let body = options.body;
    if (body && typeof body === 'object' && !(body instanceof FormData)) {
      headers['Content-Type'] = 'application/json';
      body = JSON.stringify(body);
    }
    const resp = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body,
    });
    updateCookies(resp.headers);
    const ct = resp.headers.get('content-type') || '';
    const json = ct.includes('application/json') ? await resp.json() : null;
    if (json && json.data && json.data.csrfToken) {
      csrfToken = json.data.csrfToken;
    }
    return { status: resp.status, ok: resp.ok, headers: resp.headers, json };
  }

  const csrfRes = await req('/api/v1/auth/csrf');
  if (!csrfRes.ok) {
    throw new Error(`Failed to get CSRF token: ${csrfRes.status}`);
  }
  const loginRes = await req('/api/v1/auth/login', {
    method: 'POST',
    body: { email, password },
  });
  if (!loginRes.ok) {
    throw new Error(`Failed login for ${email}: ${loginRes.status} ${JSON.stringify(loginRes.json)}`);
  }

  return { req, user: loginRes.json.data.user, cookieHeader };
}

async function registerStudentViaApi(fullName, email, password) {
  const tempJar = new Map();
  const csrfResp = await fetch(`${BASE_URL}/api/v1/auth/csrf`);
  for (const sc of csrfResp.headers.getSetCookie()) {
    const [k, v] = sc.split(';')[0].split('=');
    tempJar.set(k.trim(), v.trim());
  }
  const csrfJson = await csrfResp.json();
  const csrf = csrfJson.data.csrfToken;
  const regResp = await fetch(`${BASE_URL}/api/v1/auth/register`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Cookie: Array.from(tempJar.entries()).map(([k, v]) => `${k}=${v}`).join('; '),
      'X-CSRF-Token': csrf,
    },
    body: JSON.stringify({
      fullName,
      email,
      password,
      confirmPassword: password,
      phoneNumber: '+8801711223344',
    }),
  });
  if (!regResp.ok) {
    throw new Error(`Student register failed: ${regResp.status}`);
  }
  return (await regResp.json()).data.user;
}

function rawWsUpgradeProbe(path, headers = {}) {
  return new Promise((resolve, reject) => {
    const url = new URL(`${BASE_URL}${path}`);
    const req = http.request({
      host: url.hostname,
      port: url.port || 80,
      path: url.pathname,
      method: 'GET',
      headers: {
        Connection: 'Upgrade',
        Upgrade: 'websocket',
        'Sec-WebSocket-Version': '13',
        'Sec-WebSocket-Key': Buffer.from('mafioso-ws-probe').toString('base64'),
        ...headers,
      },
    });
    req.on('response', (res) => {
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => {
        resolve({
          upgraded: false,
          statusCode: res.statusCode,
          body: Buffer.concat(chunks).toString('utf8'),
        });
      });
    });
    req.on('upgrade', (_res, socket) => {
      socket.destroy();
      resolve({ upgraded: true, statusCode: 101, body: '' });
    });
    req.on('error', reject);
    req.end();
  });
}

async function loginInBrowser(page, email, password) {
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  await page.fill('input[name="email"]', email);
  await page.fill('input[name="password"]', password);
  await Promise.all([
    page.waitForURL((url) => !url.pathname.endsWith('/login'), { timeout: 15000 }),
    page.click('button[type="submit"]'),
  ]);
}

async function runTests() {
  console.log('=====================================================');
  console.log('  MAFIOSO Milestone 6 WebSocket & Chat E2E Suite');
  console.log('=====================================================\n');

  let passed = 0;
  let failed = 0;

  function assert(condition, message) {
    if (condition) {
      console.log(`[PASS] ${message}`);
      passed++;
    } else {
      console.error(`[FAIL] ${message}`);
      failed++;
    }
  }

  const ts = Date.now();
  const studentAEmail = `m6.studentA.${ts}@example.com`;
  const studentBEmail = `m6.studentB.${ts}@example.com`;
  const studentPass = 'StudentPass#2026';

  const adminEmail = 'admin@gmail.com';
  const adminPass = 'Admin123#';

  const consultant1Email = `m6.consultant1.${ts}@example.com`;
  const consultant2Email = `m6.consultant2.${ts}@example.com`;
  const consultantPass = 'ConsultPass#2026';

  let browser;
  try {
    // -------------------------------------------------------------------------
    // 1. Unauthenticated & Origin Security Probes
    // -------------------------------------------------------------------------
    console.log('--- 1. Unauthenticated & Origin Security Checks ---');
    const unauthConvResp = await fetch(`${BASE_URL}/api/v1/chat/conversations`);
    assert(unauthConvResp.status === 401, `Unauthenticated GET /api/v1/chat/conversations -> 401 (got ${unauthConvResp.status})`);

    const unauthUnreadResp = await fetch(`${BASE_URL}/api/v1/chat/unread-count`);
    assert(unauthUnreadResp.status === 401, `Unauthenticated GET /api/v1/chat/unread-count -> 401 (got ${unauthUnreadResp.status})`);

    const unauthWsProbe = await rawWsUpgradeProbe('/ws/chat', { Origin: BASE_URL });
    assert(!unauthWsProbe.upgraded && unauthWsProbe.statusCode === 401,
      `Unauthenticated WebSocket upgrade /ws/chat rejected with 401 (got ${unauthWsProbe.statusCode})`);

    // -------------------------------------------------------------------------
    // 2. Provision Accounts & Consultant Assignment
    // -------------------------------------------------------------------------
    console.log('\n--- 2. Provisioning Accounts & Assignment ---');
    await registerStudentViaApi(`M6 Student A ${ts}`, studentAEmail, studentPass);
    await registerStudentViaApi(`M6 Student B ${ts}`, studentBEmail, studentPass);

    const admin = await apiSession(adminEmail, adminPass);
    const c1Create = await admin.req('/api/v1/admin/consultants', {
      method: 'POST',
      body: {
        fullName: `M6 Advisor One ${ts}`,
        email: consultant1Email,
        phoneNumber: '+447700900331',
        password: consultantPass,
        confirmPassword: consultantPass,
      },
    });
    assert(c1Create.status === 201, 'Admin created Consultant 1');
    const consultant1Id = c1Create.json.data.id;

    const c2Create = await admin.req('/api/v1/admin/consultants', {
      method: 'POST',
      body: {
        fullName: `M6 Advisor Two ${ts}`,
        email: consultant2Email,
        phoneNumber: '+447700900332',
        password: consultantPass,
        confirmPassword: consultantPass,
      },
    });
    assert(c2Create.status === 201, 'Admin created Consultant 2 (unassigned)');
    const consultant2Id = c2Create.json.data.id;

    const studentA = await apiSession(studentAEmail, studentPass);
    const studentB = await apiSession(studentBEmail, studentPass);
    const consultant1 = await apiSession(consultant1Email, consultantPass);
    const consultant2 = await apiSession(consultant2Email, consultantPass);

    // Cross-site Origin check with valid authenticated cookie
    const badOriginProbe = await rawWsUpgradeProbe('/ws/chat', {
      Cookie: studentA.cookieHeader(),
      Origin: 'https://evil-attacker.example',
    });
    assert(!badOriginProbe.upgraded && badOriginProbe.statusCode === 403,
      `Cross-site WebSocket Origin rejected with 403 (got ${badOriginProbe.statusCode})`);

    const goodWsProbe = await rawWsUpgradeProbe('/ws/chat', {
      Cookie: studentA.cookieHeader(),
      Origin: BASE_URL,
    });
    assert(goodWsProbe.upgraded && goodWsProbe.statusCode === 101,
      `Authenticated same-origin WebSocket upgrade succeeds with 101 (got ${goodWsProbe.statusCode})`);

    // Student A creates application and Admin assigns Consultant 1
    const appCreate = await studentA.req('/api/v1/student/applications', {
      method: 'POST',
      body: {
        degreeLevel: 'MSc',
        preferredSubject: 'Artificial Intelligence',
        intendedIntake: 'September 2026',
        preferredUniversity: 'University of Edinburgh',
        preferredLocation: 'Edinburgh',
      },
    });
    assert(appCreate.status === 201, 'Student A submitted study application');
    const appId = appCreate.json.data.id;

    const assignRes = await admin.req(`/api/v1/admin/applications/${appId}/assign-consultant`, {
      method: 'POST',
      body: { consultantId: consultant1Id, note: 'Assigning advisor for M6 live chat' },
    });
    assert(assignRes.status === 200, 'Admin assigned Consultant 1 to Student A application');

    // -------------------------------------------------------------------------
    // 3. Conversation Access Control & Anti-Spoofing Checks
    // -------------------------------------------------------------------------
    console.log('\n--- 3. Conversation Access Control & Anti-Spoofing ---');
    const openAssigned = await studentA.req('/api/v1/chat/conversations', {
      method: 'POST',
      body: { consultantId: consultant1Id, studentId: studentB.user.id },
    });
    assert(openAssigned.status === 200 && openAssigned.json.data.student.id === studentA.user.id,
      'Student A opens assigned conversation and server ignores spoofed studentId in body');
    const convId = openAssigned.json.data.id;

    const openUnassigned = await studentA.req('/api/v1/chat/conversations', {
      method: 'POST',
      body: { consultantId: consultant2Id },
    });
    assert(openUnassigned.status === 403, `Student A cannot chat with unassigned Consultant 2 (403, got ${openUnassigned.status})`);

    const studentBRead = await studentB.req(`/api/v1/chat/conversations/${convId}/messages`);
    assert(studentBRead.status === 403, `Student B cannot access Student A conversation (403, got ${studentBRead.status})`);

    const consultant2Read = await consultant2.req(`/api/v1/chat/conversations/${convId}/messages`);
    assert(consultant2Read.status === 403, `Unassigned Consultant 2 cannot access conversation (403, got ${consultant2Read.status})`);

    const consultant2Send = await consultant2.req(`/api/v1/chat/conversations/${convId}/messages`, {
      method: 'POST',
      body: { body: 'Unauthorized probe' },
    });
    assert(consultant2Send.status === 403, `Unassigned Consultant 2 cannot send message (403, got ${consultant2Send.status})`);

    const adminSend = await admin.req(`/api/v1/chat/conversations/${convId}/messages`, {
      method: 'POST',
      body: { body: 'Admin should not send as participant' },
    });
    assert(adminSend.status === 403, `Admin read-only oversight cannot send participant messages (403, got ${adminSend.status})`);

    const adminOversightRead = await admin.req(`/api/v1/chat/conversations/${convId}/messages`);
    assert(adminOversightRead.status === 200 && adminOversightRead.json.data.conversation.readOnly === true,
      'Admin can view conversation in read-only oversight mode');

    // -------------------------------------------------------------------------
    // 4. Playwright Multi-Browser Real-Time Chat, Presence, Unread & Refresh
    // -------------------------------------------------------------------------
    console.log('\n--- 4. Playwright Real-Time WebSocket Delivery & UI ---');
    browser = await chromium.launch({ headless: true, channel: 'chrome' });

    const studentCtx = await browser.newContext();
    const consultantCtx = await browser.newContext();
    const adminCtx = await browser.newContext();

    const studentPage = await studentCtx.newPage();
    const consultantPage = await consultantCtx.newPage();
    const adminPage = await adminCtx.newPage();

    await loginInBrowser(studentPage, studentAEmail, studentPass);
    await loginInBrowser(consultantPage, consultant1Email, consultantPass);
    await loginInBrowser(adminPage, adminEmail, adminPass);

    // Consultant stays on /staff/dashboard initially; Student opens /student/chat
    await studentPage.goto(`${BASE_URL}/student/chat`, { waitUntil: 'networkidle' });
    await studentPage.waitForSelector('text=Live', { timeout: 10000 });
    assert(await studentPage.locator('.chat-doc-reminder').isVisible(),
      'Student chat displays Document Vault upload guidance instead of chat file upload');

    // Verify localStorage has no auth/CSRF tokens
    const localStorageKeys = await studentPage.evaluate(() => Object.keys(window.localStorage));
    const hasAuthLeak = localStorageKeys.some((k) => /token|auth|session|csrf|password/i.test(k));
    assert(!hasAuthLeak, `No auth/session/CSRF keys stored in localStorage (${JSON.stringify(localStorageKeys)})`);

    // Consultant is connected via WebSocket on /staff/dashboard -> Student should see Consultant Online!
    await studentPage.waitForSelector('.chat-thread-title-row >> text=Online', { timeout: 10000 });
    assert(true, 'Student sees assigned consultant Online status in real time');

    // Student sends a real-time message
    const msg1Text = `Hello Advisor! Checking my Edinburgh MSc application (${ts}).`;
    await studentPage.fill('textarea[aria-label="Chat message input"]', msg1Text);
    await studentPage.click('button.chat-send-btn');

    await studentPage.waitForSelector(`text=${msg1Text}`, { timeout: 10000 });
    assert(true, 'Student message rendered in Student chat thread');

    // Consultant on /staff/dashboard receives live unread badge + toast WITHOUT page reload
    await consultantPage.waitForSelector('.nav-unread-badge', { timeout: 10000 });
    const navBadgeText = await consultantPage.locator('.nav-unread-badge').first().textContent();
    assert(navBadgeText && navBadgeText.trim() === '1',
      `Consultant navbar unread badge updated in real time to 1 (got ${navBadgeText})`);
    assert(await consultantPage.locator('.chat-toast').isVisible(),
      'Consultant receives in-app notification toast for incoming message');

    // Consultant opens Live Chat via toast/link
    await consultantPage.click('.chat-toast-action');
    await consultantPage.waitForURL('**/staff/chat**', { timeout: 10000 });
    await consultantPage.waitForSelector(`text=${msg1Text}`, { timeout: 10000 });
    assert(true, 'Consultant receives persisted/real-time Student message on /staff/chat');

    // Unread badge should clear after opening & marking read
    await consultantPage.waitForFunction(() => !document.querySelector('.nav-unread-badge'), { timeout: 10000 });
    assert(true, 'Consultant unread badge cleared after opening conversation');

    // Student should see "Seen" on their message
    await studentPage.waitForSelector('.chat-msg-state:has-text("Seen")', { timeout: 10000 });
    assert(true, 'Student receives real-time read receipt ("Seen")');

    // Consultant replies in real time
    const msg2Text = `Hi! Your Edinburgh dossier looks great — please upload IELTS in Document Vault (${ts}).`;
    await consultantPage.fill('textarea[aria-label="Chat message input"]', msg2Text);
    await consultantPage.click('button.chat-send-btn');

    await studentPage.waitForSelector(`text=${msg2Text}`, { timeout: 10000 });
    assert(true, 'Student receives Consultant reply in real time without page refresh');

    // Refresh Student browser -> messages persist in chronological order
    await studentPage.reload({ waitUntil: 'networkidle' });
    await studentPage.waitForSelector(`text=${msg1Text}`, { timeout: 10000 });
    await studentPage.waitForSelector(`text=${msg2Text}`, { timeout: 10000 });
    const orderedCheck = await studentPage.evaluate(
      ([t1, t2]) => {
        const bodies = Array.from(document.querySelectorAll('.chat-msg-body')).map((el) => el.textContent);
        const i1 = bodies.indexOf(t1);
        const i2 = bodies.indexOf(t2);
        return i1 !== -1 && i2 !== -1 && i1 < i2;
      },
      [msg1Text, msg2Text]
    );
    assert(orderedCheck, 'Messages persist in chronological order across browser refresh');

    // Admin views Oversight mode
    await adminPage.goto(`${BASE_URL}/staff/chat?conversationId=${convId}`, { waitUntil: 'networkidle' });
    await adminPage.waitForSelector(`text=${msg1Text}`, { timeout: 10000 });
    await adminPage.waitForSelector(`text=${msg2Text}`, { timeout: 10000 });
    const adminComposerCount = await adminPage.locator('textarea[aria-label="Chat message input"]').count();
    assert(adminComposerCount === 0 && await adminPage.locator('.chat-readonly-bar').isVisible(),
      'Admin views conversation in read-only oversight mode with no message composer');

    // Consultant closes browser context -> Student sees Offline status update
    await consultantCtx.close();
    await studentPage.waitForSelector('.chat-thread-title-row >> text=Offline', { timeout: 10000 });
    assert(true, 'Student sees consultant status transition to Offline upon disconnect');

    await studentCtx.close();
    await adminCtx.close();
    await browser.close();
    browser = null;

    // -------------------------------------------------------------------------
    // 5. Container Restart Persistence & Existing M1-M5 Regression Check
    // -------------------------------------------------------------------------
    console.log('\n--- 5. Backend Container Restart Persistence & M1-M5 Checks ---');
    execSync('docker compose restart backend', { stdio: 'inherit' });

    // Wait for backend health through Nginx
    let healthy = false;
    for (let i = 0; i < 30; i++) {
      try {
        const h = await fetch(`${BASE_URL}/api/v1/health/database`);
        if (h.ok) {
          const hj = await h.json();
          if (hj.status === 'UP' && hj.schemaVersion === 'V005') {
            healthy = true;
            break;
          }
        }
      } catch {
        // Retry
      }
      await new Promise((r) => setTimeout(r, 1500));
    }
    assert(healthy, 'Backend healthy after container restart with schemaVersion V005');

    // Re-login as Student A after Tomcat restart and verify persisted messages in MySQL
    const studentAAfterRestart = await apiSession(studentAEmail, studentPass);
    const persistedAfterRestart = await studentAAfterRestart.req(`/api/v1/chat/conversations/${convId}/messages`);
    const persistedBodies = (persistedAfterRestart.json?.data?.messages || []).map((m) => m.body);
    assert(
      persistedBodies.includes(msg1Text) && persistedBodies.includes(msg2Text),
      'Chat messages persist in MySQL across backend container restart'
    );

    // M1-M5 sanity endpoints
    const m1Api = await fetch(`${BASE_URL}/api/v1/health`);
    const m4StudentDash = await studentAAfterRestart.req('/api/v1/student/dashboard');
    const m5StudentFees = await studentAAfterRestart.req('/api/v1/student/payments/fees');
    const m4ConsultantDash = await (await apiSession(consultant1Email, consultantPass)).req('/api/v1/consultant/dashboard');
    const m4AdminDash = await (await apiSession(adminEmail, adminPass)).req('/api/v1/admin/dashboard');

    assert(m1Api.status === 200, 'M1 health endpoint still returns 200');
    assert(m4StudentDash.status === 200, 'M4 student dashboard still returns 200');
    assert(m5StudentFees.status === 200, 'M5 student payment fees endpoint still returns 200');
    assert(m4ConsultantDash.status === 200, 'M4 consultant dashboard still returns 200');
    assert(m4AdminDash.status === 200, 'M4 admin dashboard still returns 200');
  } finally {
    if (browser) {
      await browser.close();
    }
  }

  console.log('\n=====================================================');
  console.log(`  Milestone 6 Test Summary: ${passed} passed, ${failed} failed`);
  console.log('=====================================================');
  if (failed > 0) {
    process.exit(1);
  }
}

runTests().catch((err) => {
  console.error('Fatal test failure:', err);
  process.exit(1);
});
