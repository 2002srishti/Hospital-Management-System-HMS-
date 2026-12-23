'use client';

import { useEffect, useMemo, useState, type FormEvent } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { ArrowLeft, ArrowRight, CalendarClock, Check, Clock3, Mail, Phone, Plus, Search, ShieldCheck, Trash2, UserRound, X } from 'lucide-react';

type StaffType = 'DOCTOR' | 'NURSE' | 'PHARMACIST' | 'LAB_TECHNICIAN';
type Department = { id: string; name: string; active: boolean };
type CareMember = {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  userType: StaffType;
  active: boolean;
  departmentId: string | null;
  departmentName: string | null;
  specialization: string | null;
  experienceYears: number;
  consultationFee: number;
  createdAt: string;
  updatedAt: string;
};
type CareTeamPage = { content: CareMember[]; totalElements: number; totalPages: number; number: number };
type Availability = {
  id: string;
  doctorId: string;
  dayOfWeek: string;
  startTime: string;
  endTime: string;
  slotDurationMinutes: number;
  effectiveFrom: string;
  effectiveTo: string | null;
  active: boolean;
};
type AvailabilityDraft = Availability & { removed: boolean; isNew?: boolean };
type Filters = { query: string; departmentId: string; specialization: string; staffType: string; active: string };
type Editor = 'add' | 'edit' | 'availability' | null;
type MemberDraft = {
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  userType: StaffType;
  departmentId: string;
  specialization: string;
  experienceYears: string;
  consultationFee: string;
};

const staffTypes: { value: StaffType; label: string }[] = [
  { value: 'DOCTOR', label: 'Doctor' },
  { value: 'NURSE', label: 'Nurse' },
  { value: 'PHARMACIST', label: 'Pharmacist' },
  { value: 'LAB_TECHNICIAN', label: 'Lab technician' },
];
const weekDays = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
const emptyFilters: Filters = { query: '', departmentId: '', specialization: '', staffType: '', active: '' };
const emptyDraft = (): MemberDraft => ({
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  userType: 'DOCTOR',
  departmentId: '',
  specialization: '',
  experienceYears: '0',
  consultationFee: '0',
});

async function requestJson<T>(url: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(url, {
    ...init,
    cache: 'no-store',
    headers: { 'content-type': 'application/json', ...init.headers },
  });
  const text = await response.text();
  if (!response.ok) {
    let message = text || `Request failed (${response.status}).`;
    try {
      const body: unknown = JSON.parse(text);
      if (typeof body === 'object' && body !== null && 'message' in body && typeof body.message === 'string') {
        message = body.message;
      } else if (typeof body === 'object' && body !== null && 'detail' in body && typeof body.detail === 'string') {
        message = body.detail;
      }
    } catch {
      message = text || response.statusText || `Request failed (${response.status}).`;
    }
    throw new Error(message);
  }
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}

function buildListUrl(filters: Filters, page: number) {
  const params = new URLSearchParams({ page: String(page), size: '50' });
  if (filters.query.trim()) params.set('q', filters.query.trim());
  if (filters.departmentId) params.set('departmentId', filters.departmentId);
  if (filters.specialization.trim()) params.set('specialization', filters.specialization.trim());
  if (filters.staffType) params.set('staffType', filters.staffType);
  if (filters.active) params.set('active', filters.active);
  return `/api/care-team?${params.toString()}`;
}

function formatStaffType(type: StaffType) {
  return staffTypes.find((item) => item.value === type)?.label || type;
}

function formatDay(day: string) {
  return day.charAt(0) + day.slice(1).toLowerCase();
}

function today() {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export default function CareTeam({ recordId, basePath, settingsPath }: { recordId?: string; basePath: string; settingsPath: string }) {
  const router = useRouter();
  const [members, setMembers] = useState<CareMember[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [totalMembers, setTotalMembers] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [departmentError, setDepartmentError] = useState('');
  const [reloadVersion, setReloadVersion] = useState(0);
  const [filters, setFilters] = useState<Filters>(emptyFilters);
  const [appliedFilters, setAppliedFilters] = useState<Filters>(emptyFilters);
  const [selectedMember, setSelectedMember] = useState<CareMember | null>(null);
  const [availability, setAvailability] = useState<Availability[]>([]);
  const [availabilityError, setAvailabilityError] = useState('');
  const [availabilityLoading, setAvailabilityLoading] = useState(false);
  const [editor, setEditor] = useState<Editor>(null);
  const [draft, setDraft] = useState<MemberDraft>(emptyDraft);
  const [availabilityDraft, setAvailabilityDraft] = useState<AvailabilityDraft[]>([]);
  const [operationError, setOperationError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setLoadError('');
    requestJson<CareTeamPage>(buildListUrl(appliedFilters, page))
      .then((result) => {
        if (cancelled) return;
        setMembers(result.content);
        setTotalMembers(result.totalElements);
        setTotalPages(result.totalPages);
      })
      .catch((error: unknown) => {
        if (!cancelled) setLoadError(error instanceof Error ? error.message : 'Unable to load the care-team directory.');
      })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [appliedFilters, page, reloadVersion]);

  useEffect(() => {
    let cancelled = false;
    setDepartmentError('');
    requestJson<Department[]>('/api/care-team/departments')
      .then((result) => { if (!cancelled) setDepartments(result.filter((department) => department.active)); })
      .catch((error: unknown) => {
        if (!cancelled) setDepartmentError(error instanceof Error ? error.message : 'Unable to load departments.');
      });
    return () => { cancelled = true; };
  }, []);

  useEffect(() => {
    let cancelled = false;
    setSelectedMember(null);
    setAvailability([]);
    setAvailabilityError('');
    if (!recordId) return () => { cancelled = true; };
    setAvailabilityLoading(true);
    requestJson<CareMember>(`/api/care-team/${encodeURIComponent(recordId)}`)
      .then(async (member) => {
        if (cancelled) return;
        setSelectedMember(member);
        if (member.userType === 'DOCTOR') {
          try {
            const result = await requestJson<Availability[]>(`/api/care-team/${encodeURIComponent(member.id)}/availability`);
            if (!cancelled) setAvailability(result);
          } catch (error) {
            if (!cancelled) setAvailabilityError(error instanceof Error ? error.message : 'Unable to load the doctor schedule.');
          }
        }
      })
      .catch((error: unknown) => {
        if (!cancelled) setAvailabilityError(error instanceof Error ? error.message : 'Unable to load this team member.');
      })
      .finally(() => { if (!cancelled) setAvailabilityLoading(false); });
    return () => { cancelled = true; };
  }, [recordId]);

  const specialties = useMemo(
    () => [...new Set(members.map((member) => member.specialization).filter((value): value is string => Boolean(value)))].sort(),
    [members],
  );
  const activeDepartments = departments;
  const activeCount = members.filter((member) => member.active).length;
  const closeDetails = () => router.push(basePath);

  function openEditor(nextEditor: Exclude<Editor, null>, member?: CareMember) {
    setOperationError('');
    if (nextEditor === 'availability' && member) {
      setAvailabilityDraft(availability.map((slot) => ({ ...slot, startTime: slot.startTime.slice(0, 5), endTime: slot.endTime.slice(0, 5), removed: false })));
    } else {
      setDraft(member ? {
        firstName: member.firstName,
        lastName: member.lastName,
        email: member.email,
        phone: member.phone || '',
        userType: member.userType,
        departmentId: member.departmentId || '',
        specialization: member.specialization || '',
        experienceYears: String(member.experienceYears),
        consultationFee: String(member.consultationFee),
      } : emptyDraft());
    }
    setEditor(nextEditor);
  }

  async function saveMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setOperationError('');
    const body = editor === 'add'
      ? {
          ...draft,
          phone: draft.phone || null,
          specialization: draft.specialization || null,
          experienceYears: Number(draft.experienceYears),
          consultationFee: Number(draft.consultationFee),
        }
      : {
          firstName: draft.firstName,
          lastName: draft.lastName,
          phone: draft.phone || null,
          departmentId: draft.departmentId,
          specialization: draft.specialization || null,
          experienceYears: Number(draft.experienceYears),
          consultationFee: Number(draft.consultationFee),
        };
    try {
      if (editor === 'add') {
        await requestJson<CareMember>('/api/care-team', { method: 'POST', body: JSON.stringify(body) });
        setNotice('Team member added.');
      } else if (editor === 'edit' && selectedMember) {
        const updated = await requestJson<CareMember>(`/api/care-team/${encodeURIComponent(selectedMember.id)}`, {
          method: 'PUT',
          body: JSON.stringify(body),
        });
        setSelectedMember(updated);
        setNotice('Team member details saved.');
      }
      setEditor(null);
      setReloadVersion((version) => version + 1);
    } catch (error) {
      setOperationError(error instanceof Error ? error.message : 'Unable to save this team member.');
    } finally {
      setSaving(false);
    }
  }

  async function toggleActive(member: CareMember) {
    setSaving(true);
    setOperationError('');
    try {
      const updated = await requestJson<CareMember>(`/api/care-team/${encodeURIComponent(member.id)}`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !member.active }),
      });
      setSelectedMember(updated);
      setNotice(`Profile ${updated.active ? 'activated' : 'deactivated'}. Any linked sign-in account is managed separately by AuthService.`);
      setReloadVersion((version) => version + 1);
    } catch (error) {
      setOperationError(error instanceof Error ? error.message : 'Unable to update team-member status.');
    } finally {
      setSaving(false);
    }
  }

  async function saveAvailability(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedMember) return;
    setSaving(true);
    setOperationError('');
    try {
      for (const original of availability) {
        const edited = availabilityDraft.find((slot) => slot.id === original.id && !slot.removed);
        if (!edited) {
          await requestJson<void>(`/api/care-team/${encodeURIComponent(selectedMember.id)}/availability/${encodeURIComponent(original.id)}`, { method: 'DELETE' });
        } else {
          await requestJson<Availability>(`/api/care-team/${encodeURIComponent(selectedMember.id)}/availability/${encodeURIComponent(original.id)}`, {
            method: 'PUT',
            body: JSON.stringify(availabilityPayload(edited, selectedMember.id)),
          });
        }
      }
      for (const added of availabilityDraft.filter((slot) => slot.isNew && !slot.removed)) {
        await requestJson<Availability>(`/api/care-team/${encodeURIComponent(selectedMember.id)}/availability`, {
          method: 'POST',
          body: JSON.stringify(availabilityPayload(added, selectedMember.id)),
        });
      }
      const updated = await requestJson<Availability[]>(`/api/care-team/${encodeURIComponent(selectedMember.id)}/availability`);
      setAvailability(updated);
      setEditor(null);
      setNotice('Availability schedule saved.');
    } catch (error) {
      setOperationError(error instanceof Error ? error.message : 'Unable to save the complete schedule.');
      try {
        const current = await requestJson<Availability[]>(`/api/care-team/${encodeURIComponent(selectedMember.id)}/availability`);
        setAvailability(current);
      } catch (refreshError) {
        setAvailabilityError(refreshError instanceof Error ? refreshError.message : 'Could not refresh the schedule after a partial update.');
      }
    } finally {
      setSaving(false);
    }
  }

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPage(0);
    setAppliedFilters({ ...filters });
  }

  function clearFilters() {
    setFilters(emptyFilters);
    setAppliedFilters(emptyFilters);
    setPage(0);
  }

  return (
    <div className="dash-content care-team-page">
      <div className="care-team-heading">
        <div>
          <div className="welcome-date">HOSPITAL WORKSPACE</div>
          <h1>Care team</h1>
          <p>People, specializations and schedules, together.</p>
        </div>
        <button className="button button-primary" onClick={() => openEditor('add')}><Plus size={16} /> Add team member</button>
      </div>
      <div className="demo-banner">Care-team profiles and schedules are managed through the hospital services.</div>
      {loadError && <div className="care-api-error" role="alert">{loadError}<button onClick={() => setReloadVersion((version) => version + 1)}>Retry</button></div>}
      {departmentError && <div className="care-api-error" role="alert">Department list: {departmentError}</div>}

      <section className="care-team-stats" aria-label="Care team summary">
        <div className="care-team-stat"><span>Matching members</span><b>{totalMembers}</b><small>Based on the selected filters</small></div>
        <div className="care-team-stat"><span>Members on this page</span><b>{members.length}</b><small>{loading ? 'Loading directory…' : `${activeCount} active`}</small></div>
        <div className="care-team-stat"><span>Departments</span><b>{departments.length}</b><small>Available for assignment</small></div>
      </section>

      <section className="panel care-team-directory">
        <form className="care-team-filters" onSubmit={applyFilters}>
          <label className="care-filter-field"><span>Search care team</span><div><Search size={15} /><input value={filters.query} onChange={(event) => setFilters({ ...filters, query: event.target.value })} placeholder="Name, email or specialty" /></div></label>
          <label className="care-filter-field"><span>Department</span><select value={filters.departmentId} onChange={(event) => setFilters({ ...filters, departmentId: event.target.value })}><option value="">All departments</option>{departments.map((department) => <option value={department.id} key={department.id}>{department.name}</option>)}</select></label>
          <label className="care-filter-field"><span>Specialization</span><select value={filters.specialization} onChange={(event) => setFilters({ ...filters, specialization: event.target.value })}><option value="">All specializations</option>{specialties.map((specialty) => <option key={specialty}>{specialty}</option>)}</select></label>
          <label className="care-filter-field"><span>Staff type</span><select value={filters.staffType} onChange={(event) => setFilters({ ...filters, staffType: event.target.value })}><option value="">All staff</option>{staffTypes.map((type) => <option key={type.value} value={type.value}>{type.label}</option>)}</select></label>
          <label className="care-filter-field"><span>Status</span><select value={filters.active} onChange={(event) => setFilters({ ...filters, active: event.target.value })}><option value="">All statuses</option><option value="true">Active</option><option value="false">Inactive</option></select></label>
          <button className="button button-primary care-filter-submit" type="submit">Apply filters</button>
          <button className="button button-secondary care-filter-clear" type="button" onClick={clearFilters}>Clear</button>
        </form>

        <div className="care-team-table-heading">
          <div><h2>Care team members</h2><p>{totalMembers} {totalMembers === 1 ? 'member' : 'members'} · Choose a profile to see its details</p></div>
          <span><ShieldCheck size={14} /> Role-protected directory</span>
        </div>
        <div className="care-team-table">
          <div className="care-team-table-head"><span>TEAM MEMBER</span><span>DEPARTMENT</span><span>SPECIALIZATION</span><span>ROLE</span><span>CONSULTATION</span><span>DETAILS</span></div>
          {loading && <div className="care-team-empty">Loading care-team members…</div>}
          {!loading && !loadError && members.map((member, index) => (
            <div className="care-team-row" key={member.id}>
              <div className="care-member-cell"><span className={`care-member-avatar care-avatar-${index % 4}`}>{`${member.firstName[0] || ''}${member.lastName[0] || ''}`.toUpperCase()}</span><span><b>{member.firstName} {member.lastName}</b><small>{member.active ? 'Active' : 'Inactive'} · {member.id.slice(0, 8)}</small></span></div>
              <span className="care-team-cell">{member.departmentName || '—'}</span>
              <span className="care-team-cell">{member.specialization || '—'}</span>
              <span><span className="care-role-pill">{formatStaffType(member.userType)}</span></span>
              <span className="care-team-cell">{member.consultationFee ? `₹${member.consultationFee.toFixed(2)}` : '—'}</span>
              <Link className="care-view-button" href={`${basePath}/${member.id}`}>View</Link>
            </div>
          ))}
          {!loading && !loadError && !members.length && <div className="care-team-empty"><Search size={21} /><b>No matching team members</b><span>Try changing your search or filters.</span></div>}
        </div>
        <div className="care-pagination"><span>Page {totalPages ? page + 1 : 0} of {totalPages}</span><div><button className="button button-secondary" disabled={page <= 0 || loading} onClick={() => setPage((value) => Math.max(0, value - 1))}>Previous</button><button className="button button-secondary" disabled={page + 1 >= totalPages || loading} onClick={() => setPage((value) => value + 1)}>Next</button></div></div>
      </section>

      <div className="care-team-footer"><span><ShieldCheck size={14} /> Access to team records depends on your assigned role.</span><Link href={settingsPath}>Workspace settings <ArrowRight size={13} /></Link></div>
      {notice && <div className="inline-notice" role="status">{notice}<button onClick={() => setNotice('')}>Dismiss</button></div>}

      {recordId && (
        <div className="care-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) closeDetails(); }}>
          <section className="care-modal" role="dialog" aria-modal="true" aria-labelledby="care-modal-title">
            <header className="care-modal-header"><h2 id="care-modal-title">{selectedMember ? 'Record details' : availabilityError ? 'Unable to load record' : 'Loading record…'}</h2><button className="care-modal-close" onClick={closeDetails} aria-label="Close details"><X size={20} /></button></header>
            {selectedMember ? (
              <div className="care-modal-body">
                <div className="care-profile-intro"><span className="care-profile-avatar"><UserRound size={23} /></span><div><h3>{selectedMember.firstName} {selectedMember.lastName}</h3><p>{selectedMember.specialization || 'Care team'} · {formatStaffType(selectedMember.userType)}</p></div><span className={`care-status ${selectedMember.active ? 'is-active' : 'is-inactive'}`}>{selectedMember.active ? 'Active' : 'Inactive'}</span></div>
                <div className="care-profile-fields">
                  <Info label="Record ID" value={selectedMember.id} /><Info label="Department" value={selectedMember.departmentName || 'Not assigned'} />
                  <Info label="Email" value={selectedMember.email} icon={<Mail size={14} />} /><Info label="Phone" value={selectedMember.phone || 'Not provided'} icon={<Phone size={14} />} />
                  <Info label="Staff type" value={formatStaffType(selectedMember.userType)} /><Info label="Specialization" value={selectedMember.specialization || 'Not provided'} />
                  <Info label="Experience" value={`${selectedMember.experienceYears} years`} /><Info label="Consultation fee" value={selectedMember.consultationFee ? `₹${selectedMember.consultationFee.toFixed(2)}` : 'Not applicable'} />
                </div>
                {selectedMember.userType === 'DOCTOR' && <>
                  <div className="care-availability-heading"><div><h3>Availability</h3><p>Weekly schedule</p></div><CalendarClock size={18} /></div>
                  {availabilityLoading ? <p className="care-editor-hint">Loading doctor schedule…</p> : availabilityError ? <div className="care-api-error" role="alert">{availabilityError}</div> : availability.length ? <div className="care-availability-grid">{availability.map((slot) => <div className="care-availability-slot" key={slot.id}><span>{formatDay(slot.dayOfWeek)}</span><b>{slot.startTime.slice(0, 5)} – {slot.endTime.slice(0, 5)}</b><small className="slot-available">Every {formatDay(slot.dayOfWeek)} · {slot.slotDurationMinutes}-minute visits</small></div>)}</div> : <p className="care-editor-hint">No weekly hours are set for this doctor.</p>}
                </>}
                <div className="care-profile-dates"><Info label="Created" value={new Date(selectedMember.createdAt).toLocaleDateString()} /><Info label="Last updated" value={new Date(selectedMember.updatedAt).toLocaleString()} /></div>
                <div className="care-modal-actions">
                  <button className="button button-secondary" onClick={() => openEditor('edit', selectedMember)} disabled={saving}>Edit details</button>
                  <button className="button button-secondary" onClick={() => toggleActive(selectedMember)} disabled={saving}>{selectedMember.active ? 'Deactivate profile' : 'Reactivate profile'}</button>
                  {selectedMember.userType === 'DOCTOR' && <button className="button button-primary" onClick={() => openEditor('availability', selectedMember)} disabled={saving || availabilityLoading || Boolean(availabilityError)}><Clock3 size={15} /> Update availability</button>}
                </div>
                {operationError && <div className="care-api-error" role="alert">{operationError}</div>}
              </div>
            ) : <div className="care-not-found">{availabilityError && <><p>{availabilityError}</p><button className="button button-secondary" onClick={closeDetails}><ArrowLeft size={15} /> Back to care team</button></>}</div>}
          </section>
        </div>
      )}

      {editor && (
        <div className="care-modal-backdrop care-editor-backdrop">
          <section className="care-modal care-editor-modal" role="dialog" aria-modal="true" aria-labelledby="care-editor-title">
            <header className="care-modal-header"><h2 id="care-editor-title">{editor === 'add' ? 'Add team member' : editor === 'edit' ? 'Edit team member' : 'Update availability'}</h2><button className="care-modal-close" onClick={() => setEditor(null)} aria-label="Close form"><X size={20} /></button></header>
            {editor === 'availability' ? (
              <form className="care-editor-form" onSubmit={saveAvailability}>
                <p className="care-editor-hint">Update this doctor’s weekly availability. Each saved window is stored by Appointment Service.</p>
                <div className="availability-editor">
                  {availabilityDraft.map((slot, index) => <div className={`availability-editor-row ${slot.removed ? 'availability-removed' : ''}`} key={slot.id || `new-${index}`}>
                    <select aria-label="Day of week" value={slot.dayOfWeek} disabled={slot.removed} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, dayOfWeek: event.target.value } : item))}>{weekDays.map((day) => <option key={day} value={day}>{formatDay(day)}</option>)}</select>
                    <input aria-label="Start time" type="time" required value={slot.startTime} disabled={slot.removed} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, startTime: event.target.value } : item))} />
                    <span>to</span>
                    <input aria-label="End time" type="time" required value={slot.endTime} disabled={slot.removed} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, endTime: event.target.value } : item))} />
                    <button className="availability-remove" type="button" aria-label={slot.removed ? 'Restore availability window' : 'Remove availability window'} onClick={() => setAvailabilityDraft((current) => slot.isNew ? current.filter((_, itemIndex) => itemIndex !== index) : current.map((item, itemIndex) => itemIndex === index ? { ...item, removed: !item.removed } : item))}>{slot.removed ? 'Undo' : <Trash2 size={15} />}</button>
                  </div>)}
                </div>
                <button className="button button-secondary availability-add" type="button" onClick={() => setAvailabilityDraft((current) => [...current, { id: crypto.randomUUID(), doctorId: selectedMember?.id || '', dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '17:00', slotDurationMinutes: 30, effectiveFrom: today(), effectiveTo: null, active: true, removed: false, isNew: true }])}><Plus size={14} /> Add time window</button>
                {operationError && <div className="care-api-error" role="alert">{operationError}</div>}
                <div className="care-editor-actions"><button className="button button-secondary" type="button" onClick={() => setEditor(null)} disabled={saving}>Cancel</button><button className="button button-primary" type="submit" disabled={saving}><Check size={15} /> {saving ? 'Saving…' : 'Save schedule'}</button></div>
              </form>
            ) : (
              <form className="care-editor-form" onSubmit={saveMember}>
                <div className="care-form-two-col"><label>First name<input required maxLength={80} value={draft.firstName} onChange={(event) => setDraft({ ...draft, firstName: event.target.value })} /></label><label>Last name<input required maxLength={80} value={draft.lastName} onChange={(event) => setDraft({ ...draft, lastName: event.target.value })} /></label></div>
                <div className="care-form-two-col"><label>Email<input type="email" required maxLength={254} disabled={editor === 'edit'} value={draft.email} onChange={(event) => setDraft({ ...draft, email: event.target.value })} /></label><label>Phone<input maxLength={32} value={draft.phone} onChange={(event) => setDraft({ ...draft, phone: event.target.value })} /></label></div>
                <div className="care-form-two-col"><label>Staff type<select value={draft.userType} disabled={editor === 'edit'} onChange={(event) => setDraft({ ...draft, userType: event.target.value as StaffType })}>{staffTypes.map((type) => <option key={type.value} value={type.value}>{type.label}</option>)}</select></label><label>Department<select required value={draft.departmentId} onChange={(event) => setDraft({ ...draft, departmentId: event.target.value })}><option value="">Select department</option>{activeDepartments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></label></div>
                <div className="care-form-three-col"><label>Specialization<input maxLength={120} value={draft.specialization} onChange={(event) => setDraft({ ...draft, specialization: event.target.value })} /></label><label>Experience (years)<input type="number" min="0" max="80" step="1" required value={draft.experienceYears} onChange={(event) => setDraft({ ...draft, experienceYears: event.target.value })} /></label><label>Consultation fee<input type="number" min="0" step="0.01" required value={draft.consultationFee} onChange={(event) => setDraft({ ...draft, consultationFee: event.target.value })} /></label></div>
                {editor === 'add' && <p className="care-editor-hint">This creates a profile in UserService. It does not create a Keycloak login account.</p>}
                {operationError && <div className="care-api-error" role="alert">{operationError}</div>}
                <div className="care-editor-actions"><button className="button button-secondary" type="button" onClick={() => setEditor(null)} disabled={saving}>Cancel</button><button className="button button-primary" type="submit" disabled={saving || !departments.length}><Check size={15} /> {saving ? 'Saving…' : editor === 'add' ? 'Add member' : 'Save details'}</button></div>
              </form>
            )}
          </section>
        </div>
      )}
    </div>
  );
}

function availabilityPayload(slot: AvailabilityDraft, doctorId: string) {
  return {
    doctorId,
    dayOfWeek: slot.dayOfWeek,
    startTime: slot.startTime,
    endTime: slot.endTime,
    slotDurationMinutes: slot.slotDurationMinutes,
    effectiveFrom: slot.effectiveFrom || today(),
    effectiveTo: slot.effectiveTo,
  };
}

function Info({ label, value, icon }: { label: string; value: string; icon?: React.ReactNode }) {
  return <div className="care-info-field"><small>{label}</small><b>{icon}{value}</b></div>;
}
