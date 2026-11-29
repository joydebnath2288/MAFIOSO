import { createContext, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { buildChatWebSocketUrl, fetchChatUnreadCount } from '../services/chatService';

export const ChatContext = createContext(null);

export function getChatPathForRole(role) {
  if (role === 'STUDENT') {
    return '/student/chat';
  }
  if (role === 'CONSULTANT' || role === 'ADMIN') {
    return '/staff/chat';
  }
  return '/';
}

export function ChatProvider({ children }) {
  const { user, isAuthenticated } = useAuth();
  const [wsStatus, setWsStatus] = useState('disconnected');
  const [wsError, setWsError] = useState('');
  const [totalUnreadCount, setTotalUnreadCount] = useState(0);
  const [unreadByConversation, setUnreadByConversation] = useState({});
  const [onlineUsers, setOnlineUsers] = useState({});
  const [typingByConversation, setTypingByConversation] = useState({});
  const [latestNotification, setLatestNotification] = useState(null);

  const socketRef = useRef(null);
  const reconnectTimerRef = useRef(null);
  const heartbeatTimerRef = useRef(null);
  const reconnectAttemptRef = useRef(0);
  const listenersRef = useRef(new Set());
  const activeConversationIdRef = useRef(null);
  const userRef = useRef(user);
  userRef.current = user;

  const setActiveConversationId = useCallback((conversationId) => {
    activeConversationIdRef.current = conversationId != null ? Number(conversationId) : null;
  }, []);

  const dismissNotification = useCallback(() => {
    setLatestNotification(null);
  }, []);

  const applyUnreadSummary = useCallback((total, byConv) => {
    setTotalUnreadCount(Number(total || 0));
    if (byConv && typeof byConv === 'object') {
      setUnreadByConversation(byConv);
    }
  }, []);

  const refreshUnreadSummary = useCallback(async () => {
    if (!isAuthenticated || !userRef.current) {
      return;
    }
    const res = await fetchChatUnreadCount();
    if (res.ok && res.data && res.data.success && res.data.data) {
      applyUnreadSummary(
        res.data.data.totalUnreadCount || 0,
        res.data.data.unreadByConversation || {}
      );
    }
  }, [isAuthenticated, applyUnreadSummary]);

  const subscribeChatEvents = useCallback((listener) => {
    listenersRef.current.add(listener);
    return () => {
      listenersRef.current.delete(listener);
    };
  }, []);

  const emitEvent = useCallback((payload) => {
    listenersRef.current.forEach((listener) => {
      try {
        listener(payload);
      } catch {
        // Isolate listener errors
      }
    });
  }, []);

  // Expire stale typing indicators cleanly
  useEffect(() => {
    const interval = window.setInterval(() => {
      const now = Date.now();
      setTypingByConversation((prev) => {
        let changed = false;
        const next = {};
        Object.entries(prev).forEach(([convId, entry]) => {
          if (entry && entry.expiresAt > now) {
            next[convId] = entry;
          } else {
            changed = true;
          }
        });
        return changed ? next : prev;
      });
    }, 1000);
    return () => window.clearInterval(interval);
  }, []);

  const clearTimers = useCallback(() => {
    if (reconnectTimerRef.current) {
      window.clearTimeout(reconnectTimerRef.current);
      reconnectTimerRef.current = null;
    }
    if (heartbeatTimerRef.current) {
      window.clearInterval(heartbeatTimerRef.current);
      heartbeatTimerRef.current = null;
    }
  }, []);

  const disconnectSocket = useCallback(() => {
    clearTimers();
    const sock = socketRef.current;
    socketRef.current = null;
    if (sock) {
      try {
        sock.onopen = null;
        sock.onmessage = null;
        sock.onerror = null;
        sock.onclose = null;
        if (sock.readyState === WebSocket.OPEN || sock.readyState === WebSocket.CONNECTING) {
          sock.close(1000, 'client-disconnect');
        }
      } catch {
        // Ignore close errors
      }
    }
  }, [clearTimers]);

  const connectSocket = useCallback(
    (isReconnect = false) => {
      if (!isAuthenticated || !userRef.current) {
        return;
      }
      disconnectSocket();
      setWsStatus(isReconnect ? 'reconnecting' : 'connecting');
      setWsError('');

      let socket;
      try {
        socket = new WebSocket(buildChatWebSocketUrl());
      } catch (err) {
        setWsStatus('error');
        setWsError((err && err.message) || 'Unable to establish WebSocket connection.');
        return;
      }

      socketRef.current = socket;

      socket.onopen = () => {
        if (socketRef.current !== socket) return;
        reconnectAttemptRef.current = 0;
        setWsStatus('connected');
        setWsError('');

        heartbeatTimerRef.current = window.setInterval(() => {
          if (socketRef.current === socket && socket.readyState === WebSocket.OPEN) {
            try {
              socket.send(JSON.stringify({ type: 'ping' }));
            } catch {
              // Handled on close
            }
          }
        }, 25000);
      };

      socket.onmessage = (event) => {
        if (socketRef.current !== socket) return;
        let payload = null;
        try {
          payload = JSON.parse(event.data);
        } catch {
          return;
        }
        if (!payload || !payload.type) {
          return;
        }

        if (payload.type === 'chat:connected') {
          setTotalUnreadCount(Number(payload.totalUnreadCount || 0));
          if (payload.unreadByConversation && typeof payload.unreadByConversation === 'object') {
            setUnreadByConversation(payload.unreadByConversation);
          }
          const onlineMap = {};
          if (Array.isArray(payload.onlineUserIds)) {
            payload.onlineUserIds.forEach((uid) => {
              onlineMap[Number(uid)] = true;
            });
          }
          setOnlineUsers(onlineMap);
        } else if (payload.type === 'chat:presence') {
          setOnlineUsers((prev) => ({
            ...prev,
            [Number(payload.userId)]: Boolean(payload.online),
          }));
        } else if (payload.type === 'chat:unread') {
          const convId = Number(payload.conversationId);
          setUnreadByConversation((prev) => ({
            ...prev,
            [convId]: Number(payload.unreadCount || 0),
          }));
          setTotalUnreadCount(Number(payload.totalUnreadCount || 0));
        } else if (payload.type === 'chat:typing') {
          const convId = Number(payload.conversationId);
          setTypingByConversation((prev) => {
            if (!payload.isTyping) {
              if (!prev[convId]) return prev;
              const copy = { ...prev };
              delete copy[convId];
              return copy;
            }
            return {
              ...prev,
              [convId]: {
                userId: Number(payload.userId),
                fullName: payload.fullName || 'Participant',
                role: payload.role,
                expiresAt: Date.now() + 4500,
              },
            };
          });
        } else if (payload.type === 'chat:message' && payload.message) {
          const msg = payload.message;
          const convId = Number(payload.conversationId);
          // Clear typing indicator from sender when message arrives
          setTypingByConversation((prev) => {
            const existing = prev[convId];
            if (existing && Number(existing.userId) === Number(msg.senderId)) {
              const copy = { ...prev };
              delete copy[convId];
              return copy;
            }
            return prev;
          });

          const currentUser = userRef.current;
          const isFromOther = currentUser && Number(msg.senderId) !== Number(currentUser.id);
          const isViewingThisConv = activeConversationIdRef.current === convId;
          if (isFromOther && currentUser.role !== 'ADMIN' && !isViewingThisConv) {
            setLatestNotification({
              id: msg.id,
              conversationId: convId,
              senderName: msg.senderName || 'New message',
              senderRole: msg.senderRole,
              preview: msg.body && msg.body.length > 90 ? `${msg.body.slice(0, 87)}...` : msg.body,
              timestamp: msg.createdAt,
            });
          }
        }

        emitEvent(payload);
      };

      socket.onerror = () => {
        if (socketRef.current !== socket) return;
        setWsError('Live chat connection interrupted.');
      };

      socket.onclose = (event) => {
        if (socketRef.current !== socket) return;
        clearTimers();
        socketRef.current = null;

        if (!isAuthenticated || !userRef.current) {
          setWsStatus('disconnected');
          return;
        }

        // 1008 = policy violation (auth/session invalid)
        if (event && event.code === 1008) {
          setWsStatus('error');
          setWsError(event.reason || 'WebSocket session rejected. Please sign in again.');
          return;
        }

        setWsStatus('reconnecting');
        const attempt = reconnectAttemptRef.current;
        reconnectAttemptRef.current = Math.min(attempt + 1, 5);
        const delayMs = Math.min(1000 * Math.pow(2, attempt), 15000);
        reconnectTimerRef.current = window.setTimeout(() => {
          connectSocket(true);
        }, delayMs);
      };
    },
    [isAuthenticated, disconnectSocket, clearTimers, emitEvent]
  );

  useEffect(() => {
    if (isAuthenticated && user) {
      refreshUnreadSummary();
      connectSocket(false);
    } else {
      disconnectSocket();
      setWsStatus('disconnected');
      setWsError('');
      setTotalUnreadCount(0);
      setUnreadByConversation({});
      setOnlineUsers({});
      setTypingByConversation({});
      setLatestNotification(null);
      activeConversationIdRef.current = null;
    }

    return () => {
      disconnectSocket();
    };
  }, [isAuthenticated, user, connectSocket, disconnectSocket, refreshUnreadSummary]);

  const sendWsPayload = useCallback((payload) => {
    const sock = socketRef.current;
    if (!sock || sock.readyState !== WebSocket.OPEN) {
      return false;
    }
    try {
      sock.send(JSON.stringify(payload));
      return true;
    } catch {
      return false;
    }
  }, []);

  const reconnectNow = useCallback(() => {
    reconnectAttemptRef.current = 0;
    connectSocket(true);
  }, [connectSocket]);

  const value = useMemo(
    () => ({
      wsStatus,
      wsError,
      totalUnreadCount,
      unreadByConversation,
      onlineUsers,
      typingByConversation,
      latestNotification,
      dismissNotification,
      setActiveConversationId,
      applyUnreadSummary,
      refreshUnreadSummary,
      subscribeChatEvents,
      sendWsPayload,
      reconnectNow,
    }),
    [
      wsStatus,
      wsError,
      totalUnreadCount,
      unreadByConversation,
      onlineUsers,
      typingByConversation,
      latestNotification,
      dismissNotification,
      setActiveConversationId,
      applyUnreadSummary,
      refreshUnreadSummary,
      subscribeChatEvents,
      sendWsPayload,
      reconnectNow,
    ]
  );

  return <ChatContext.Provider value={value}>{children}</ChatContext.Provider>;
}
