import http from 'node:http';
import pkg from '../e2e/node_modules/playwright/index.js';
const { chromium } = pkg;

const BASE_URL = process.env.MAFIOSO_TEST_BASE_URL || 'http://localhost';
const MOCK_PORT = Number(process.env.SSLCOMMERZ_MOCK_PORT || 18999);

function createSslCommerzMockServer() {
  const txBehaviors = new Map();
  let failNextSession = false;

  const server = http.createServer(async (req, res) => {
    const reqUrl = new URL(req.url, `http://127.0.0.1:${MOCK_PORT}`);

    if (req.method === 'POST' && reqUrl.pathname === '/gwprocess/v4/api.php') {
      const chunks = [];
      for await (const chunk of req) chunks.push(chunk);
      const bodyStr = Buffer.concat(chunks).toString('utf8');
      const params = new URLSearchParams(bodyStr);
      const tranId = params.get('tran_id');
      const amount = params.get('total_amount');
      const currency = params.get('currency');

      if (failNextSession) {
        failNextSession = false;
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({
          status: 'FAILED',
          failedreason: 'Simulated SSLCOMMERZ session failure',
        }));
        return;
      }

      if (!txBehaviors.has(tranId)) {
        txBehaviors.set(tranId, {
          status: 'VALID',
          tran_id: tranId,
          val_id: `VAL-${tranId}`,
          amount,
          currency,
          currency_type: currency,
          bank_tran_id: `BANK-${tranId}`,
          card_type: 'BKASH-BKash',
          card_brand: 'MOBILEBANKING',
          card_issuer: 'bKash',
        });
      }

      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        status: 'SUCCESS',
        sessionkey: `SESS-${tranId}`,
        GatewayPageURL: `http://127.0.0.1:${MOCK_PORT}/checkout/${encodeURIComponent(tranId)}`,
      }));
      return;
    }

    if (req.method === 'GET' && (
      reqUrl.pathname === '/validator/api/validationserverAPI.php'
      || reqUrl.pathname === '/validator/api/merchantTransIDvalidationAPI.php'
    )) {
      const valId = reqUrl.searchParams.get('val_id');
      const tranIdParam = reqUrl.searchParams.get('tran_id');
      let matched = null;
      if (tranIdParam && txBehaviors.has(tranIdParam)) {
        matched = txBehaviors.get(tranIdParam);
      } else if (valId) {
        for (const item of txBehaviors.values()) {
          if (item.val_id === valId) {
            matched = item;
            break;
          }
        }
      }

      if (!matched) {
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({
          status: 'INVALID_TRANSACTION',
          error: 'Transaction not found in sandbox simulator',
        }));
        return;
      }

      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        ...matched,
        store_amount: matched.amount ? (Number(matched.amount) * 0.975).toFixed(2) : null,
        tran_date: '2026-11-29 13:20:00',
      }));
      return;
    }

    res.writeHead(404, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ error: 'Not found' }));
  });

  return {
    server,
    setBehavior(tranId, behavior) {
      const existing = txBehaviors.get(tranId) || {};
      txBehaviors.set(tranId, { ...existing, ...behavior });
    },
    setFailNextSession(flag) {
      failNextSession = flag;
    },
    start() {
      return new Promise((resolve) => server.listen(MOCK_PORT, '0.0.0.0', resolve));
    },
    stop() {
      return new Promise((resolve) => server.close(resolve));
    },
  };
}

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
        if (val) cookieJar.set(name, val);
        else cookieJar.delete(name);
      }
    }
  }

  function cookieHeader() {
    return Array.from(cookieJar.entries()).map(([k, v]) => `${k}=${v}`).join('; ');
  }

  let csrfToken = null;

  async function req(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = { ...(options.headers || {}) };
    const cookie = cookieHeader();
    if (cookie) headers['Cookie'] = cookie;
    if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method) && csrfToken) {
      headers['X-CSRF-Token'] = csrfToken;
    }
    let body = options.body;
    if (body && typeof body === 'object' && !(body instanceof FormData) && !(body instanceof URLSearchParams)) {
      headers['Content-Type'] = 'application/json';
      body = JSON.stringify(body);
    }
    const resp = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body,
      redirect: options.redirect || 'follow',
    });
    updateCookies(resp.headers);
    const ct = resp.headers.get('content-type') || '';
    const json = ct.includes('application/json') ? await resp.json() : null;
    const text = !json ? await resp.text() : null;
    if (json && json.data && json.data.csrfToken) {
      csrfToken = json.data.csrfToken;
    }
    return { status: resp.status, ok: resp.ok, headers: resp.headers, json, text, resp };
  }

  const csrfRes = await req('/api/v1/auth/csrf');
  if (!csrfRes.ok) throw new Error(`Failed CSRF: ${csrfRes.status}`);
  const loginRes = await req('/api/v1/auth/login', {
    method: 'POST',
    body: { email, password },
  });
  if (!loginRes.ok) throw new Error(`Failed login for ${email}: ${loginRes.status}`);
  return { req, user: loginRes.json.data.user };
}

async function registerStudentViaApi(fullName, email, password) {
  const jar = new Map();
  const csrfResp = await fetch(`${BASE_URL}/api/v1/auth/csrf`);
  for (const sc of csrfResp.headers.getSetCookie()) {
    const [k, v] = sc.split(';')[0].split('=');
    jar.set(k.trim(), v.trim());
  }
  const csrf = (await csrfResp.json()).data.csrfToken;
  const regResp = await fetch(`${BASE_URL}/api/v1/auth/register`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Cookie: Array.from(jar.entries()).map(([k, v]) => `${k}=${v}`).join('; '),
      'X-CSRF-Token': csrf,
    },
    body: JSON.stringify({
      fullName,
      email,
      password,
      confirmPassword: password,
      phoneNumber: '+8801711334455',
    }),
  });
  if (!regResp.ok) throw new Error(`Student register failed: ${regResp.status}`);
  return (await regResp.json()).data.user;
}

async function postGatewayForm(path, fields) {
  const params = new URLSearchParams();
  for (const [k, v] of Object.entries(fields)) {
    if (v !== undefined && v !== null) params.set(k, String(v));
  }
  const resp = await fetch(`${BASE_URL}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: params.toString(),
    redirect: 'manual',
  });
  const ct = resp.headers.get('content-type') || '';
  const json = ct.includes('application/json') ? await resp.json() : null;
  return {
    status: resp.status,
    location: resp.headers.get('location'),
    json,
  };
}

async function runTests() {
  console.log('===========================================================');
  console.log('  MAFIOSO Milestone 5 SSLCOMMERZ Payment Integration Suite');
  console.log('===========================================================\n');

  const mock = createSslCommerzMockServer();
  await mock.start();
  console.log(`SSLCOMMERZ Sandbox Simulator listening on port ${MOCK_PORT}`);

  let passed = 0;
  let failed = 0;
  function assert(cond, msg) {
    if (cond) {
      console.log(`[PASS] ${msg}`);
      passed++;
    } else {
      console.error(`[FAIL] ${msg}`);
      failed++;
    }
  }

  const ts = Date.now();
  const studentAEmail = `m5.studentA.${ts}@example.com`;
  const studentBEmail = `m5.studentB.${ts}@example.com`;
  const consultantEmail = `m5.consultant.${ts}@example.com`;
  const studentPass = 'StudentPass#2026';
  const adminEmail = 'admin@gmail.com';
  const adminPass = 'Admin123#';

  try {
    await registerStudentViaApi(`M5 Student A ${ts}`, studentAEmail, studentPass);
    await registerStudentViaApi(`M5 Student B ${ts}`, studentBEmail, studentPass);

    const admin = await apiSession(adminEmail, adminPass);
    const consultantCreate = await admin.req('/api/v1/admin/consultants', {
      method: 'POST',
      body: {
        fullName: `M5 Consultant ${ts}`,
        email: consultantEmail,
        phoneNumber: '+447700900333',
        password: studentPass,
        confirmPassword: studentPass,
      },
    });
    assert(consultantCreate.status === 201, 'Admin created consultant account');
    const consultantId = consultantCreate.json.data.id;

    const studentA = await apiSession(studentAEmail, studentPass);
    const studentB = await apiSession(studentBEmail, studentPass);
    const consultant = await apiSession(consultantEmail, studentPass);

    // Create applications
    const appARes = await studentA.req('/api/v1/student/applications', {
      method: 'POST',
      body: {
        degreeLevel: 'MSc',
        preferredSubject: 'Data Science',
        intendedIntake: 'September 2026',
        preferredUniversity: 'Imperial College London',
      },
    });
    assert(appARes.status === 201, `Student A created MSc application (${appARes.json?.data?.referenceNumber})`);
    const appAId = appARes.json.data.id;

    const appBRes = await studentB.req('/api/v1/student/applications', {
      method: 'POST',
      body: {
        degreeLevel: 'BSc',
        preferredSubject: 'Economics',
        intendedIntake: 'January 2027',
        preferredUniversity: 'University of Warwick',
      },
    });
    assert(appBRes.status === 201, `Student B created BSc application (${appBRes.json?.data?.referenceNumber})`);
    const appBId = appBRes.json.data.id;

    // Assign consultant to appA only
    const assignRes = await admin.req(`/api/v1/admin/applications/${appAId}/assign-consultant`, {
      method: 'POST',
      body: { consultantId, note: 'M5 test assignment' },
    });
    assert(assignRes.status === 200, 'Admin assigned consultant to Student A application');

    // Scenario 1: Successful sandbox payment + Order Validation + Receipt
    console.log('\n--- Scenario 1: Successful Sandbox Payment & Receipt ---');
    const feesRes = await studentA.req(`/api/v1/student/payments/fees?applicationId=${appAId}`);
    assert(feesRes.status === 200 && feesRes.json.data.items.length === 3, 'Server returned 3 applicable consultancy fees');

    const init1 = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'CONSULTANCY_FEE', amount: 1.00, studentId: 999999 },
    });
    assert(init1.status === 201 && Number(init1.json.data.payment.amount) === 20000,
      'Initiated MSc CONSULTANCY_FEE with server-authoritative amount 20000 BDT (client tamper ignored)');
    const pay1 = init1.json.data.payment;

    // Scenario 10: Receipt access before verification must fail
    const receiptBeforeVerify = await studentA.req(`/api/v1/student/payments/${pay1.id}/receipt`);
    assert(receiptBeforeVerify.status === 400, 'Scenario 10: Receipt denied before payment verification (400)');

    // Scenario 11: Repeated payment initiation while PENDING must fail (409)
    const dupInitPending = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'CONSULTANCY_FEE' },
    });
    assert(dupInitPending.status === 409, 'Scenario 11: Duplicate initiation blocked while PENDING (409)');

    const cbSuccess = await postGatewayForm('/api/v1/payments/sslcommerz/success', {
      tran_id: pay1.transactionId,
      val_id: `VAL-${pay1.transactionId}`,
      status: 'VALID',
    });
    assert(cbSuccess.status === 302 && cbSuccess.location?.includes('outcome=success'),
      `Success callback verified via Order Validation API and redirected (${cbSuccess.location})`);

    const afterSuccess = await studentA.req(`/api/v1/student/payments/${pay1.id}`);
    assert(afterSuccess.status === 200 && afterSuccess.json.data.payment.paymentStatus === 'SUCCESS'
      && afterSuccess.json.data.payment.receiptAvailable === true,
      `Payment marked SUCCESS with receipt ${afterSuccess.json?.data?.payment?.receiptNumber}`);

    const receiptJson = await studentA.req(`/api/v1/student/payments/${pay1.id}/receipt`);
    assert(receiptJson.status === 200 && receiptJson.json.data.brandName === 'MAFIOSO'
      && receiptJson.json.data.transactionId === pay1.transactionId,
      'Verified student receipt JSON returned with MAFIOSO branding');

    const receiptHtml = await studentA.req(`/api/v1/student/payments/${pay1.id}/receipt/download`);
    assert(receiptHtml.status === 200 && receiptHtml.text.includes(receiptJson.json.data.receiptNumber),
      'Verified HTML receipt downloadable');

    // Repeated initiation after SUCCESS must also fail (409)
    const dupInitPaid = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'CONSULTANCY_FEE' },
    });
    assert(dupInitPaid.status === 409, 'Scenario 11b: Duplicate initiation blocked after SUCCESS (409)');

    // Scenario 7: Duplicate IPN notification
    console.log('\n--- Scenario 7: Duplicate IPN & Replay Protection ---');
    const dupIpn = await postGatewayForm('/api/v1/payments/sslcommerz/ipn', {
      tran_id: pay1.transactionId,
      val_id: `VAL-${pay1.transactionId}`,
      status: 'VALID',
    });
    assert(dupIpn.status === 200 && dupIpn.json?.data?.duplicate === true && dupIpn.json?.data?.status === 'SUCCESS',
      'Scenario 7: Duplicate IPN handled idempotently without corrupting state');

    const replayFail = await postGatewayForm('/api/v1/payments/sslcommerz/fail', {
      tran_id: pay1.transactionId,
      error: 'Replay attack attempt',
    });
    assert(replayFail.status === 302 && replayFail.location?.includes('outcome=already_success'),
      'Replay fail callback cannot downgrade verified SUCCESS payment');

    // Scenario 2 & 3: Failed & Cancelled payments
    console.log('\n--- Scenarios 2 & 3: Failed & Cancelled Payments ---');
    const initFail = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'APPLICATION_PROCESSING' },
    });
    const payFail = initFail.json.data.payment;
    const cbFail = await postGatewayForm('/api/v1/payments/sslcommerz/fail', {
      tran_id: payFail.transactionId,
      error: 'Card declined',
    });
    assert(cbFail.status === 302 && cbFail.location?.includes('outcome=failed'), 'Scenario 2: Fail callback redirected with outcome=failed');
    const failCheck = await studentA.req(`/api/v1/student/payments/${payFail.id}`);
    assert(failCheck.json.data.payment.paymentStatus === 'FAILED', 'Scenario 2: Payment persisted as FAILED');

    const initCancel = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'APPLICATION_PROCESSING' },
    });
    const payCancel = initCancel.json.data.payment;
    const cbCancel = await postGatewayForm('/api/v1/payments/sslcommerz/cancel', {
      tran_id: payCancel.transactionId,
    });
    assert(cbCancel.status === 302 && cbCancel.location?.includes('outcome=cancelled'), 'Scenario 3: Cancel callback redirected with outcome=cancelled');
    const cancelCheck = await studentA.req(`/api/v1/student/payments/${payCancel.id}`);
    assert(cancelCheck.json.data.payment.paymentStatus === 'CANCELLED', 'Scenario 3: Payment persisted as CANCELLED');

    // Scenario 4: Pending payment
    console.log('\n--- Scenario 4: Pending Payment ---');
    const initPending = await studentA.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'VISA_GUIDANCE' },
    });
    const payPending = initPending.json.data.payment;
    mock.setBehavior(payPending.transactionId, { status: 'PENDING' });
    const verifyPending = await studentA.req(`/api/v1/student/payments/${payPending.id}/verify`, { method: 'POST' });
    assert(verifyPending.status === 200 && verifyPending.json.data.payment.paymentStatus === 'PENDING',
      'Scenario 4: Pending payment remains PENDING when gateway reports PENDING');

    // Scenario 5, 6, 12: Invalid transaction ID, Incorrect amount, Invalid gateway response
    console.log('\n--- Scenarios 5, 6 & 12: Invalid TX, Amount Mismatch & Invalid Gateway Response ---');
    const unknownIpn = await postGatewayForm('/api/v1/payments/sslcommerz/ipn', {
      tran_id: 'MAF-DOES-NOT-EXIST',
      val_id: 'VAL-NONE',
      status: 'VALID',
    });
    assert(unknownIpn.status === 404, 'Scenario 5: Unknown transaction ID rejected on IPN (404)');

    const initMismatch = await studentB.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appBId, feeType: 'CONSULTANCY_FEE' },
    });
    const payMismatch = initMismatch.json.data.payment;
    mock.setBehavior(payMismatch.transactionId, {
      status: 'VALID',
      amount: '10.00',
    });
    const cbMismatch = await postGatewayForm('/api/v1/payments/sslcommerz/success', {
      tran_id: payMismatch.transactionId,
      val_id: `VAL-${payMismatch.transactionId}`,
      status: 'VALID',
    });
    assert(cbMismatch.status === 302 && cbMismatch.location?.includes('outcome=invalid'),
      'Scenario 6: Amount mismatch rejected by Order Validation check');
    const mismatchDetail = await studentB.req(`/api/v1/student/payments/${payMismatch.id}`);
    assert(mismatchDetail.json.data.payment.paymentStatus === 'INVALID'
      && mismatchDetail.json.data.payment.validationStatus === 'AMOUNT_MISMATCH',
      'Scenario 6: Payment marked INVALID with AMOUNT_MISMATCH');

    const initInvalidGw = await studentB.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appBId, feeType: 'APPLICATION_PROCESSING' },
    });
    const payInvalidGw = initInvalidGw.json.data.payment;
    mock.setBehavior(payInvalidGw.transactionId, { status: 'INVALID_TRANSACTION' });
    const cbInvalidGw = await postGatewayForm('/api/v1/payments/sslcommerz/success', {
      tran_id: payInvalidGw.transactionId,
      val_id: `VAL-${payInvalidGw.transactionId}`,
    });
    assert(cbInvalidGw.status === 302 && cbInvalidGw.location?.includes('outcome=invalid'),
      'Scenario 12: Invalid gateway response rejected cleanly');
    const invalidGwDetail = await studentB.req(`/api/v1/student/payments/${payInvalidGw.id}`);
    assert(invalidGwDetail.json.data.payment.paymentStatus === 'INVALID',
      'Scenario 12: Payment marked INVALID (never SUCCESS)');

    // Scenario 8 & 9: Unauthorized & Cross-Student Access Controls
    console.log('\n--- Scenarios 8 & 9: Authorization & Cross-Student Isolation ---');
    const unauthResp = await fetch(`${BASE_URL}/api/v1/student/payments`);
    assert(unauthResp.status === 401, 'Scenario 8: Unauthenticated access to /api/v1/student/payments returns 401');

    const studentAdminAccess = await studentA.req('/api/v1/admin/payments');
    assert(studentAdminAccess.status === 403, 'Scenario 8: Student accessing /api/v1/admin/payments returns 403');

    const crossStudentPay = await studentB.req(`/api/v1/student/payments/${pay1.id}`);
    assert(crossStudentPay.status === 403, 'Scenario 9: Student B accessing Student A payment returns 403');

    const crossStudentReceipt = await studentB.req(`/api/v1/student/payments/${pay1.id}/receipt`);
    assert(crossStudentReceipt.status === 403, 'Scenario 9: Student B accessing Student A receipt returns 403');

    const crossStudentInit = await studentB.req('/api/v1/student/payments/initiate', {
      method: 'POST',
      body: { applicationId: appAId, feeType: 'APPLICATION_PROCESSING' },
    });
    assert(crossStudentInit.status === 403, 'Scenario 9: Student B initiating payment on Student A application returns 403');

    const consultantAssigned = await consultant.req(`/api/v1/consultant/payments/${pay1.id}`);
    assert(consultantAssigned.status === 200, 'Assigned consultant can view assigned student payment');

    const consultantUnassigned = await consultant.req(`/api/v1/consultant/payments/${payMismatch.id}`);
    assert(consultantUnassigned.status === 403, 'Unassigned consultant blocked from unassigned student payment (403)');

    // Admin filter & search check
    const adminSearch = await admin.req(`/api/v1/admin/payments?search=${encodeURIComponent(pay1.transactionId)}&status=SUCCESS`);
    assert(adminSearch.status === 200 && adminSearch.json.data.items.length === 1,
      'Admin search and status filter locate verified transaction');

    // Browser UI Verification (Student & Admin Payment Pages)
    console.log('\n--- Browser UI Verification (Playwright) ---');
    const browser = await chromium.launch({ channel: 'chrome', headless: true });
    const pageErrors = [];
    try {
      // Student UI
      const stuContext = await browser.newContext();
      const stuPage = await stuContext.newPage();
      stuPage.on('pageerror', (err) => pageErrors.push(err.message));
      await stuPage.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
      await stuPage.fill('#login-email', studentAEmail);
      await stuPage.fill('#login-password', studentPass);
      await stuPage.click('button[type="submit"]');
      await stuPage.waitForURL('**/student/dashboard', { timeout: 10000 });

      await stuPage.goto(`${BASE_URL}/student/payments?outcome=success&tx=${encodeURIComponent(pay1.transactionId)}`, {
        waitUntil: 'networkidle',
      });
      await stuPage.waitForSelector('text=Consultancy Payments & Receipts');
      await stuPage.waitForSelector(`text=${pay1.transactionId}`);
      const stuText = await stuPage.textContent('main');
      assert(stuText.includes(pay1.transactionId) && stuText.includes(receiptJson.json.data.receiptNumber),
        'Student UI displays verified transaction ID and receipt number');

      // Open Receipt Modal
      await stuPage.locator('button:has-text("Receipt")').first().click();
      await stuPage.waitForSelector('#payment-receipt-title');
      const receiptModalText = await stuPage.textContent('.modal-card');
      assert(receiptModalText.includes('MAFIOSO') && receiptModalText.includes(pay1.transactionId),
        'Student Receipt Modal renders MAFIOSO branding and transaction details');
      await stuContext.close();

      // Admin UI
      const admContext = await browser.newContext();
      const admPage = await admContext.newPage();
      admPage.on('pageerror', (err) => pageErrors.push(err.message));
      await admPage.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
      await admPage.fill('#login-email', adminEmail);
      await admPage.fill('#login-password', adminPass);
      await admPage.click('button[type="submit"]');
      await admPage.waitForURL('**/staff/dashboard', { timeout: 10000 });

      await admPage.goto(`${BASE_URL}/staff/payments`, { waitUntil: 'networkidle' });
      await admPage.waitForSelector('text=Student Payments & Verification');
      await admPage.waitForSelector(`text=${pay1.transactionId}`);
      const admText = await admPage.textContent('main');
      assert(admText.includes(pay1.transactionId) && !admText.includes('Mark as Success'),
        'Admin Payments UI renders transactions and exposes no manual Mark Success control');
      assert(pageErrors.length === 0, `Zero uncaught frontend JS errors (${pageErrors.length})`);
      await admContext.close();
    } finally {
      await browser.close();
    }

    console.log('\n===========================================================');
    console.log(`  Milestone 5 Results: ${passed} passed, ${failed} failed`);
    console.log('===========================================================');
    if (failed > 0) process.exitCode = 1;
  } finally {
    await mock.stop();
  }
}

runTests().catch((err) => {
  console.error('Fatal test error:', err);
  process.exit(1);
});
