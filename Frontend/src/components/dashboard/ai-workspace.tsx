'use client';

import { FormEvent, useCallback, useEffect, useRef, useState } from 'react';
import { BarChart3, BookOpen, FileText, MessageCircle, RefreshCw, Send, ShieldCheck, Sparkles, Upload } from 'lucide-react';

type Citation = { documentId: string; title: string; category: string };
type Conversation = { id: string; createdAt: string; updatedAt: string };
type Message = { id: string; role: string; content: string; citations: Citation[]; createdAt: string };
type ChatResponse = { conversationId: string; answer: string; citations: Citation[]; createdAt: string };
type Report = {
  id: string;
  patientId: string;
  fileName: string;
  status: 'PENDING_SUMMARY' | 'PENDING_REVIEW' | 'APPROVED' | 'REJECTED' | 'FAILED';
  summary: { overview: string; keyFindings: string[]; abnormalFindings: string[]; followUpItems: string[]; limitations: string } | null;
  createdAt: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
  reviewNote: string | null;
  externalProcessingConsent: boolean;
};
type KnowledgeDocument = { id: string; title: string; category: string; sourceName: string; status: string; createdAt: string };
type AnalyticsOverview = {
  fromDate: string;
  toDate: string;
  reportsPendingReview: number;
  reportsApproved: number;
  reportsRejected: number;
  activeKnowledgeDocuments: number;
  departmentAppointments: { departmentId: string; departmentName: string; appointments: number }[];
};
type AnalyticsReport = { data: AnalyticsOverview; report: string };

async function aiRequest<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api/ai/${path}`, { ...init, cache: 'no-store' });
  const text = await response.text();
  if (!response.ok) {
    let message = `AI Service request failed (${response.status}).`;
    if (text) {
      try {
        const body = JSON.parse(text);
        if (typeof body.message === 'string') message = body.message;
        else if (typeof body.detail === 'string') message = body.detail;
      } catch {
        message = text;
      }
    }
    throw new Error(message);
  }
  if (!text) throw new Error('AI Service returned an empty response.');
  return JSON.parse(text) as T;
}

function jsonBody(value: unknown, method = 'POST'): RequestInit {
  return { method, headers: { 'content-type': 'application/json' }, body: JSON.stringify(value) };
}

function dateLabel(value: string) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value));
}

export default function AIWorkspace({ role }: { role: string }) {
  const isPatient = role === 'PATIENT';
  const isDoctor = role === 'DOCTOR';
  const isAdmin = role === 'ADMIN' || role === 'SUPER_ADMIN';
  const tabs = [
    ...(isPatient || isDoctor ? [{ id: 'assistant', label: 'AI assistant', icon: MessageCircle }] : []),
    ...(isPatient || isDoctor || isAdmin ? [{ id: 'reports', label: isPatient ? 'My reports' : 'Report review', icon: FileText }] : []),
    ...(isDoctor || isAdmin ? [{ id: 'knowledge', label: 'Knowledge base', icon: BookOpen }] : []),
    ...(isAdmin ? [{ id: 'analytics', label: 'AI insights', icon: BarChart3 }] : []),
  ];
  const [activeTab, setActiveTab] = useState(tabs[0]?.id || 'reports');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [conversationId, setConversationId] = useState('');
  const [messages, setMessages] = useState<Message[]>([]);
  const [chatText, setChatText] = useState('');
  const [chatConsent, setChatConsent] = useState(false);
  const [toolId, setToolId] = useState('');
  const [toolMode, setToolMode] = useState<'appointments' | 'prescriptions'>('appointments');
  const [toolResult, setToolResult] = useState('');
  const [toolConsent, setToolConsent] = useState(false);
  const [historyPatientId, setHistoryPatientId] = useState('');
  const [historyConsent, setHistoryConsent] = useState(false);
  const [historyResult, setHistoryResult] = useState('');
  const [reports, setReports] = useState<Report[]>([]);
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploadConsent, setUploadConsent] = useState(false);
  const uploadInput = useRef<HTMLInputElement>(null);
  const [reviewNote, setReviewNote] = useState('');
  const [documents, setDocuments] = useState<KnowledgeDocument[]>([]);
  const [documentTitle, setDocumentTitle] = useState('');
  const [documentCategory, setDocumentCategory] = useState('');
  const [documentFile, setDocumentFile] = useState<File | null>(null);
  const documentInput = useRef<HTMLInputElement>(null);
  const [knowledgeQuery, setKnowledgeQuery] = useState('');
  const [knowledgeConsent, setKnowledgeConsent] = useState(false);
  const [citations, setCitations] = useState<Citation[]>([]);
  const [overview, setOverview] = useState<AnalyticsOverview | null>(null);
  const [analyticsQuestion, setAnalyticsQuestion] = useState('');
  const [analyticsResult, setAnalyticsResult] = useState('');

  const loadMessages = useCallback(async (id: string) => {
    const result = await aiRequest<Message[]>(`api/v1/assistant/conversations/${encodeURIComponent(id)}/messages`);
    setMessages(result);
  }, []);

  const loadConversations = useCallback(async () => {
    const result = await aiRequest<Conversation[]>('api/v1/assistant/conversations');
    setConversations(result);
    if (result.length) {
      setConversationId(result[0].id);
      await loadMessages(result[0].id);
    } else {
      setConversationId('');
      setMessages([]);
    }
  }, [loadMessages]);

  const loadReports = useCallback(async () => {
    const result = await aiRequest<Report[]>(isPatient ? 'api/v1/reports/me' : 'api/v1/reports/review-queue');
    setReports(result);
  }, [isPatient]);

  const loadDocuments = useCallback(async () => {
    setDocuments(await aiRequest<KnowledgeDocument[]>('api/v1/knowledge/documents'));
  }, []);

  const loadOverview = useCallback(async () => {
    setOverview(await aiRequest<AnalyticsOverview>('api/v1/analytics/overview'));
  }, []);

  useEffect(() => {
    setError('');
    if (activeTab === 'assistant') {
      void loadConversations().catch((cause: unknown) => setError(cause instanceof Error ? cause.message : 'Unable to load conversations.'));
    } else if (activeTab === 'reports') {
      void loadReports().catch((cause: unknown) => setError(cause instanceof Error ? cause.message : 'Unable to load reports.'));
    } else if (activeTab === 'knowledge') {
      void loadDocuments().catch((cause: unknown) => setError(cause instanceof Error ? cause.message : 'Unable to load knowledge documents.'));
    } else if (activeTab === 'analytics') {
      void loadOverview().catch((cause: unknown) => setError(cause instanceof Error ? cause.message : 'Unable to load AI analytics.'));
    }
  }, [activeTab, loadConversations, loadDocuments, loadOverview, loadReports]);

  async function run(action: () => Promise<void>, successMessage?: string) {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await action();
      if (successMessage) setNotice(successMessage);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'The AI Service request failed.');
    } finally {
      setBusy(false);
    }
  }

  async function sendMessage(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const message = chatText.trim();
    if (!message || !chatConsent) return;
    await run(async () => {
      const response = await aiRequest<ChatResponse>('api/v1/assistant/chat', jsonBody({
        conversationId: conversationId || null,
        message,
        externalProcessingConsent: true,
      }));
      setConversationId(response.conversationId);
      setConversations((current) => [
        { id: response.conversationId, createdAt: response.createdAt, updatedAt: response.createdAt },
        ...current.filter((item) => item.id !== response.conversationId),
      ]);
      setMessages((current) => [
        ...current,
        { id: `user-${response.createdAt}`, role: 'USER', content: message, citations: [], createdAt: response.createdAt },
        { id: `assistant-${response.createdAt}`, role: 'ASSISTANT', content: response.answer, citations: response.citations, createdAt: response.createdAt },
      ]);
      setChatText('');
    });
  }

  async function sendAssistantTool(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!toolId.trim() || !toolConsent) return;
    setToolResult('');
    await run(async () => {
      const result = await aiRequest<{ text: string }>(
        `api/v1/assistant/${toolMode}/${encodeURIComponent(toolId.trim())}/${toolMode === 'appointments' ? 'guidance' : 'explanation'}`,
        jsonBody({ externalProcessingConsent: true }),
      );
      setToolResult(result.text);
    });
  }

  async function sendHistorySummary(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!historyPatientId.trim() || !historyConsent) return;
    setHistoryResult('');
    await run(async () => {
      const result = await aiRequest<{ text: string }>(
        `api/v1/assistant/patients/${encodeURIComponent(historyPatientId.trim())}/history-summary`,
        jsonBody({ externalProcessingConsent: true, patientConsentConfirmed: true }),
      );
      setHistoryResult(result.text);
    });
  }

  async function uploadReport(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!uploadFile) return;
    await run(async () => {
      const form = new FormData();
      form.set('file', uploadFile);
      form.set('externalProcessingConsent', String(uploadConsent));
      const report = await aiRequest<Report>('api/v1/reports', { method: 'POST', body: form });
      setReports((current) => [report, ...current]);
      setUploadFile(null);
      if (uploadInput.current) uploadInput.current.value = '';
    }, 'Report uploaded.');
  }

  async function summarizeReport(reportId: string) {
    await run(async () => {
      const updated = await aiRequest<Report>(`api/v1/reports/${encodeURIComponent(reportId)}/summarize`, { method: 'POST' });
      setReports((current) => current.map((report) => report.id === reportId ? updated : report));
    }, 'Summary generated and sent for clinician review.');
  }

  async function reviewReport(reportId: string, approved: boolean) {
    await run(async () => {
      const updated = await aiRequest<Report>(
        `api/v1/reports/${encodeURIComponent(reportId)}/review`,
        jsonBody({ approved, note: reviewNote }, 'PATCH'),
      );
      setReports((current) => current.map((report) => report.id === reportId ? updated : report));
    }, approved ? 'Report approved.' : 'Report rejected.');
  }

  async function uploadKnowledgeDocument(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!documentFile || !documentTitle.trim() || !documentCategory.trim()) return;
    await run(async () => {
      const form = new FormData();
      form.set('file', documentFile);
      form.set('title', documentTitle.trim());
      form.set('category', documentCategory.trim());
      const created = await aiRequest<KnowledgeDocument>('api/v1/knowledge/documents', { method: 'POST', body: form });
      setDocuments((current) => [created, ...current]);
      setDocumentTitle('');
      setDocumentCategory('');
      setDocumentFile(null);
      if (documentInput.current) documentInput.current.value = '';
    }, 'Knowledge document indexed.');
  }

  async function searchKnowledge(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!knowledgeQuery.trim() || !knowledgeConsent) return;
    setCitations([]);
    await run(async () => {
      const query = new URLSearchParams({ query: knowledgeQuery.trim(), externalProcessingConsent: 'true' });
      const result = await aiRequest<{ sources: Citation[] }>(`api/v1/knowledge/search?${query}`);
      setCitations(result.sources);
    });
  }

  async function generateAnalytics(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!analyticsQuestion.trim()) return;
    setAnalyticsResult('');
    await run(async () => {
      const result = await aiRequest<AnalyticsReport>('api/v1/analytics/report', jsonBody({ question: analyticsQuestion.trim() }));
      setOverview(result.data);
      setAnalyticsResult(result.report);
    });
  }

  return (
    <div className="dash-content ai-workspace">
      <div className="page-heading">
        <div className="welcome-date">AI-ASSISTED CARE · PORT 8086</div>
        <h1>AI workspace</h1>
        <p>Use consent-aware tools backed by the hospital AI Service.</p>
      </div>
      <div className="ai-safety-note"><ShieldCheck size={17} /><span>AI output is informational and requires clinical judgment. It is not a diagnosis or a substitute for professional care.</span></div>
      <div className="ai-tabs" role="tablist">
        {tabs.map(({ id, label, icon: Icon }) => (
          <button key={id} role="tab" aria-selected={activeTab === id} className={activeTab === id ? 'ai-tab ai-tab-active' : 'ai-tab'} onClick={() => setActiveTab(id)}>
            <Icon size={16} />{label}
          </button>
        ))}
      </div>
      {error && <div className="care-api-error" role="alert">{error}<button onClick={() => setError('')}>Dismiss</button></div>}
      {notice && <div className="ai-notice" role="status">{notice}</div>}

      {activeTab === 'assistant' && (
        <div className="ai-content-grid">
          <section className="panel ai-conversations">
            <div className="panel-heading"><div><h2>Conversations</h2><p>Your private assistant history</p></div><button className="quiet-button" onClick={() => { setConversationId(''); setMessages([]); }}><Sparkles size={14} /> New chat</button></div>
            <div className="ai-conversation-list">
              {conversations.map((conversation) => <button key={conversation.id} className={conversationId === conversation.id ? 'ai-conversation ai-conversation-active' : 'ai-conversation'} onClick={() => { setConversationId(conversation.id); void run(() => loadMessages(conversation.id)); }}>{dateLabel(conversation.updatedAt)}</button>)}
              {!conversations.length && <div className="ai-empty">Start a conversation. Your messages are saved to your account.</div>}
            </div>
          </section>
          <section className="panel ai-chat-panel">
            <div className="panel-heading"><div><h2><MessageCircle size={16} /> Care assistant</h2><p>Questions are answered using the approved knowledge base when available.</p></div><button className="quiet-button" onClick={() => void run(loadConversations)} aria-label="Refresh conversations"><RefreshCw size={15} /></button></div>
            <div className="ai-message-list">
              {messages.map((message) => <article className={`ai-message ${message.role === 'USER' ? 'ai-message-user' : ''}`} key={message.id}><small>{message.role === 'USER' ? 'You' : 'AI assistant'} · {dateLabel(message.createdAt)}</small><p>{message.content}</p>{message.citations?.length > 0 && <div className="ai-citations">{message.citations.map((citation) => <span key={citation.documentId}>{citation.title} · {citation.category}</span>)}</div>}</article>)}
              {!messages.length && <div className="ai-empty">Ask a general health-information question to begin.</div>}
            </div>
            <form className="ai-chat-form" onSubmit={sendMessage}>
              <label className="ai-consent"><input type="checkbox" checked={chatConsent} onChange={(event) => setChatConsent(event.target.checked)} /> I consent to sending this message to the configured AI provider for processing.</label>
              <div className="ai-send-row"><textarea value={chatText} onChange={(event) => setChatText(event.target.value)} maxLength={4000} placeholder="Write a question..." required /><button className="button button-primary" disabled={busy || !chatConsent || !chatText.trim()}><Send size={15} /> Send</button></div>
            </form>
          </section>
          <section className="panel ai-tool-card">
            <div className="panel-heading"><div><h2>Appointment or prescription explanation</h2><p>Enter a record UUID available to your account.</p></div></div>
            <form className="ai-form" onSubmit={sendAssistantTool}>
              <label>Record type<select value={toolMode} onChange={(event) => setToolMode(event.target.value as 'appointments' | 'prescriptions')}><option value="appointments">Appointment guidance</option><option value="prescriptions">Prescription explanation</option></select></label>
              <label>Record ID<input value={toolId} onChange={(event) => setToolId(event.target.value)} placeholder="UUID" required /></label>
              <label className="ai-consent"><input type="checkbox" checked={toolConsent} onChange={(event) => setToolConsent(event.target.checked)} /> I consent to external AI processing.</label>
              <button className="button button-secondary" disabled={busy || !toolConsent}>Generate explanation</button>
            </form>
            {toolResult && <div className="ai-generated-text">{toolResult}</div>}
          </section>
          {isDoctor && <section className="panel ai-tool-card">
            <div className="panel-heading"><div><h2>Patient history summary</h2><p>Only summarize records after confirming patient consent.</p></div></div>
            <form className="ai-form" onSubmit={sendHistorySummary}>
              <label>Patient profile ID<input value={historyPatientId} onChange={(event) => setHistoryPatientId(event.target.value)} placeholder="UUID" required /></label>
              <label className="ai-consent"><input type="checkbox" checked={historyConsent} onChange={(event) => setHistoryConsent(event.target.checked)} /> I confirm patient consent for this summary and external AI processing.</label>
              <button className="button button-secondary" disabled={busy || !historyConsent}>Create summary</button>
            </form>
            {historyResult && <div className="ai-generated-text">{historyResult}</div>}
          </section>}
        </div>
      )}

      {activeTab === 'reports' && (
        <div className="ai-workspace-grid">
          {isPatient && <section className="panel ai-tool-card">
            <div className="panel-heading"><div><h2>Upload a medical report</h2><p>PDF, DOC, DOCX, or plain text · up to 10 MB</p></div><Upload size={17} /></div>
            <form className="ai-form" onSubmit={uploadReport}>
              <label>Choose report<input ref={uploadInput} type="file" accept=".pdf,.doc,.docx,.txt,application/pdf,text/plain" onChange={(event) => setUploadFile(event.target.files?.[0] || null)} required /></label>
              <label className="ai-consent"><input type="checkbox" checked={uploadConsent} onChange={(event) => setUploadConsent(event.target.checked)} /> I consent to external AI processing to generate a report summary.</label>
              <button className="button button-primary" disabled={busy || !uploadFile}>Upload report</button>
            </form>
          </section>}
          {(isDoctor || isAdmin) && <div className="ai-section-toolbar"><p>Reports available to your account, ordered for processing and review.</p><button className="button button-secondary" onClick={() => void run(loadReports)} disabled={busy}><RefreshCw size={15} /> Refresh queue</button></div>}
          <section className="ai-report-list">
            {reports.map((report) => <article className="panel ai-report-card" key={report.id}>
              <div className="ai-report-header"><div><h2>{report.fileName}</h2><small>Uploaded {dateLabel(report.createdAt)} · Patient {report.patientId}</small></div><span className="status-pill status-upcoming">{report.status.replaceAll('_', ' ')}</span></div>
              {report.summary && <div className="ai-summary"><b>Summary</b><p>{report.summary.overview}</p>{report.summary.keyFindings?.length > 0 && <p><strong>Key findings:</strong> {report.summary.keyFindings.join('; ')}</p>}{report.summary.abnormalFindings?.length > 0 && <p><strong>Abnormal findings:</strong> {report.summary.abnormalFindings.join('; ')}</p>}{report.summary.followUpItems?.length > 0 && <p><strong>Follow-up:</strong> {report.summary.followUpItems.join('; ')}</p>}<small>{report.summary.limitations}</small></div>}
              {isPatient && <p className="ai-report-note">{report.reviewNote || (report.status === 'PENDING_SUMMARY' ? report.externalProcessingConsent ? 'Waiting for summary processing.' : 'A summary is unavailable until you consent to external AI processing.' : 'Your report status is shown here.')}</p>}
              {(isDoctor || isAdmin) && <div className="ai-report-actions">
                {(report.status === 'PENDING_SUMMARY' || report.status === 'FAILED') && (report.externalProcessingConsent
                  ? <button className="button button-secondary" onClick={() => void summarizeReport(report.id)} disabled={busy}>Generate summary</button>
                  : <span className="ai-report-note">Patient consent for external AI processing is required before summarizing.</span>)}
                {report.status === 'PENDING_REVIEW' && <><input className="ai-review-note" value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} maxLength={2000} placeholder="Optional review note" /><button className="button button-primary" onClick={() => void reviewReport(report.id, true)} disabled={busy}>Approve</button><button className="button button-secondary" onClick={() => void reviewReport(report.id, false)} disabled={busy}>Reject</button></>}
              </div>}
            </article>)}
            {!reports.length && <div className="panel ai-empty">{isPatient ? 'No reports have been uploaded yet.' : 'No reports are currently awaiting summary or review.'}</div>}
          </section>
        </div>
      )}

      {activeTab === 'knowledge' && (
        <div className="ai-workspace-grid">
          <section className="panel ai-tool-card">
            <div className="panel-heading"><div><h2>Add a knowledge document</h2><p>Index approved clinical reference material.</p></div><Upload size={17} /></div>
            <form className="ai-form" onSubmit={uploadKnowledgeDocument}>
              <label>Document title<input value={documentTitle} onChange={(event) => setDocumentTitle(event.target.value)} maxLength={255} required /></label>
              <label>Category<input value={documentCategory} onChange={(event) => setDocumentCategory(event.target.value)} maxLength={100} required /></label>
              <label>File<input ref={documentInput} type="file" accept=".pdf,.doc,.docx,.txt,application/pdf,text/plain" onChange={(event) => setDocumentFile(event.target.files?.[0] || null)} required /></label>
              <button className="button button-primary" disabled={busy || !documentFile}>Upload and index</button>
            </form>
          </section>
          <section className="panel ai-tool-card">
            <div className="panel-heading"><div><h2>Search knowledge sources</h2><p>Search returns source citations, not medical advice.</p></div><BookOpen size={17} /></div>
            <form className="ai-form" onSubmit={searchKnowledge}>
              <label>Search query<input value={knowledgeQuery} onChange={(event) => setKnowledgeQuery(event.target.value)} required /></label>
              <label className="ai-consent"><input type="checkbox" checked={knowledgeConsent} onChange={(event) => setKnowledgeConsent(event.target.checked)} /> I consent to external AI embedding processing for this query.</label>
              <button className="button button-secondary" disabled={busy || !knowledgeConsent}>Search sources</button>
            </form>
            {citations.map((citation) => <div className="ai-citation-row" key={citation.documentId}><b>{citation.title}</b><small>{citation.category}</small></div>)}
          </section>
          <section className="panel ai-tool-card ai-wide">
            <div className="panel-heading"><div><h2>Active knowledge documents</h2><p>Documents currently available for retrieval augmented responses.</p></div><button className="quiet-button" onClick={() => void run(loadDocuments)}><RefreshCw size={15} /> Refresh</button></div>
            <div className="ai-document-list">{documents.map((document) => <div className="ai-document-row" key={document.id}><BookOpen size={16} /><span><b>{document.title}</b><small>{document.category} · {document.sourceName} · {dateLabel(document.createdAt)}</small></span><span className="status-pill status-completed">{document.status}</span></div>)}{!documents.length && <div className="ai-empty">No active knowledge documents were found.</div>}</div>
          </section>
        </div>
      )}

      {activeTab === 'analytics' && (
        <div className="ai-workspace-grid">
          {overview && <section className="ai-metric-grid ai-wide">
            <Metric label="Pending review" value={overview.reportsPendingReview} />
            <Metric label="Approved reports" value={overview.reportsApproved} />
            <Metric label="Rejected reports" value={overview.reportsRejected} />
            <Metric label="Active knowledge docs" value={overview.activeKnowledgeDocuments} />
            <div className="ai-period">Appointment data from {overview.fromDate} through {overview.toDate}</div>
          </section>}
          <section className="panel ai-tool-card ai-wide">
            <div className="panel-heading"><div><h2>Department appointments</h2><p>Aggregated activity from the configured lookback period.</p></div><button className="quiet-button" onClick={() => void run(loadOverview)}><RefreshCw size={15} /> Refresh</button></div>
            <div className="ai-document-list">{overview?.departmentAppointments.map((item) => <div className="ai-document-row" key={item.departmentId}><BarChart3 size={16} /><span><b>{item.departmentName}</b></span><strong>{item.appointments}</strong></div>)}{overview && !overview.departmentAppointments.length && <div className="ai-empty">No department appointment data is available.</div>}</div>
          </section>
          <section className="panel ai-tool-card ai-wide">
            <div className="panel-heading"><div><h2>Generate an operational summary</h2><p>Use aggregate metrics only. Do not include patient identifiers.</p></div><Sparkles size={17} /></div>
            <form className="ai-form" onSubmit={generateAnalytics}>
              <label>Question<input value={analyticsQuestion} onChange={(event) => setAnalyticsQuestion(event.target.value)} maxLength={500} placeholder="Summarize activity in the reporting period" required /></label>
              <button className="button button-primary" disabled={busy || !analyticsQuestion.trim()}>Generate summary</button>
            </form>
            {analyticsResult && <div className="ai-generated-text">{analyticsResult}</div>}
          </section>
        </div>
      )}
      <div className="ai-footer"><ShieldCheck size={15} /> Only send patient information to external providers when the required consent is confirmed.</div>
    </div>
  );
}

function Metric({ label, value }: { label: string; value: number }) {
  return <section className="panel ai-metric"><small>{label}</small><b>{value}</b></section>;
}
