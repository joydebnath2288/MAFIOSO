import { requestJson } from './apiClient';

export function fetchPublicDirectoryFilters() {
  return requestJson('/api/v1/public/universities/filters', { method: 'GET' });
}

export function fetchPublicUniversities({
  search = '',
  city = 'ALL',
  degreeLevel = 'ALL',
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (city && city !== 'ALL') params.set('city', city);
  if (degreeLevel && degreeLevel !== 'ALL') params.set('degreeLevel', degreeLevel);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/public/universities?${params.toString()}`, { method: 'GET' });
}

export function fetchPublicUniversityDetail(universityId) {
  return requestJson(`/api/v1/public/universities/${universityId}`, { method: 'GET' });
}

export function fetchPublicCourses({
  search = '',
  universityId = '',
  degreeLevel = 'ALL',
  subject = 'ALL',
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (universityId) params.set('universityId', String(universityId));
  if (degreeLevel && degreeLevel !== 'ALL') params.set('degreeLevel', degreeLevel);
  if (subject && subject !== 'ALL') params.set('subject', subject);
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/public/courses?${params.toString()}`, { method: 'GET' });
}

export function fetchPublicScholarships({
  search = '',
  universityId = '',
  degreeLevel = 'ALL',
  upcomingOnly = false,
  page = 1,
  size = 12,
} = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) params.set('search', search.trim());
  if (universityId) params.set('universityId', String(universityId));
  if (degreeLevel && degreeLevel !== 'ALL') params.set('degreeLevel', degreeLevel);
  if (upcomingOnly) params.set('upcomingOnly', 'true');
  params.set('page', String(page));
  params.set('size', String(size));
  return requestJson(`/api/v1/public/scholarships?${params.toString()}`, { method: 'GET' });
}
