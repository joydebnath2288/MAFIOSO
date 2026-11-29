import { env } from '../config/env';
import { requestJson } from './apiClient';

export function fetchChatConversations({ search = '' } = {}) {
  const params = new URLSearchParams();
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  const qs = params.toString();
  return requestJson(`/api/v1/chat/conversations${qs ? `?${qs}` : ''}`, {
    method: 'GET',
  });
}

export function openChatConversation({ studentId = null, consultantId = null } = {}) {
  const body = {};
  if (studentId != null) {
    body.studentId = Number(studentId);
  }
  if (consultantId != null) {
    body.consultantId = Number(consultantId);
  }
  return requestJson('/api/v1/chat/conversations', {
    method: 'POST',
    body,
  });
}

export function fetchChatMessages(conversationId, { beforeId = null, afterId = null, limit = 50 } = {}) {
  const params = new URLSearchParams();
  params.set('limit', String(limit));
  if (beforeId != null) {
    params.set('beforeId', String(beforeId));
  }
  if (afterId != null) {
    params.set('afterId', String(afterId));
  }
  return requestJson(`/api/v1/chat/conversations/${conversationId}/messages?${params.toString()}`, {
    method: 'GET',
  });
}

export function sendChatMessageRest(conversationId, { body, clientMessageUid = null }) {
  return requestJson(`/api/v1/chat/conversations/${conversationId}/messages`, {
    method: 'POST',
    body: {
      body,
      clientMessageUid,
    },
  });
}

export function markChatConversationRead(conversationId, lastReadMessageId = null) {
  return requestJson(`/api/v1/chat/conversations/${conversationId}/read`, {
    method: 'POST',
    body: lastReadMessageId != null ? { lastReadMessageId: Number(lastReadMessageId) } : {},
  });
}

export function fetchChatUnreadCount() {
  return requestJson('/api/v1/chat/unread-count', {
    method: 'GET',
  });
}

export function buildChatWebSocketUrl() {
  if (env.apiBaseUrl && /^https?:\/\//i.test(env.apiBaseUrl)) {
    const wsBase = env.apiBaseUrl.replace(/^http:/i, 'ws:').replace(/^https:/i, 'wss:');
    return `${wsBase}/ws/chat`;
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${protocol}//${window.location.host}/ws/chat`;
}
