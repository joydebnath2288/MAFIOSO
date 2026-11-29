import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState } from '../components/EmptyState';
import {
  ArrowLeftIcon,
  FileTextIcon,
  MessageSquareIcon,
  RefreshIcon,
  SearchIcon,
  SendIcon,
  ShieldIcon,
  UsersIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../hooks/useAuth';
import { useChat } from '../hooks/useChat';
import {
  fetchChatConversations,
  fetchChatMessages,
  markChatConversationRead,
  openChatConversation,
  sendChatMessageRest,
} from '../services/chatService';
import { formatDateTime } from '../utils/validation';

const MAX_MESSAGE_CHARS = 2000;

function formatShortTime(isoValue) {
  if (!isoValue) return '';
  const date = new Date(isoValue);
  if (Number.isNaN(date.getTime())) return '';
  const now = new Date();
  const sameDay =
    date.getFullYear() === now.getFullYear() &&
    date.getMonth() === now.getMonth() &&
    date.getDate() === now.getDate();
  if (sameDay) {
    return date.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
  }
  return date.toLocaleString(undefined, {
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

function generateClientUid() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  return `msg-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

function getWsBadge(wsStatus) {
  switch (wsStatus) {
    case 'connected':
      return { className: 'status-pill status-pill-up', dot: 'status-dot-up', label: 'Live' };
    case 'connecting':
    case 'reconnecting':
      return {
        className: 'status-pill status-pill-pending',
        dot: 'status-dot-pending',
        label: wsStatus === 'reconnecting' ? 'Reconnecting' : 'Connecting',
      };
    case 'error':
      return { className: 'status-pill status-pill-down', dot: 'status-dot-down', label: 'Error' };
    default:
      return { className: 'status-pill status-pill-pending', dot: 'status-dot-pending', label: 'Offline' };
  }
}

export function ChatWorkspacePage() {
  const { user } = useAuth();
  const {
    wsStatus,
    wsError,
    onlineUsers,
    typingByConversation,
    setActiveConversationId,
    applyUnreadSummary,
    subscribeChatEvents,
    sendWsPayload,
    reconnectNow,
  } = useChat();
  const [searchParams, setSearchParams] = useSearchParams();

  const isAdmin = user && user.role === 'ADMIN';
  const isStudent = user && user.role === 'STUDENT';
  const dashboardPath = isStudent ? '/student/dashboard' : '/staff/dashboard';

  const [conversations, setConversations] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [searchInput, setSearchInput] = useState('');
  const [loadingConversations, setLoadingConversations] = useState(true);

  const [messages, setMessages] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [loadingMessages, setLoadingMessages] = useState(false);
  const [loadingOlder, setLoadingOlder] = useState(false);

  const [draft, setDraft] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [threadError, setThreadError] = useState('');

  const messagesEndRef = useRef(null);
  const messageListRef = useRef(null);
  const shouldScrollToBottomRef = useRef(true);
  const typingSentRef = useRef(false);
  const typingTimeoutRef = useRef(null);
  const selectedIdRef = useRef(selectedId);
  selectedIdRef.current = selectedId;

  const isUserOnline = useCallback(
    (userId, fallbackOnline = false) => {
      if (userId == null) return false;
      const key = Number(userId);
      if (Object.prototype.hasOwnProperty.call(onlineUsers, key)) {
        return Boolean(onlineUsers[key]);
      }
      return Boolean(fallbackOnline);
    },
    [onlineUsers]
  );

  const loadConversations = useCallback(
    async ({ preferredId = null, search = '' } = {}) => {
      setLoadingConversations(true);
      setError('');
      const res = await fetchChatConversations({ search });
      if (res.ok && res.data && res.data.success && res.data.data) {
        const list = res.data.data.conversations || [];
        setConversations(list);

        const unreadMap = {};
        list.forEach((c) => {
          unreadMap[c.id] = c.unreadCount || 0;
        });
        applyUnreadSummary(res.data.data.totalUnreadCount || 0, unreadMap);

        setSelectedId((prev) => {
          const targetId = preferredId != null ? Number(preferredId) : prev;
          if (targetId && list.some((c) => c.id === targetId)) {
            return targetId;
          }
          return list.length > 0 ? list[0].id : null;
        });
      } else {
        setError(res.error || 'Unable to load conversations.');
      }
      setLoadingConversations(false);
    },
    [applyUnreadSummary]
  );

  // Initial load + handle ?studentId= / ?consultantId= / ?conversationId= deep links
  useEffect(() => {
    document.title = isAdmin ? 'Chat Oversight — MAFIOSO' : 'Live Chat — MAFIOSO';
    let active = true;

    async function init() {
      const targetConvId = searchParams.get('conversationId');
      const targetConsultantId = searchParams.get('consultantId');
      const targetStudentId = searchParams.get('studentId');

      let openedId = targetConvId ? Number(targetConvId) : null;

      if (!openedId && isStudent && targetConsultantId) {
        const openRes = await openChatConversation({ consultantId: Number(targetConsultantId) });
        if (active && openRes.ok && openRes.data && openRes.data.success && openRes.data.data) {
          openedId = openRes.data.data.id;
        } else if (active && !openRes.ok) {
          setError(openRes.error || 'Unable to open chat with selected consultant.');
        }
      } else if (!openedId && user && user.role === 'CONSULTANT' && targetStudentId) {
        const openRes = await openChatConversation({ studentId: Number(targetStudentId) });
        if (active && openRes.ok && openRes.data && openRes.data.success && openRes.data.data) {
          openedId = openRes.data.data.id;
        } else if (active && !openRes.ok) {
          setError(openRes.error || 'Unable to open chat with selected student.');
        }
      }

      if (!active) return;
      await loadConversations({ preferredId: openedId });
    }

    init();
    return () => {
      active = false;
    };
  }, [isAdmin, isStudent, user, loadConversations, searchParams]);

  const markReadForConversation = useCallback(
    async (convId, lastMsgId) => {
      if (!convId || isAdmin || !lastMsgId) return;
      const sentViaWs = sendWsPayload({
        type: 'mark_read',
        conversationId: Number(convId),
        lastReadMessageId: Number(lastMsgId),
      });
      if (!sentViaWs) {
        const res = await markChatConversationRead(convId, lastMsgId);
        if (res.ok && res.data && res.data.success && res.data.data) {
          setConversations((prev) =>
            prev.map((c) => (c.id === convId ? { ...c, unreadCount: 0 } : c))
          );
          applyUnreadSummary(res.data.data.totalUnreadCount || 0, {
            [convId]: 0,
          });
        }
      }
    },
    [isAdmin, sendWsPayload, applyUnreadSummary]
  );

  // Load messages when selected conversation changes
  useEffect(() => {
    setActiveConversationId(selectedId);
    if (!selectedId) {
      setMessages([]);
      setHasMore(false);
      return () => setActiveConversationId(null);
    }

    let active = true;
    async function loadMessages() {
      setLoadingMessages(true);
      setThreadError('');
      shouldScrollToBottomRef.current = true;
      const res = await fetchChatMessages(selectedId, { limit: 50 });
      if (!active) return;
      if (res.ok && res.data && res.data.success && res.data.data) {
        const loaded = res.data.data.messages || [];
        setMessages(loaded);
        setHasMore(Boolean(res.data.data.hasMore));
        const convMeta = res.data.data.conversation;
        if (convMeta) {
          setConversations((prev) =>
            prev.map((c) => (c.id === convMeta.id ? { ...c, ...convMeta } : c))
          );
        }
        if (loaded.length > 0 && !isAdmin) {
          const lastMsg = loaded[loaded.length - 1];
          markReadForConversation(selectedId, lastMsg.id);
        }
      } else {
        setThreadError(res.error || 'Unable to load conversation messages.');
        setMessages([]);
      }
      setLoadingMessages(false);
    }

    loadMessages();

    return () => {
      active = false;
      setActiveConversationId(null);
    };
  }, [selectedId, isAdmin, setActiveConversationId, markReadForConversation]);

  // Auto-scroll on new messages
  useEffect(() => {
    if (shouldScrollToBottomRef.current && messagesEndRef.current) {
      messagesEndRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages]);

  // Subscribe to live WebSocket events
  useEffect(() => {
    const unsubscribe = subscribeChatEvents((event) => {
      if (!event || !event.type) return;

      if (event.type === 'chat:connected') {
        // Reload active conversation messages on reconnect so nothing was missed while offline
        const currentSelected = selectedIdRef.current;
        if (currentSelected) {
          fetchChatMessages(currentSelected, { limit: 50 }).then((res) => {
            if (res.ok && res.data && res.data.success && res.data.data) {
              shouldScrollToBottomRef.current = true;
              setMessages(res.data.data.messages || []);
              setHasMore(Boolean(res.data.data.hasMore));
            }
          });
        }
        return;
      }

      if (event.type === 'chat:message' && event.message) {
        const incoming = event.message;
        const convId = Number(event.conversationId);
        const isCurrent = selectedIdRef.current === convId;
        const fromOther = user && Number(incoming.senderId) !== Number(user.id);

        setConversations((prev) => {
          const exists = prev.some((c) => c.id === convId);
          if (!exists) {
            loadConversations({ preferredId: selectedIdRef.current, search: searchInput });
            return prev;
          }
          const updated = prev.map((c) => {
            if (c.id !== convId) return c;
            const nextUnread =
              isCurrent || !fromOther || isAdmin ? 0 : Number(c.unreadCount || 0) + 1;
            return {
              ...c,
              lastMessageId: incoming.id,
              lastMessagePreview:
                incoming.body && incoming.body.length > 180
                  ? `${incoming.body.slice(0, 177)}...`
                  : incoming.body,
              lastMessageAt: incoming.createdAt,
              lastMessageSenderId: incoming.senderId,
              unreadCount: nextUnread,
            };
          });
          updated.sort((a, b) => {
            const ta = new Date(a.lastMessageAt || a.updatedAt || 0).getTime();
            const tb = new Date(b.lastMessageAt || b.updatedAt || 0).getTime();
            return tb - ta;
          });
          return updated;
        });

        if (isCurrent) {
          shouldScrollToBottomRef.current = true;
          setMessages((prev) => {
            if (prev.some((m) => m.id === incoming.id)) {
              return prev;
            }
            if (incoming.clientMessageUid) {
              const optIdx = prev.findIndex(
                (m) => m._optimistic && m.clientMessageUid === incoming.clientMessageUid
              );
              if (optIdx !== -1) {
                const copy = [...prev];
                copy[optIdx] = incoming;
                return copy;
              }
            }
            return [...prev, incoming];
          });

          if (fromOther && !isAdmin) {
            markReadForConversation(convId, incoming.id);
          }
        }
        return;
      }

      if (event.type === 'chat:read') {
        const convId = Number(event.conversationId);
        const readerRole = event.readerRole;
        const readId = Number(event.lastReadMessageId || 0);
        setConversations((prev) =>
          prev.map((c) => {
            if (c.id !== convId) return c;
            const next = { ...c };
            if (readerRole === 'STUDENT') {
              next.studentLastReadMessageId = Math.max(c.studentLastReadMessageId || 0, readId);
              if (isStudent) next.unreadCount = 0;
            } else if (readerRole === 'CONSULTANT') {
              next.consultantLastReadMessageId = Math.max(c.consultantLastReadMessageId || 0, readId);
              if (!isStudent && !isAdmin) next.unreadCount = 0;
            }
            return next;
          })
        );
        return;
      }

      if (event.type === 'chat:unread') {
        const convId = Number(event.conversationId);
        const count = Number(event.unreadCount || 0);
        setConversations((prev) =>
          prev.map((c) => (c.id === convId ? { ...c, unreadCount: count } : c))
        );
        return;
      }

      if (event.type === 'chat:error') {
        setThreadError(event.message || 'Unable to process chat action.');
        if (event.clientMessageUid) {
          setMessages((prev) =>
            prev.filter((m) => !(m._optimistic && m.clientMessageUid === event.clientMessageUid))
          );
        }
      }
    });

    return unsubscribe;
  }, [subscribeChatEvents, user, isAdmin, isStudent, loadConversations, searchInput, markReadForConversation]);

  const activeConversation = useMemo(
    () => conversations.find((c) => c.id === selectedId) || null,
    [conversations, selectedId]
  );

  const filteredConversations = useMemo(() => {
    const q = searchInput.trim().toLowerCase();
    if (!q) return conversations;
    return conversations.filter((c) => {
      const hay = [
        c.student?.fullName,
        c.student?.email,
        c.consultant?.fullName,
        c.consultant?.email,
        ...(c.applicationReferences || []),
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      return hay.includes(q);
    });
  }, [conversations, searchInput]);

  async function handleLoadOlder() {
    if (!selectedId || loadingOlder || !hasMore || messages.length === 0) return;
    setLoadingOlder(true);
    shouldScrollToBottomRef.current = false;
    const container = messageListRef.current;
    const prevScrollHeight = container ? container.scrollHeight : 0;

    const oldestId = messages[0].id;
    const res = await fetchChatMessages(selectedId, { beforeId: oldestId, limit: 50 });
    if (res.ok && res.data && res.data.success && res.data.data) {
      const older = res.data.data.messages || [];
      setHasMore(Boolean(res.data.data.hasMore));
      setMessages((prev) => {
        const existingIds = new Set(prev.map((m) => m.id));
        const merged = [...older.filter((m) => !existingIds.has(m.id)), ...prev];
        return merged;
      });
      window.requestAnimationFrame(() => {
        if (container) {
          container.scrollTop = container.scrollHeight - prevScrollHeight;
        }
      });
    }
    setLoadingOlder(false);
  }

  function emitTyping(isTyping) {
    if (!activeConversation || !activeConversation.canSend || isAdmin) return;
    if (typingSentRef.current === isTyping) return;
    typingSentRef.current = isTyping;
    sendWsPayload({
      type: 'typing',
      conversationId: activeConversation.id,
      isTyping,
    });
  }

  function handleDraftChange(e) {
    const val = e.target.value;
    setDraft(val);
    if (!activeConversation || !activeConversation.canSend) return;

    if (val.trim().length > 0) {
      emitTyping(true);
      if (typingTimeoutRef.current) {
        window.clearTimeout(typingTimeoutRef.current);
      }
      typingTimeoutRef.current = window.setTimeout(() => {
        emitTyping(false);
      }, 2200);
    } else {
      emitTyping(false);
    }
  }

  async function handleSendMessage(e) {
    if (e) e.preventDefault();
    if (!activeConversation || !activeConversation.canSend || sending) return;

    const trimmed = draft.trim();
    if (!trimmed) return;
    if (trimmed.length > MAX_MESSAGE_CHARS) {
      setThreadError(`Message cannot exceed ${MAX_MESSAGE_CHARS} characters.`);
      return;
    }

    setThreadError('');
    if (typingTimeoutRef.current) {
      window.clearTimeout(typingTimeoutRef.current);
    }
    emitTyping(false);

    const clientUid = generateClientUid();
    setDraft('');
    shouldScrollToBottomRef.current = true;

    const optimisticMsg = {
      id: `opt-${clientUid}`,
      conversationId: activeConversation.id,
      senderId: user.id,
      senderName: user.fullName,
      senderRole: user.role,
      body: trimmed,
      clientMessageUid: clientUid,
      createdAt: new Date().toISOString(),
      _optimistic: true,
    };

    const sentViaWs = sendWsPayload({
      type: 'send_message',
      conversationId: activeConversation.id,
      body: trimmed,
      clientMessageUid: clientUid,
    });

    if (sentViaWs) {
      setMessages((prev) => [...prev, optimisticMsg]);
      return;
    }

    // Fallback to REST if WebSocket is momentarily reconnecting
    setSending(true);
    const res = await sendChatMessageRest(activeConversation.id, {
      body: trimmed,
      clientMessageUid: clientUid,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      const persisted = res.data.data;
      setMessages((prev) => (prev.some((m) => m.id === persisted.id) ? prev : [...prev, persisted]));
      setConversations((prev) =>
        prev.map((c) =>
          c.id === activeConversation.id
            ? {
                ...c,
                lastMessageId: persisted.id,
                lastMessagePreview: persisted.body,
                lastMessageAt: persisted.createdAt,
                lastMessageSenderId: persisted.senderId,
              }
            : c
        )
      );
    } else {
      setThreadError(res.error || 'Failed to send message.');
      setDraft(trimmed);
    }
    setSending(false);
  }

  function handleKeyDown(e) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSendMessage();
    }
  }

  function handleSelectConversation(convId) {
    setSelectedId(convId);
    setSearchParams({ conversationId: String(convId) }, { replace: true });
  }

  const wsBadge = getWsBadge(wsStatus);
  const activeTyping = activeConversation ? typingByConversation[activeConversation.id] : null;
  const activeCounterpartOnline = activeConversation
    ? isUserOnline(activeConversation.counterpart?.id, activeConversation.counterpart?.online)
    : false;
  const counterpartLastReadId = activeConversation
    ? isStudent
      ? activeConversation.consultantLastReadMessageId
      : activeConversation.studentLastReadMessageId
    : 0;

  return (
    <div className="container workspace-page">
      <div className="detail-breadcrumb">
        <Link to={dashboardPath} className="btn btn-secondary btn-compact">
          <ArrowLeftIcon />
          <span>Back to Dashboard</span>
        </Link>
      </div>

      <header className="workspace-header">
        <div>
          <div className="mono-label">
            {isAdmin ? 'Administration • Live Chat Oversight' : isStudent ? 'Student Portal • Live Messaging' : 'Advisory Caseload • Live Messaging'}
          </div>
          <h1 className="page-title">{isAdmin ? 'Consultancy Chat Oversight' : 'Live Advisor Chat'}</h1>
          <p className="page-subtitle">
            {isAdmin
              ? 'Real-time read-only visibility across student and consultant conversations'
              : isStudent
              ? 'Real-time direct communication with your assigned UK education consultant'
              : 'Real-time direct messaging with students assigned to your caseload'}
          </p>
        </div>

        <div className="workspace-status-group">
          <span className={wsBadge.className} title={wsError || `WebSocket status: ${wsStatus}`}>
            <span className={`status-dot ${wsBadge.dot}`} aria-hidden="true" />
            <span>{wsBadge.label}</span>
          </span>
          {(wsStatus === 'disconnected' || wsStatus === 'error' || wsStatus === 'reconnecting') && (
            <button type="button" className="btn btn-secondary btn-compact" onClick={reconnectNow}>
              <RefreshIcon />
              <span>Reconnect</span>
            </button>
          )}
        </div>
      </header>

      {wsError && <NoticeBanner type="warning">{wsError}</NoticeBanner>}
      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      {loadingConversations ? (
        <LoadingSpinner label="Loading conversations" />
      ) : conversations.length === 0 ? (
        <section className="section-card">
          <EmptyState
            icon={UsersIcon}
            title={
              isStudent
                ? 'No Assigned Consultant Yet'
                : isAdmin
                ? 'No Consultancy Conversations Yet'
                : 'No Assigned Students Yet'
            }
            description={
              isStudent
                ? 'Once an administrator assigns an advisor to your submitted application, your real-time chat channel will appear here automatically.'
                : isAdmin
                ? 'Conversations appear here once students have assigned consultants or exchanged messages.'
                : 'Once an administrator assigns student applications to you, you can message your assigned students here.'
            }
            action={
              <Link to={isStudent ? '/student/applications' : '/staff/applications'} className="btn btn-primary btn-compact">
                {isStudent ? 'View My Applications' : 'View Applications'}
              </Link>
            }
          />
        </section>
      ) : (
        <div className="chat-shell" role="region" aria-label="Real-time messaging workspace">
          {/* Left Panel: Conversation List */}
          <aside className="chat-sidebar" aria-label="Conversations">
            <div className="chat-sidebar-search">
              <div className="filter-search-wrap">
                <SearchIcon className="filter-search-icon" />
                <input
                  type="search"
                  className="form-input filter-search-input"
                  placeholder={isAdmin ? 'Search student, advisor, or ref...' : 'Search name or ref...'}
                  value={searchInput}
                  onChange={(e) => setSearchInput(e.target.value)}
                  aria-label="Filter conversations"
                />
              </div>
            </div>

            <div className="chat-conv-list">
              {filteredConversations.length === 0 ? (
                <div className="chat-conv-empty">No matching conversations.</div>
              ) : (
                filteredConversations.map((conv) => {
                  const selected = conv.id === selectedId;
                  const studentOn = isUserOnline(conv.student?.id, conv.student?.online);
                  const consultantOn = isUserOnline(conv.consultant?.id, conv.consultant?.online);
                  const counterpartOn = isStudent ? consultantOn : studentOn;
                  const title = isAdmin
                    ? `${conv.student?.fullName} ↔ ${conv.consultant?.fullName}`
                    : conv.counterpart?.fullName || 'Participant';

                  return (
                    <button
                      key={conv.id}
                      type="button"
                      className={`chat-conv-item${selected ? ' chat-conv-item-active' : ''}`}
                      onClick={() => handleSelectConversation(conv.id)}
                    >
                      <div className="chat-conv-item-top">
                        <div className="chat-conv-name-row">
                          <span
                            className={`status-dot ${
                              isAdmin
                                ? studentOn || consultantOn
                                  ? 'status-dot-up'
                                  : 'status-dot-muted'
                                : counterpartOn
                                ? 'status-dot-up'
                                : 'status-dot-muted'
                            }`}
                            title={
                              isAdmin
                                ? `Student: ${studentOn ? 'Online' : 'Offline'} • Advisor: ${consultantOn ? 'Online' : 'Offline'}`
                                : counterpartOn
                                ? 'Online'
                                : 'Offline'
                            }
                            aria-hidden="true"
                          />
                          <span className="chat-conv-name">{title}</span>
                        </div>
                        <div className="chat-conv-meta-right">
                          {conv.lastMessageAt && (
                            <span className="chat-conv-time">{formatShortTime(conv.lastMessageAt)}</span>
                          )}
                          {!isAdmin && conv.unreadCount > 0 && (
                            <span className="badge-unread" aria-label={`${conv.unreadCount} unread messages`}>
                              {conv.unreadCount}
                            </span>
                          )}
                        </div>
                      </div>

                      {conv.applicationReferences && conv.applicationReferences.length > 0 && (
                        <div className="chat-conv-refs">{conv.applicationReferences[0]}</div>
                      )}

                      <div className="chat-conv-preview">
                        {conv.lastMessagePreview || 'No messages yet — start the conversation.'}
                      </div>
                    </button>
                  );
                })
              )}
            </div>
          </aside>

          {/* Right Panel: Active Thread */}
          <section className="chat-thread" aria-label="Conversation messages">
            {!activeConversation ? (
              <div className="chat-thread-empty">
                <MessageSquareIcon />
                <p>Select a conversation to view messages.</p>
              </div>
            ) : (
              <>
                <header className="chat-thread-header">
                  <div className="chat-thread-identity">
                    <div className="chat-thread-title-row">
                      <h2 className="chat-thread-title">
                        {isAdmin
                          ? `${activeConversation.student?.fullName} ↔ ${activeConversation.consultant?.fullName}`
                          : activeConversation.counterpart?.fullName}
                      </h2>
                      {!isAdmin ? (
                        <span className={activeCounterpartOnline ? 'status-pill status-pill-up' : 'badge-muted'}>
                          {activeCounterpartOnline ? 'Online' : 'Offline'}
                        </span>
                      ) : (
                        <span className="badge-gold">
                          <ShieldIcon />
                          <span>Oversight (Read-Only)</span>
                        </span>
                      )}
                    </div>
                    <div className="chat-thread-subtitle">
                      {isAdmin ? (
                        <span>
                          Student: <span className="mono-val">{activeConversation.student?.email}</span> • Advisor:{' '}
                          <span className="mono-val">{activeConversation.consultant?.email}</span>
                        </span>
                      ) : (
                        <span className="mono-val">{activeConversation.counterpart?.email}</span>
                      )}
                    </div>
                    {activeConversation.applicationReferences &&
                      activeConversation.applicationReferences.length > 0 && (
                        <div className="chat-thread-app-tags">
                          {activeConversation.applicationReferences.map((ref) => (
                            <span key={ref} className="badge-muted">
                              {ref}
                            </span>
                          ))}
                        </div>
                      )}
                  </div>

                  {isAdmin && (
                    <StatusBadge status={activeConversation.activeAssignment ? 'ASSIGNED' : 'COMPLETED'} />
                  )}
                </header>

                <div className="chat-doc-reminder" role="note">
                  <FileTextIcon />
                  <span>
                    Need to share passports, transcripts, or English certificates? Use the{' '}
                    <Link
                      to={isStudent ? '/student/documents' : '/staff/applications'}
                      className="text-link"
                    >
                      Document Vault module
                    </Link>{' '}
                    instead of chat.
                  </span>
                </div>

                {threadError && (
                  <div style={{ padding: '0 20px' }}>
                    <NoticeBanner type="error">{threadError}</NoticeBanner>
                  </div>
                )}

                <div className="chat-messages-scroll" ref={messageListRef}>
                  {loadingMessages ? (
                    <LoadingSpinner label="Loading message history" />
                  ) : (
                    <>
                      {hasMore && (
                        <div className="chat-load-older-wrap">
                          <button
                            type="button"
                            className="btn btn-secondary btn-compact"
                            onClick={handleLoadOlder}
                            disabled={loadingOlder}
                          >
                            {loadingOlder ? 'Loading earlier...' : 'Load earlier messages'}
                          </button>
                        </div>
                      )}

                      {messages.length === 0 ? (
                        <div className="chat-thread-empty">
                          <MessageSquareIcon />
                          <p>
                            {isAdmin
                              ? 'No messages have been exchanged in this conversation yet.'
                              : 'No messages yet. Say hello to start the conversation.'}
                          </p>
                        </div>
                      ) : (
                        messages.map((msg, idx) => {
                          const isOwn = user && Number(msg.senderId) === Number(user.id);
                          const alignRight = isAdmin
                            ? msg.senderRole === 'CONSULTANT'
                            : isOwn;
                          const isLastOwnMessage =
                            !isAdmin &&
                            isOwn &&
                            idx === messages.length - 1 &&
                            typeof msg.id === 'number' &&
                            counterpartLastReadId >= msg.id;

                          return (
                            <div
                              key={msg.id}
                              className={`chat-msg-row ${alignRight ? 'chat-msg-row-own' : 'chat-msg-row-other'}`}
                            >
                              <div
                                className={`chat-msg-bubble ${
                                  alignRight ? 'chat-msg-bubble-own' : 'chat-msg-bubble-other'
                                }${msg._optimistic ? ' chat-msg-optimistic' : ''}`}
                              >
                                <div className="chat-msg-meta">
                                  <span className="chat-msg-sender">{msg.senderName}</span>
                                  <span className="chat-msg-role">{msg.senderRole}</span>
                                </div>
                                <div className="chat-msg-body">{msg.body}</div>
                                <div className="chat-msg-footer">
                                  <time
                                    dateTime={msg.createdAt}
                                    title={formatDateTime(msg.createdAt)}
                                    className="chat-msg-time"
                                  >
                                    {formatShortTime(msg.createdAt)}
                                  </time>
                                  {msg._optimistic && <span className="chat-msg-state">Sending...</span>}
                                  {isLastOwnMessage && <span className="chat-msg-state">Seen</span>}
                                </div>
                              </div>
                            </div>
                          );
                        })
                      )}

                      {activeTyping && activeTyping.isTyping !== false && (
                        <div className="chat-typing-indicator" aria-live="polite">
                          {activeTyping.fullName} is typing...
                        </div>
                      )}

                      <div ref={messagesEndRef} />
                    </>
                  )}
                </div>

                {isAdmin ? (
                  <div className="chat-readonly-bar">
                    <ShieldIcon />
                    <span>
                      Administrative Oversight Mode — Messages are read-only for administrators to preserve
                      authentic student-consultant attribution.
                    </span>
                  </div>
                ) : !activeConversation.canSend ? (
                  <div className="chat-readonly-bar">
                    <span>
                      Messaging is currently unavailable because this assignment or participant account is inactive.
                    </span>
                  </div>
                ) : (
                  <form className="chat-composer" onSubmit={handleSendMessage}>
                    <div className="chat-composer-input-wrap">
                      <textarea
                        className="form-input chat-composer-textarea"
                        rows={2}
                        maxLength={MAX_MESSAGE_CHARS}
                        placeholder="Write a message... (Enter to send, Shift+Enter for new line)"
                        value={draft}
                        onChange={handleDraftChange}
                        onKeyDown={handleKeyDown}
                        onBlur={() => emitTyping(false)}
                        aria-label="Chat message input"
                      />
                      {draft.length > 1500 && (
                        <span className="chat-char-counter">
                          {draft.length} / {MAX_MESSAGE_CHARS}
                        </span>
                      )}
                    </div>
                    <button
                      type="submit"
                      className="btn btn-primary chat-send-btn"
                      disabled={sending || !draft.trim()}
                    >
                      <SendIcon />
                      <span>{sending ? 'Sending...' : 'Send'}</span>
                    </button>
                  </form>
                )}
              </>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
