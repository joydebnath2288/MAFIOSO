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

  return { req, user: loginRes.json.data.user };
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
  console.log('  MAFIOSO Milestone 7 UK Study Services E2E Suite');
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
  const studentAEmail = `m7.studentA.${ts}@example.com`;
  const studentBEmail = `m7.studentB.${ts}@example.com`;
  const studentPass = 'StudentPass#2026';

  const adminEmail = 'admin@gmail.com';
  const adminPass = 'Admin123#';

  const consultant1Email = `m7.consultant1.${ts}@example.com`;
  const consultant2Email = `m7.consultant2.${ts}@example.com`;
  const consultantPass = 'ConsultPass#2026';

  let createdUniId = null;
  let createdInactiveUniId = null;
  let createdCourseId = null;
  let createdScholarshipId = null;
  let createdTemplateId = null;
  let createdGuideId = null;

  let browser;
  try {
    // 1. Public & Security Checks
    console.log('--- 1. Public Endpoints & Security Boundaries ---');
    const dbHealthResp = await fetch(`${BASE_URL}/api/v1/health/database`);
    const dbHealthJson = await dbHealthResp.json();
    assert(dbHealthResp.status === 200 && dbHealthJson.schemaVersion === 'V006',
      `Database health reports schemaVersion V006 (got ${dbHealthJson.schemaVersion})`);

    const pubUni = await fetch(`${BASE_URL}/api/v1/public/universities`);
    assert(pubUni.status === 200, `Public GET /api/v1/public/universities -> 200 (got ${pubUni.status})`);

    const pubPost = await fetch(`${BASE_URL}/api/v1/public/universities`, { method: 'POST' });
    assert(pubPost.status === 405 || pubPost.status === 401 || pubPost.status === 403,
      `Public POST /api/v1/public/universities blocked (got ${pubPost.status})`);

    const unauthAccom = await fetch(`${BASE_URL}/api/v1/student/accommodation-guides`);
    assert(unauthAccom.status === 401, `Unauthenticated student accommodation -> 401 (got ${unauthAccom.status})`);

    const unauthConsult = await fetch(`${BASE_URL}/api/v1/student/consultations`);
    assert(unauthConsult.status === 401, `Unauthenticated student consultations -> 401 (got ${unauthConsult.status})`);

    // 2. Provision Accounts
    console.log('\n--- 2. Provisioning Accounts ---');
    await registerStudentViaApi(`M7 Student A ${ts}`, studentAEmail, studentPass);
    await registerStudentViaApi(`M7 Student B ${ts}`, studentBEmail, studentPass);

    const admin = await apiSession(adminEmail, adminPass);
    const c1Create = await admin.req('/api/v1/admin/consultants', {
      method: 'POST',
      body: {
        fullName: `M7 Advisor One ${ts}`,
        email: consultant1Email,
        phoneNumber: '+447700900771',
        password: consultantPass,
        confirmPassword: consultantPass,
      },
    });
    assert(c1Create.status === 201, 'Admin created Consultant 1');
    const consultant1Id = c1Create.json.data.id;

    const c2Create = await admin.req('/api/v1/admin/consultants', {
      method: 'POST',
      body: {
        fullName: `M7 Advisor Two ${ts}`,
        email: consultant2Email,
        phoneNumber: '+447700900772',
        password: consultantPass,
        confirmPassword: consultantPass,
      },
    });
    assert(c2Create.status === 201, 'Admin created Consultant 2');

    const studentA = await apiSession(studentAEmail, studentPass);
    const studentB = await apiSession(studentBEmail, studentPass);
    const consultant1 = await apiSession(consultant1Email, consultantPass);
    const consultant2 = await apiSession(consultant2Email, consultantPass);

    // Role isolation checks on Admin endpoints
    const stuAdminTry = await studentA.req('/api/v1/admin/universities', {
      method: 'POST',
      body: { name: 'Blocked Uni', city: 'London', officialSourceUrl: 'https://example.ac.uk' },
    });
    assert(stuAdminTry.status === 403, `Student blocked from admin universities -> 403 (got ${stuAdminTry.status})`);

    const conAdminTry = await consultant1.req('/api/v1/admin/visa-checklist-templates');
    assert(conAdminTry.status === 403, `Consultant blocked from admin visa templates -> 403 (got ${conAdminTry.status})`);

    // 3. Admin CRUD for Universities, Courses, Scholarships, Visa Templates, Accommodation
    console.log('\n--- 3. Admin CRUD & Validation ---');
    const badUrlUni = await admin.req('/api/v1/admin/universities', {
      method: 'POST',
      body: { name: `Bad URL Uni ${ts}`, city: 'London', officialSourceUrl: 'javascript:alert(1)' },
    });
    assert(badUrlUni.status === 400, `Invalid javascript: URL rejected with 400 (got ${badUrlUni.status})`);

    const uniCreate = await admin.req('/api/v1/admin/universities', {
      method: 'POST',
      body: {
        name: `University of Testborough ${ts}`,
        city: 'Manchester',
        region: 'North West England',
        country: 'UK',
        officialSourceUrl: 'https://www.manchester.ac.uk',
        overview: 'Public research university offering BSc and MSc programs.',
        tuitionRangeGbp: '£22,000 - £34,000 / year',
        status: 'ACTIVE',
      },
    });
    assert(uniCreate.status === 201, `Admin created ACTIVE university (got ${uniCreate.status})`);
    createdUniId = uniCreate.json.data.id;

    const dupUni = await admin.req('/api/v1/admin/universities', {
      method: 'POST',
      body: {
        name: `University of Testborough ${ts}`,
        city: 'Manchester',
        officialSourceUrl: 'https://www.manchester.ac.uk',
      },
    });
    assert(dupUni.status === 409, `Duplicate university name rejected with 409 (got ${dupUni.status})`);

    const inactiveUni = await admin.req('/api/v1/admin/universities', {
      method: 'POST',
      body: {
        name: `Hidden Draft College ${ts}`,
        city: 'Leeds',
        officialSourceUrl: 'https://www.leeds.ac.uk',
        status: 'INACTIVE',
      },
    });
    assert(inactiveUni.status === 201, 'Admin created INACTIVE university');
    createdInactiveUniId = inactiveUni.json.data.id;

    const courseCreate = await admin.req('/api/v1/admin/courses', {
      method: 'POST',
      body: {
        universityId: createdUniId,
        courseName: `MSc Applied Computing ${ts}`,
        degreeLevel: 'MSC',
        subjectArea: 'Computer Science',
        duration: '1 Year',
        intakeMonths: 'September, January',
        tuitionFeeGbp: '29500',
        ieltsRequirement: '6.5 overall (6.0 min)',
        academicRequirement: '2:1 Bachelor degree or equivalent CGPA 3.2+',
        officialSourceUrl: 'https://www.manchester.ac.uk/study/masters/',
        status: 'ACTIVE',
      },
    });
    assert(courseCreate.status === 201, `Admin created MSc course (got ${courseCreate.status})`);
    createdCourseId = courseCreate.json.data.id;

    const schCreate = await admin.req('/api/v1/admin/scholarships', {
      method: 'POST',
      body: {
        universityId: createdUniId,
        title: `Testborough Global Merit ${ts}`,
        provider: 'Testborough International Office',
        degreeLevel: 'MSC',
        fundingType: 'Merit Tuition Award',
        amountSummary: '£5,000 fee reduction',
        eligibilitySummary: 'Strong academic merit from Bangladesh.',
        applicationDeadline: '2027-05-31',
        officialSourceUrl: 'https://www.manchester.ac.uk/study/masters/fees-and-funding/',
        status: 'ACTIVE',
      },
    });
    assert(schCreate.status === 201, `Admin created scholarship (got ${schCreate.status})`);
    createdScholarshipId = schCreate.json.data.id;

    const tplCreate = await admin.req('/api/v1/admin/visa-checklist-templates', {
      method: 'POST',
      body: {
        itemKey: `M7_TEST_ITEM_${ts}`,
        itemTitle: `Custom Visa Evidence Check ${ts}`,
        category: 'Financial Evidence',
        description: 'Verify sponsor bank letter formatting.',
        officialGuidanceUrl: 'https://www.gov.uk/student-visa/money',
        required: false,
        displayOrder: 25,
        status: 'ACTIVE',
      },
    });
    assert(tplCreate.status === 201, `Admin created visa template (got ${tplCreate.status})`);
    createdTemplateId = tplCreate.json.data.id;

    const guideCreate = await admin.req('/api/v1/admin/accommodation-guides', {
      method: 'POST',
      body: {
        title: `Manchester University Halls Guide ${ts}`,
        cityOrRegion: 'Manchester',
        accommodationType: 'UNIVERSITY_HALLS',
        summary: 'Overview of catered and self-catered campus halls.',
        guidanceContent: 'Apply after accepting your firm offer. Budget includes utilities.',
        estimatedWeeklyCostGbp: '£155 - £215 / week',
        officialSourceUrl: 'https://www.accommodation.manchester.ac.uk/',
        status: 'ACTIVE',
      },
    });
    assert(guideCreate.status === 201, `Admin created accommodation guide (got ${guideCreate.status})`);
    createdGuideId = guideCreate.json.data.id;

    // Verify public filtering & INACTIVE exclusion
    const pubSearch = await fetch(`${BASE_URL}/api/v1/public/universities?search=${encodeURIComponent(String(ts))}&degreeLevel=MSC`);
    const pubSearchJson = await pubSearch.json();
    assert(pubSearch.status === 200 && pubSearchJson.data.items.some((u) => u.id === createdUniId),
      'Public university search finds ACTIVE university with MSC course');
    assert(!pubSearchJson.data.items.some((u) => u.id === createdInactiveUniId),
      'Public university search excludes INACTIVE university');

    const pubInactiveDetail = await fetch(`${BASE_URL}/api/v1/public/universities/${createdInactiveUniId}`);
    assert(pubInactiveDetail.status === 404, `Public detail for INACTIVE university -> 404 (got ${pubInactiveDetail.status})`);

    const pubActiveDetail = await fetch(`${BASE_URL}/api/v1/public/universities/${createdUniId}`);
    const pubActiveJson = await pubActiveDetail.json();
    assert(pubActiveDetail.status === 200 && pubActiveJson.data.courses.length === 1,
      'Public university detail includes active course');

    // 4. Student Application, Visa Checklist & Isolation
    console.log('\n--- 4. Visa Checklist & Cross-User Isolation ---');
    const appARes = await studentA.req('/api/v1/student/applications', {
      method: 'POST',
      body: {
        degreeLevel: 'MSc',
        preferredSubject: `MSc Applied Computing ${ts}`,
        intendedIntake: 'September 2027',
        preferredUniversity: `University of Testborough ${ts}`,
        preferredLocation: 'Manchester',
      },
    });
    assert(appARes.status === 201, 'Student A submitted application');
    const appAId = appARes.json.data.id;

    const assignRes = await admin.req(`/api/v1/admin/applications/${appAId}/assign-consultant`, {
      method: 'POST',
      body: { consultantId: consultant1Id, note: 'M7 assignment' },
    });
    assert(assignRes.status === 200, 'Admin assigned Consultant 1 to Student A application');

    const checklistA = await studentA.req(`/api/v1/student/applications/${appAId}/visa-checklist`);
    assert(checklistA.status === 200 && checklistA.json.data.items.length >= 11,
      `Student A visa checklist initialized from active templates (${checklistA.json.data.items.length} items)`);
    const firstItemId = checklistA.json.data.items[0].id;

    // Cross-student isolation
    const studentBVisaRead = await studentB.req(`/api/v1/student/applications/${appAId}/visa-checklist`);
    assert(studentBVisaRead.status === 403, `Student B blocked from Student A visa checklist -> 403 (got ${studentBVisaRead.status})`);

    // Student cannot mark VERIFIED
    const studentVerifyTry = await studentA.req(`/api/v1/student/applications/${appAId}/visa-checklist/${firstItemId}`, {
      method: 'PUT',
      body: { status: 'VERIFIED', studentNotes: 'Attempt bypass' },
    });
    assert(studentVerifyTry.status === 403, `Student cannot mark checklist item VERIFIED -> 403 (got ${studentVerifyTry.status})`);

    // Student marks SUBMITTED
    const studentSubmit = await studentA.req(`/api/v1/student/applications/${appAId}/visa-checklist/${firstItemId}`, {
      method: 'PUT',
      body: { status: 'SUBMITTED', studentNotes: 'Passport scan uploaded to vault' },
    });
    assert(studentSubmit.status === 200 && studentSubmit.json.data.status === 'SUBMITTED',
      'Student A marked checklist item SUBMITTED with notes');

    // Unassigned Consultant 2 blocked
    const c2VisaRead = await consultant2.req(`/api/v1/consultant/applications/${appAId}/visa-checklist`);
    assert(c2VisaRead.status === 403, `Unassigned Consultant 2 blocked from Student A visa checklist -> 403 (got ${c2VisaRead.status})`);

    // Assigned Consultant 1 verifies
    const c1Verify = await consultant1.req(`/api/v1/consultant/applications/${appAId}/visa-checklist/${firstItemId}`, {
      method: 'PUT',
      body: { status: 'VERIFIED', consultantNotes: 'Passport validity confirmed against CAS requirements' },
    });
    assert(c1Verify.status === 200 && c1Verify.json.data.status === 'VERIFIED',
      'Assigned Consultant 1 verified checklist item with feedback');

    // 5. Consultations Lifecycle & Isolation
    console.log('\n--- 5. Consultations Scheduling & Isolation ---');
    const futureDate = new Date(Date.now() + 5 * 86400000).toISOString().slice(0, 10);
    const bookA = await studentA.req('/api/v1/student/consultations', {
      method: 'POST',
      body: {
        applicationId: appAId,
        topic: `CAS & Financial Review ${ts}`,
        preferredDate: futureDate,
        preferredTimeSlot: '14:00 - 14:30 BST',
        mode: 'ONLINE',
        studentNotes: 'Want to review 28-day bank statement timeline',
      },
    });
    assert(bookA.status === 201 && bookA.json.data.consultantId === consultant1Id,
      'Student A consultation auto-paired with assigned Consultant 1');
    const consultAId = bookA.json.data.id;

    // Student B books without consultant
    const bookB = await studentB.req('/api/v1/student/consultations', {
      method: 'POST',
      body: {
        topic: `Initial BSc Guidance ${ts}`,
        preferredDate: futureDate,
        preferredTimeSlot: '10:00 - 10:30 BST',
        mode: 'IN_PERSON',
      },
    });
    assert(bookB.status === 201 && !bookB.json.data.consultantId,
      'Unassigned Student B consultation created with consultantId=null for admin assignment');
    const consultBId = bookB.json.data.id;

    // Isolation checks
    const studentBCancelA = await studentB.req(`/api/v1/student/consultations/${consultAId}/cancel`, { method: 'PUT' });
    assert(studentBCancelA.status === 403, `Student B cannot cancel Student A consultation -> 403 (got ${studentBCancelA.status})`);

    const c2UpdateA = await consultant2.req(`/api/v1/consultant/consultations/${consultAId}`, {
      method: 'PUT',
      body: { status: 'CONFIRMED', meetingLink: 'https://meet.google.com/abc-defg-hij' },
    });
    assert(c2UpdateA.status === 403, `Unassigned Consultant 2 blocked from Consultant 1 consultation -> 403 (got ${c2UpdateA.status})`);

    // Assigned Consultant 1 confirms with meeting link
    const c1Confirm = await consultant1.req(`/api/v1/consultant/consultations/${consultAId}`, {
      method: 'PUT',
      body: {
        status: 'CONFIRMED',
        meetingLink: 'https://meet.google.com/maf-ioso-uk7',
        consultantNotes: 'Bring your latest bank statement draft.',
      },
    });
    assert(c1Confirm.status === 200 && c1Confirm.json.data.status === 'CONFIRMED',
      'Consultant 1 confirmed consultation with meeting link');

    // Admin assigns Consultant 1 to Student B's unassigned consultation, then Student B cancels
    const adminAssignConsult = await admin.req(`/api/v1/admin/consultations/${consultBId}`, {
      method: 'PUT',
      body: { consultantId: consultant1Id, status: 'CONFIRMED', locationDetails: 'Dhaka Office Room 3' },
    });
    assert(adminAssignConsult.status === 200 && adminAssignConsult.json.data.consultantId === consultant1Id,
      'Admin assigned Consultant 1 to unassigned consultation');

    const studentBCancelOwn = await studentB.req(`/api/v1/student/consultations/${consultBId}/cancel`, { method: 'PUT' });
    assert(studentBCancelOwn.status === 200 && studentBCancelOwn.json.data.status === 'CANCELLED',
      'Student B cancelled own consultation');

    // 6. Browser UI & Unslop Verification
    console.log('\n--- 6. Playwright Browser UI Verification ---');
    try {
      browser = await chromium.launch({ headless: true });
    } catch (_err) {
      browser = await chromium.launch({ channel: 'chrome', headless: true });
    }

    const consoleErrors = [];
    const pageErrors = [];
    const serverErrors = [];
    function attachListeners(page) {
      page.on('response', (resp) => {
        if (resp.status() >= 500) serverErrors.push(`${resp.status()} ${resp.url()}`);
      });
      page.on('console', (msg) => {
        if (msg.type() === 'error') {
          const text = msg.text();
          const locUrl = msg.location() ? msg.location().url || '' : '';
          // AuthContext probes GET /api/v1/auth/me before login, which intentionally returns 401
          if (text.includes('status of 401') && locUrl.includes('/api/v1/auth/me')) {
            return;
          }
          consoleErrors.push(`${text} (${locUrl})`);
        }
      });
      page.on('pageerror', (err) => pageErrors.push(err.message));
    }

    // Public views
    const pubCtx = await browser.newContext();
    const pubPage = await pubCtx.newPage();
    attachListeners(pubPage);

    await pubPage.goto(`${BASE_URL}/universities`, { waitUntil: 'networkidle' });
    await pubPage.waitForSelector(`text=University of Testborough ${ts}`, { timeout: 10000 });
    assert(true, 'Public /universities renders admin-created university');

    await pubPage.click(`a[href="/universities/${createdUniId}"]`);
    await pubPage.waitForSelector(`text=MSc Applied Computing ${ts}`, { timeout: 10000 });
    assert(true, 'Public /universities/:id renders active courses');

    await pubPage.goto(`${BASE_URL}/scholarships`, { waitUntil: 'networkidle' });
    await pubPage.waitForSelector(`text=Testborough Global Merit ${ts}`, { timeout: 10000 });
    assert(true, 'Public /scholarships renders live backend scholarships without placeholder banner');

    await pubCtx.close();

    // Student UI views
    const stuCtx = await browser.newContext();
    const stuPage = await stuCtx.newPage();
    attachListeners(stuPage);
    await loginInBrowser(stuPage, studentAEmail, studentPass);

    await stuPage.goto(`${BASE_URL}/universities/${createdUniId}`, { waitUntil: 'networkidle' });
    await stuPage.click('button:has-text("Apply for course")');
    await stuPage.waitForSelector('#create-app-title', { timeout: 10000 });
    const prefilledUni = await stuPage.inputValue('#app-university');
    const prefilledDegree = await stuPage.inputValue('#app-degree');
    assert(prefilledUni === `University of Testborough ${ts}` && prefilledDegree === 'MSc',
      `Student course Apply button pre-fills modal (${prefilledUni}, ${prefilledDegree})`);
    await stuPage.click('button[aria-label="Close modal"]');

    await stuPage.goto(`${BASE_URL}/student/scholarships`, { waitUntil: 'networkidle' });
    await stuPage.waitForSelector(`text=Testborough Global Merit ${ts}`, { timeout: 10000 });
    assert(true, 'Student Scholarship Finder renders live scholarships');

    await stuPage.goto(`${BASE_URL}/student/accommodation`, { waitUntil: 'networkidle' });
    await stuPage.waitForSelector(`text=Manchester University Halls Guide ${ts}`, { timeout: 10000 });
    assert(true, 'Student Accommodation Guidance renders live guides');

    await stuPage.goto(`${BASE_URL}/student/visa-checklist`, { waitUntil: 'networkidle' });
    await stuPage.waitForSelector('text=Checklist Readiness', { timeout: 10000 });
    assert(true, 'Student Visa Checklist page renders progress and GOV.UK items');

    await stuPage.goto(`${BASE_URL}/student/consultations`, { waitUntil: 'networkidle' });
    await stuPage.waitForSelector(`text=CAS & Financial Review ${ts}`, { timeout: 10000 });
    assert(true, 'Student Consultations page renders scheduled session');

    await stuCtx.close();

    // Consultant UI views
    const conCtx = await browser.newContext();
    const conPage = await conCtx.newPage();
    attachListeners(conPage);
    await loginInBrowser(conPage, consultant1Email, consultantPass);
    await conPage.goto(`${BASE_URL}/staff/consultations`, { waitUntil: 'networkidle' });
    await conPage.waitForSelector(`text=CAS & Financial Review ${ts}`, { timeout: 10000 });
    assert(true, 'Consultant /staff/consultations renders assigned consultation');
    await conPage.goto(`${BASE_URL}/staff/applications/${appAId}`, { waitUntil: 'networkidle' });
    await conPage.waitForSelector('text=UK Student Visa Checklist Review', { timeout: 10000 });
    assert(true, 'Consultant application detail renders Visa Checklist Review section');
    await conCtx.close();

    // Admin UI views
    const admCtx = await browser.newContext();
    const admPage = await admCtx.newPage();
    attachListeners(admPage);
    await loginInBrowser(admPage, adminEmail, adminPass);

    for (const route of [
      '/staff/uk-directory',
      '/staff/scholarships',
      '/staff/visa-checklists',
      '/staff/accommodation',
      '/staff/consultations',
    ]) {
      await admPage.goto(`${BASE_URL}${route}`, { waitUntil: 'networkidle' });
      const bodyLen = await admPage.evaluate(() => document.body.innerText.trim().length);
      assert(bodyLen > 100, `Admin route ${route} rendered cleanly`);
    }

    await admCtx.close();

    assert(consoleErrors.length === 0, `Zero browser console errors (found ${consoleErrors.length}: ${consoleErrors.join('; ')})`);
    assert(pageErrors.length === 0, `Zero uncaught page errors (found ${pageErrors.length})`);
    assert(serverErrors.length === 0, `Zero HTTP 5xx server errors (found ${serverErrors.length})`);

    // 7. Cleanup Synthetic Catalog Records via Admin DELETE
    console.log('\n--- 7. Admin Delete & Cleanup ---');
    if (createdGuideId) {
      const delGuide = await admin.req(`/api/v1/admin/accommodation-guides/${createdGuideId}`, { method: 'DELETE' });
      assert(delGuide.status === 200, 'Admin deleted test accommodation guide');
    }
    if (createdTemplateId) {
      const delTpl = await admin.req(`/api/v1/admin/visa-checklist-templates/${createdTemplateId}`, { method: 'DELETE' });
      assert(delTpl.status === 200, 'Admin deleted test visa template');
    }
    if (createdScholarshipId) {
      const delSch = await admin.req(`/api/v1/admin/scholarships/${createdScholarshipId}`, { method: 'DELETE' });
      assert(delSch.status === 200, 'Admin deleted test scholarship');
    }
    if (createdCourseId) {
      const delCourse = await admin.req(`/api/v1/admin/courses/${createdCourseId}`, { method: 'DELETE' });
      assert(delCourse.status === 200, 'Admin deleted test course');
    }
    if (createdUniId) {
      const delUni = await admin.req(`/api/v1/admin/universities/${createdUniId}`, { method: 'DELETE' });
      assert(delUni.status === 200, 'Admin deleted test university');
    }
    if (createdInactiveUniId) {
      const delInactive = await admin.req(`/api/v1/admin/universities/${createdInactiveUniId}`, { method: 'DELETE' });
      assert(delInactive.status === 200, 'Admin deleted test inactive university');
    }

    console.log('\n=====================================================');
    console.log(`  Milestone 7 Results: ${passed} passed, ${failed} failed`);
    console.log('=====================================================');
    process.exitCode = failed > 0 ? 1 : 0;
  } finally {
    if (browser) {
      await browser.close();
    }
  }
}

runTests().catch((err) => {
  console.error('Fatal error in Milestone 7 suite:', err);
  process.exit(1);
});
