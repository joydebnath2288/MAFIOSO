import { env } from '../config/env';
import { requestJson } from './apiClient';

export function fetchStudentFeeSchedule(applicationId = null) {
  const params = new URLSearchParams();
  if (applicationId) {
    params.set('applicationId', String(applicationId));
  }
  const qs = params.toString();
  return requestJson(`/api/v1/student/payments/fees${qs ? `?${qs}` : ''}`, { method: 'GET' });
}

export function initiateStudentPayment({ applicationId, feeType }) {
  return requestJson('/api/v1/student/payments/initiate', {
    method: 'POST',
    timeoutMs: 20000,
    body: {
      applicationId: Number(applicationId),
      feeType,
    },
  });
}

export function fetchStudentPayments({ applicationId = '', status = 'ALL', page = 1, pageSize = 10 } = {}) {
  const params = new URLSearchParams();
  if (applicationId) {
    params.set('applicationId', String(applicationId));
  }
  if (status && status !== 'ALL') {
    params.set('status', status);
  }
  params.set('page', String(page));
  params.set('pageSize', String(pageSize));
  return requestJson(`/api/v1/student/payments?${params.toString()}`, { method: 'GET' });
}

export function fetchStudentPaymentDetail(paymentId) {
  return requestJson(`/api/v1/student/payments/${paymentId}`, { method: 'GET' });
}

export function fetchStudentPaymentByTx(transactionId) {
  return requestJson(`/api/v1/student/payments/by-tx/${encodeURIComponent(transactionId)}`, {
    method: 'GET',
  });
}

export function verifyStudentPayment(paymentId) {
  return requestJson(`/api/v1/student/payments/${paymentId}/verify`, {
    method: 'POST',
    timeoutMs: 20000,
  });
}

export function fetchStudentPaymentReceipt(paymentId) {
  return requestJson(`/api/v1/student/payments/${paymentId}/receipt`, { method: 'GET' });
}

export function getStudentReceiptDownloadUrl(paymentId) {
  return `${env.apiBaseUrl}/api/v1/student/payments/${paymentId}/receipt/download`;
}

export function fetchStaffPayments({
  isAdmin = false,
  search = '',
  status = 'ALL',
  dateFrom = '',
  dateTo = '',
  studentId = '',
  applicationId = '',
  page = 1,
  pageSize = 10,
} = {}) {
  const prefix = isAdmin ? '/api/v1/admin' : '/api/v1/consultant';
  const params = new URLSearchParams();
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  if (status && status !== 'ALL') {
    params.set('status', status);
  }
  if (dateFrom) {
    params.set('dateFrom', dateFrom);
  }
  if (dateTo) {
    params.set('dateTo', dateTo);
  }
  if (studentId) {
    params.set('studentId', String(studentId));
  }
  if (applicationId) {
    params.set('applicationId', String(applicationId));
  }
  params.set('page', String(page));
  params.set('pageSize', String(pageSize));
  return requestJson(`${prefix}/payments?${params.toString()}`, { method: 'GET' });
}

export function fetchStaffPaymentDetail(isAdmin, paymentId) {
  const prefix = isAdmin ? '/api/v1/admin' : '/api/v1/consultant';
  return requestJson(`${prefix}/payments/${paymentId}`, { method: 'GET' });
}

export function verifyAdminPayment(paymentId) {
  return requestJson(`/api/v1/admin/payments/${paymentId}/verify`, {
    method: 'POST',
    timeoutMs: 20000,
  });
}

export function fetchStaffPaymentReceipt(isAdmin, paymentId) {
  const prefix = isAdmin ? '/api/v1/admin' : '/api/v1/consultant';
  return requestJson(`${prefix}/payments/${paymentId}/receipt`, { method: 'GET' });
}

export function getStaffReceiptDownloadUrl(isAdmin, paymentId) {
  const prefix = isAdmin ? '/api/v1/admin' : '/api/v1/consultant';
  return `${env.apiBaseUrl}${prefix}/payments/${paymentId}/receipt/download`;
}
