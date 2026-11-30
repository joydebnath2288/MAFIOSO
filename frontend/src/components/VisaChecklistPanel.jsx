import { useCallback, useEffect, useMemo, useState } from 'react';
import { ExternalLinkIcon, PassportIcon } from './Icons';
import { LoadingSpinner } from './LoadingSpinner';
import { NoticeBanner } from './NoticeBanner';
import { EmptyState } from './EmptyState';
import { StatusBadge } from './StatusBadge';
import {
  fetchAdminVisaChecklist,
  updateAdminVisaChecklistItem,
} from '../services/adminService';
import {
  fetchConsultantVisaChecklist,
  updateConsultantVisaChecklistItem,
} from '../services/consultantService';
import {
  fetchStudentVisaChecklist,
  updateStudentVisaChecklistItem,
} from '../services/studentService';
import { formatDateTime } from '../utils/validation';

const STUDENT_STATUS_OPTIONS = ['PENDING', 'IN_PROGRESS', 'SUBMITTED'];
const STAFF_STATUS_OPTIONS = ['PENDING', 'IN_PROGRESS', 'SUBMITTED', 'VERIFIED', 'NOT_APPLICABLE'];

export function VisaChecklistPanel({ applicationId, role = 'STUDENT' }) {
  const isStaff = role === 'ADMIN' || role === 'CONSULTANT';
  const [checklist, setChecklist] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [drafts, setDrafts] = useState({});
  const [savingId, setSavingId] = useState(null);

  const loadChecklist = useCallback(async () => {
    if (!applicationId) return;
    setLoading(true);
    setError('');
    const res =
      role === 'ADMIN'
        ? await fetchAdminVisaChecklist(applicationId)
        : role === 'CONSULTANT'
        ? await fetchConsultantVisaChecklist(applicationId)
        : await fetchStudentVisaChecklist(applicationId);

    if (res.ok && res.data && res.data.success && res.data.data) {
      const data = res.data.data;
      setChecklist(data);
      const nextDrafts = {};
      (data.items || []).forEach((item) => {
        nextDrafts[item.id] = {
          status: item.status,
          note: isStaff ? item.consultantNotes || '' : item.studentNotes || '',
        };
      });
      setDrafts(nextDrafts);
    } else {
      setError(res.error || 'Unable to load UK Student Visa checklist.');
    }
    setLoading(false);
  }, [applicationId, role, isStaff]);

  useEffect(() => {
    loadChecklist();
  }, [loadChecklist]);

  const groupedItems = useMemo(() => {
    const items = (checklist && checklist.items) || [];
    const groups = [];
    const byCategory = new Map();
    for (const item of items) {
      const cat = item.category || 'General';
      if (!byCategory.has(cat)) {
        const entry = { category: cat, items: [] };
        byCategory.set(cat, entry);
        groups.push(entry);
      }
      byCategory.get(cat).items.push(item);
    }
    return groups;
  }, [checklist]);

  function updateDraft(itemId, patch) {
    setDrafts((prev) => ({
      ...prev,
      [itemId]: {
        ...(prev[itemId] || {}),
        ...patch,
      },
    }));
  }

  async function handleSaveItem(item) {
    if (savingId) return;
    const draft = drafts[item.id] || { status: item.status, note: '' };
    setSavingId(item.id);
    setError('');
    setFeedback('');
    try {
      const res =
        role === 'ADMIN'
          ? await updateAdminVisaChecklistItem(applicationId, item.id, {
              status: draft.status,
              consultantNotes: draft.note,
            })
          : role === 'CONSULTANT'
          ? await updateConsultantVisaChecklistItem(applicationId, item.id, {
              status: draft.status,
              consultantNotes: draft.note,
            })
          : await updateStudentVisaChecklistItem(applicationId, item.id, {
              status: draft.status,
              studentNotes: draft.note,
            });

      if (res.ok && res.data && res.data.success) {
        setFeedback(`Updated "${item.itemTitle}".`);
        await loadChecklist();
      } else {
        setError(res.error || 'Unable to update checklist item.');
      }
    } finally {
      setSavingId(null);
    }
  }

  if (loading) {
    return <LoadingSpinner label="Loading UK Student Visa checklist" />;
  }

  if (error && !checklist) {
    return <NoticeBanner type="error">{error}</NoticeBanner>;
  }

  if (!checklist || !checklist.items || checklist.items.length === 0) {
    return (
      <EmptyState
        icon={PassportIcon}
        title="No visa checklist items available"
        description="Administrators have not configured active UK Student Visa checklist templates yet."
      />
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
      {checklist.guidanceDisclaimer && (
        <NoticeBanner type="info">{checklist.guidanceDisclaimer}</NoticeBanner>
      )}
      {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      <div className="visa-summary-strip">
        <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', justifyContent: 'center' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', gap: '12px' }}>
            <span style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-primary)' }}>
              Checklist Readiness — {checklist.progressPercent}%
            </span>
            <span className="mono-label" style={{ fontVariantNumeric: 'tabular-nums' }}>
              {checklist.verifiedPercent}% consultant-verified
            </span>
          </div>
          <div className="profile-completion-bar-track" aria-hidden="true">
            <div
              className="profile-completion-bar-fill"
              style={{ width: `${checklist.progressPercent}%` }}
            />
          </div>
        </div>

        <div className="visa-progress-counts">
          <div className="visa-count-cell">
            <span className="visa-count-num">{checklist.verifiedCount}</span>
            <span className="visa-count-label">Verified</span>
          </div>
          <div className="visa-count-cell">
            <span className="visa-count-num">{checklist.submittedCount}</span>
            <span className="visa-count-label">Submitted</span>
          </div>
          <div className="visa-count-cell">
            <span className="visa-count-num">{checklist.inProgressCount}</span>
            <span className="visa-count-label">In Progress</span>
          </div>
          <div className="visa-count-cell">
            <span className="visa-count-num">{checklist.pendingCount}</span>
            <span className="visa-count-label">Pending</span>
          </div>
        </div>
      </div>

      {groupedItems.map((group) => (
        <div key={group.category} className="visa-category-group">
          <div className="visa-category-heading">{group.category}</div>
          {group.items.map((item) => {
            const draft = drafts[item.id] || { status: item.status, note: '' };
            const lockedForStudent = !isStaff && item.status === 'VERIFIED';
            const statusChoices = isStaff ? STAFF_STATUS_OPTIONS : STUDENT_STATUS_OPTIONS;
            const isSaving = savingId === item.id;

            return (
              <div key={item.id} className="visa-item-card">
                <div className="visa-item-head">
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                      <h3 className="visa-item-title">{item.itemTitle}</h3>
                      <span className="mono-badge">{item.required ? 'Required' : 'If applicable'}</span>
                    </div>
                    {item.description && <p className="visa-item-desc">{item.description}</p>}
                  </div>
                  <StatusBadge status={item.status} />
                </div>

                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '12px' }}>
                  <a
                    href={item.officialGuidanceUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="official-source-link"
                  >
                    <span>Official GOV.UK guidance</span>
                    <ExternalLinkIcon />
                  </a>

                  {item.verifiedByName && item.verifiedAt && (
                    <span className="verified-stamp">
                      Verified by {item.verifiedByName} on {formatDateTime(item.verifiedAt)}
                    </span>
                  )}
                </div>

                {isStaff && item.studentNotes && (
                  <div className="notice-banner notice-banner-info" style={{ padding: '10px 12px' }}>
                    <span style={{ fontWeight: 600 }}>Student note:</span> {item.studentNotes}
                  </div>
                )}

                {!isStaff && item.consultantNotes && (
                  <div className="notice-banner notice-banner-info" style={{ padding: '10px 12px' }}>
                    <span style={{ fontWeight: 600 }}>Advisor feedback:</span> {item.consultantNotes}
                  </div>
                )}

                <div className="visa-item-controls">
                  <div className="form-field">
                    <label htmlFor={`visa-status-${item.id}`} className="form-label">
                      {isStaff ? 'Verification status' : 'Your progress'}
                    </label>
                    <select
                      id={`visa-status-${item.id}`}
                      className="form-input"
                      value={draft.status}
                      onChange={(e) => updateDraft(item.id, { status: e.target.value })}
                      disabled={lockedForStudent || isSaving}
                    >
                      {lockedForStudent ? (
                        <option value="VERIFIED">Verified</option>
                      ) : (
                        statusChoices.map((st) => (
                          <option key={st} value={st}>
                            {st.replace(/_/g, ' ')}
                          </option>
                        ))
                      )}
                    </select>
                  </div>

                  <div className="form-field">
                    <label htmlFor={`visa-note-${item.id}`} className="form-label">
                      {isStaff ? 'Consultant feedback note' : 'Student note'}
                    </label>
                    <input
                      id={`visa-note-${item.id}`}
                      type="text"
                      className="form-input"
                      placeholder={
                        isStaff
                          ? 'Verification remarks or follow-up instructions'
                          : 'Reference, date booked, or readiness note'
                      }
                      value={draft.note}
                      onChange={(e) => updateDraft(item.id, { note: e.target.value })}
                      disabled={lockedForStudent || isSaving}
                    />
                  </div>

                  <button
                    type="button"
                    className="btn btn-secondary btn-compact"
                    style={{ height: '42px' }}
                    onClick={() => handleSaveItem(item)}
                    disabled={lockedForStudent || isSaving}
                  >
                    {isSaving ? 'Saving' : lockedForStudent ? 'Locked' : 'Save'}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      ))}
    </div>
  );
}
