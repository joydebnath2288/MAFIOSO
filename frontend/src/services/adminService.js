import { requestJson } from './apiClient';

function buildQueryString({ search = '', status = 'ALL', page = 1, pageSize = 10 }) {
  const params = new URLSearchParams();
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  if (status && status !== 'ALL') {
    params.set('status', status);
  }
  params.set('page', String(page));
  params.set('pageSize', String(pageSize));
  return params.toString();
}

export function fetchAdminStudents(query = {}) {
  const qs = buildQueryString(query);
  return requestJson(`/api/v1/admin/students?${qs}`, { method: 'GET' });
}

export function fetchAdminStudentDetail(studentId) {
  return requestJson(`/api/v1/admin/students/${studentId}`, { method: 'GET' });
}

export function updateAdminStudentStatus(studentId, status) {
  return requestJson(`/api/v1/admin/students/${studentId}/status`, {
    method: 'PUT',
    body: { status },
  });
}

export function fetchAdminConsultants(query = {}) {
  const qs = buildQueryString(query);
  return requestJson(`/api/v1/admin/consultants?${qs}`, { method: 'GET' });
}

export function fetchAdminConsultantDetail(consultantId) {
  return requestJson(`/api/v1/admin/consultants/${consultantId}`, { method: 'GET' });
}

export function createAdminConsultant(payload) {
  return requestJson('/api/v1/admin/consultants', {
    method: 'POST',
    body: {
      fullName: payload.fullName,
      email: payload.email,
      phoneNumber: payload.phoneNumber || null,
      password: payload.password,
      confirmPassword: payload.confirmPassword,
    },
  });
}

export function updateAdminConsultantStatus(consultantId, status) {
  return requestJson(`/api/v1/admin/consultants/${consultantId}/status`, {
    method: 'PUT',
    body: { status },
  });
}

export function fetchAdminApplications({
  search = '',
  status = 'ALL',
  degreeLevel = 'ALL',
  consultantId = '',
  unassignedOnly = false,
  page = 1,
  pageSize = 10,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  if (status && status !== 'ALL') {
    params.set('status', status);
  }
  if (degreeLevel && degreeLevel !== 'ALL') {
    params.set('degreeLevel', degreeLevel);
  }
  if (consultantId) {
    params.set('consultantId', String(consultantId));
  }
  if (unassignedOnly) {
    params.set('unassignedOnly', 'true');
  }
  params.set('page', String(page));
  params.set('pageSize', String(pageSize));
  return requestJson(`/api/v1/admin/applications?${params.toString()}`, { method: 'GET' });
}

export function fetchAdminApplicationDetail(applicationId) {
  return requestJson(`/api/v1/admin/applications/${applicationId}`, { method: 'GET' });
}

export function updateAdminApplicationStatus(applicationId, { status, note = '' }) {
  return requestJson(`/api/v1/admin/applications/${applicationId}/status`, {
    method: 'PUT',
    body: { status, note: note || null },
  });
}

export function assignAdminConsultant(applicationId, { consultantId, note = '' }) {
  return requestJson(`/api/v1/admin/applications/${applicationId}/assign-consultant`, {
    method: 'POST',
    body: { consultantId: Number(consultantId), note: note || null },
  });
}

export function removeAdminConsultantAssignment(applicationId, note = '') {
  const params = new URLSearchParams();
  if (note && note.trim()) {
    params.set('note', note.trim());
  }
  const qs = params.toString();
  return requestJson(
    `/api/v1/admin/applications/${applicationId}/assign-consultant${qs ? `?${qs}` : ''}`,
    { method: 'DELETE' }
  );
}

export function reviewAdminDocument(documentId, { reviewStatus, reviewNote = '' }) {
  return requestJson(`/api/v1/admin/documents/${documentId}/review`, {
    method: 'PUT',
    body: { reviewStatus, reviewNote: reviewNote || null },
  });
}

export function fetchAdminUniversities({ search = '', city = '', status = 'ALL', page = 1, size = 12 } = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (city && city.trim()) params.set('city', city.trim());
  if (status && status !== 'ALL') params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/universities?${params.toString()}`, { method: 'GET' });
}

export function createAdminUniversity(payload) {
  return requestJson('/api/v1/admin/universities', { method: 'POST', body: payload });
}

export function updateAdminUniversity(id, payload) {
  return requestJson(`/api/v1/admin/universities/${id}`, { method: 'PUT', body: payload });
}

export function deleteAdminUniversity(id) {
  return requestJson(`/api/v1/admin/universities/${id}`, { method: 'DELETE' });
}

export function fetchAdminCourses({
  search = '',
  universityId = '',
  degreeLevel = 'ALL',
  status = 'ALL',
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (universityId) params.set('universityId', String(universityId));
  if (degreeLevel && degreeLevel !== 'ALL') params.set('degreeLevel', degreeLevel);
  if (status && status !== 'ALL') params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/courses?${params.toString()}`, { method: 'GET' });
}

export function createAdminCourse(payload) {
  return requestJson('/api/v1/admin/courses', { method: 'POST', body: payload });
}

export function updateAdminCourse(id, payload) {
  return requestJson(`/api/v1/admin/courses/${id}`, { method: 'PUT', body: payload });
}

export function deleteAdminCourse(id) {
  return requestJson(`/api/v1/admin/courses/${id}`, { method: 'DELETE' });
}

export function fetchAdminScholarships({
  search = '',
  universityId = '',
  degreeLevel = 'ALL',
  status = 'ALL',
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (universityId) params.set('universityId', String(universityId));
  if (degreeLevel && degreeLevel !== 'ALL') params.set('degreeLevel', degreeLevel);
  if (status && status !== 'ALL') params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/scholarships?${params.toString()}`, { method: 'GET' });
}

export function createAdminScholarship(payload) {
  return requestJson('/api/v1/admin/scholarships', { method: 'POST', body: payload });
}

export function updateAdminScholarship(id, payload) {
  return requestJson(`/api/v1/admin/scholarships/${id}`, { method: 'PUT', body: payload });
}

export function deleteAdminScholarship(id) {
  return requestJson(`/api/v1/admin/scholarships/${id}`, { method: 'DELETE' });
}

export function fetchAdminVisaTemplates({ search = '', status = 'ALL', page = 1, size = 20 } = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (status && status !== 'ALL') params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/visa-checklist-templates?${params.toString()}`, { method: 'GET' });
}

export function createAdminVisaTemplate(payload) {
  return requestJson('/api/v1/admin/visa-checklist-templates', { method: 'POST', body: payload });
}

export function updateAdminVisaTemplate(id, payload) {
  return requestJson(`/api/v1/admin/visa-checklist-templates/${id}`, { method: 'PUT', body: payload });
}

export function deleteAdminVisaTemplate(id) {
  return requestJson(`/api/v1/admin/visa-checklist-templates/${id}`, { method: 'DELETE' });
}

export function fetchAdminVisaChecklist(applicationId) {
  return requestJson(`/api/v1/admin/applications/${applicationId}/visa-checklist`, { method: 'GET' });
}

export function updateAdminVisaChecklistItem(applicationId, itemId, { status, consultantNotes = '' }) {
  return requestJson(`/api/v1/admin/applications/${applicationId}/visa-checklist/${itemId}`, {
    method: 'PUT',
    body: {
      status,
      consultantNotes: consultantNotes || null,
    },
  });
}

export function fetchAdminAccommodationGuides({
  search = '',
  city = '',
  type = 'ALL',
  status = 'ALL',
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (city && city.trim()) params.set('city', city.trim());
  if (type && type !== 'ALL') params.set('type', type);
  if (status && status !== 'ALL') params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/accommodation-guides?${params.toString()}`, { method: 'GET' });
}

export function createAdminAccommodationGuide(payload) {
  return requestJson('/api/v1/admin/accommodation-guides', { method: 'POST', body: payload });
}

export function updateAdminAccommodationGuide(id, payload) {
  return requestJson(`/api/v1/admin/accommodation-guides/${id}`, { method: 'PUT', body: payload });
}

export function deleteAdminAccommodationGuide(id) {
  return requestJson(`/api/v1/admin/accommodation-guides/${id}`, { method: 'DELETE' });
}

export function fetchAdminConsultations({
  search = '',
  status = 'ALL',
  mode = 'ALL',
  consultantId = '',
  unassignedOnly = false,
  dateFrom = '',
  dateTo = '',
  page = 1,
  size = 10,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (status && status !== 'ALL') params.set('status', status);
  if (mode && mode !== 'ALL') params.set('mode', mode);
  if (consultantId) params.set('consultantId', String(consultantId));
  if (unassignedOnly) params.set('unassignedOnly', 'true');
  if (dateFrom) params.set('dateFrom', dateFrom);
  if (dateTo) params.set('dateTo', dateTo);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/admin/consultations?${params.toString()}`, { method: 'GET' });
}

export function updateAdminConsultation(consultationId, payload) {
  return requestJson(`/api/v1/admin/consultations/${consultationId}`, {
    method: 'PUT',
    body: payload,
  });
}
