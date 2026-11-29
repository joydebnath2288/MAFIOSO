import { useNavigate } from 'react-router-dom';
import { getChatPathForRole } from '../context/ChatContext';
import { useAuth } from '../hooks/useAuth';
import { useChat } from '../hooks/useChat';
import { CloseIcon, MessageSquareIcon } from './Icons';

export function ChatNotificationToast() {
  const { user, isAuthenticated } = useAuth();
  const { latestNotification, dismissNotification } = useChat();
  const navigate = useNavigate();

  if (!isAuthenticated || !user || !latestNotification) {
    return null;
  }

  function handleOpenChat() {
    const convId = latestNotification.conversationId;
    dismissNotification();
    navigate(`${getChatPathForRole(user.role)}?conversationId=${convId}`);
  }

  return (
    <aside className="chat-toast" role="status" aria-live="polite" aria-label="New message notification">
      <div className="chat-toast-icon" aria-hidden="true">
        <MessageSquareIcon />
      </div>
      <div className="chat-toast-body">
        <div className="chat-toast-title">{latestNotification.senderName}</div>
        <div className="chat-toast-preview">{latestNotification.preview}</div>
        <button type="button" className="text-link chat-toast-action" onClick={handleOpenChat}>
          Open live chat →
        </button>
      </div>
      <button
        type="button"
        className="modal-close-btn"
        aria-label="Dismiss notification"
        onClick={dismissNotification}
      >
        <CloseIcon />
      </button>
    </aside>
  );
}
