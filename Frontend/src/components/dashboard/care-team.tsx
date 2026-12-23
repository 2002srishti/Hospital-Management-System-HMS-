'use client';

import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { ArrowLeft, ArrowRight, CalendarClock, Check, Clock3, Mail, Phone, Plus, Search, ShieldCheck, UserRound, X } from 'lucide-react';

type StaffType = 'Doctor' | 'Nurse' | 'Pharmacist' | 'Technician';
type DayAvailability = { day: string; start: string; end: string; available: boolean };
type CareMember = {
  id: string;
  name: string;
  email: string;
  phone: string;
  staffType: StaffType;
  department: string;
  specialty: string;
  experience: number;
  fee: number;
  active: boolean;
  createdAt: string;
  availability: DayAvailability[];
};
type Filters = { query: string; department: string; specialty: string; staffType: string };
type Editor = 'add' | 'edit' | 'availability' | null;
type MemberDraft = {
  name: string;
  email: string;
  phone: string;
  staffType: StaffType;
  department: string;
  specialty: string;
  experience: string;
  fee: string;
};

const days = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];
const storageKey = 'hms-care-team-preview-v1';
const defaultAvailability = (): DayAvailability[] => days.map((day, index) => ({
  day,
  start: '09:00',
  end: '17:00',
  available: index < 5,
}));
const sampleMembers: CareMember[] = [
  {
    id: 'DR-301',
    name: 'Dr. Ananya Shah',
    email: 'ananya.shah@chikitsaspace.health',
    phone: '+91 98765 43210',
    staffType: 'Doctor',
    department: 'Cardiology',
    specialty: 'Cardiology',
    experience: 12,
    fee: 850,
    active: true,
    createdAt: '2024-02-14',
    availability: defaultAvailability(),
  },
  {
    id: 'DR-302',
    name: 'Dr. Omar Khan',
    email: 'omar.khan@chikitsaspace.health',
    phone: '+91 98765 12345',
    staffType: 'Doctor',
    department: 'Neurology',
    specialty: 'Neurology',
    experience: 9,
    fee: 750,
    active: true,
    createdAt: '2023-08-03',
    availability: defaultAvailability().map((slot, index) => ({ ...slot, available: index === 1 || index === 3 || index === 4 })),
  },
  {
    id: 'DR-303',
    name: 'Dr. Priya Nair',
    email: 'priya.nair@chikitsaspace.health',
    phone: '+91 98765 67890',
    staffType: 'Doctor',
    department: 'Family medicine',
    specialty: 'Primary care',
    experience: 7,
    fee: 600,
    active: true,
    createdAt: '2025-01-19',
    availability: defaultAvailability(),
  },
  {
    id: 'ST-204',
    name: 'Riley Chen',
    email: 'riley.chen@chikitsaspace.health',
    phone: '+91 98765 24680',
    staffType: 'Pharmacist',
    department: 'Pharmacy',
    specialty: 'Clinical pharmacy',
    experience: 5,
    fee: 0,
    active: false,
    createdAt: '2024-11-06',
    availability: defaultAvailability().map((slot, index) => ({ ...slot, available: index < 5 })),
  },
];

const emptyDraft = (): MemberDraft => ({
  name: '',
  email: '',
  phone: '',
  staffType: 'Doctor',
  department: '',
  specialty: '',
  experience: '0',
  fee: '0',
});

export default function CareTeam({ recordId, basePath, settingsPath }: { recordId?: string; basePath: string; settingsPath: string }) {
  const router = useRouter();
  const [members, setMembers] = useState(sampleMembers);
  const [loaded, setLoaded] = useState(false);
  const [notice, setNotice] = useState('');
  const [editor, setEditor] = useState<Editor>(null);
  const [draft, setDraft] = useState<MemberDraft>(emptyDraft);
  const [availabilityDraft, setAvailabilityDraft] = useState<DayAvailability[]>(defaultAvailability);
  const [filters, setFilters] = useState<Filters>({ query: '', department: '', specialty: '', staffType: '' });
  const [appliedFilters, setAppliedFilters] = useState<Filters>({ query: '', department: '', specialty: '', staffType: '' });

  useEffect(() => {
    try {
      const saved = window.sessionStorage.getItem(storageKey);
      if (saved) {
        const parsed: unknown = JSON.parse(saved);
        if (Array.isArray(parsed) && parsed.every(isCareMember)) setMembers(parsed);
        else if (parsed !== null) throw new Error('Stored care-team preview has an unexpected format.');
      }
    } catch (error) {
      console.error('Unable to load care-team preview data from this browser session.', error);
      setNotice('Saved preview changes could not be loaded. The sample team is shown instead.');
    } finally {
      setLoaded(true);
    }
  }, []);

  useEffect(() => {
    if (!loaded) return;
    try {
      window.sessionStorage.setItem(storageKey, JSON.stringify(members));
    } catch (error) {
      console.error('Unable to save care-team preview data to this browser session.', error);
      setNotice('Changes are visible now but could not be saved in this browser session.');
    }
  }, [loaded, members]);

  const visibleMembers = useMemo(() => members.filter((member) => {
    const text = `${member.name} ${member.email} ${member.phone} ${member.department} ${member.specialty} ${member.staffType}`.toLowerCase();
    return (!appliedFilters.query || text.includes(appliedFilters.query.toLowerCase()))
      && (!appliedFilters.department || member.department === appliedFilters.department)
      && (!appliedFilters.specialty || member.specialty === appliedFilters.specialty)
      && (!appliedFilters.staffType || member.staffType === appliedFilters.staffType);
  }), [members, appliedFilters]);
  const selectedMember = recordId ? members.find((member) => member.id === recordId) : undefined;
  const activeCount = members.filter((member) => member.active).length;
  const availableCount = members.filter((member) => member.active && member.availability.some((slot) => slot.available)).length;
  const departments = [...new Set(members.map((member) => member.department).filter(Boolean))].sort();
  const specialties = [...new Set(members.map((member) => member.specialty).filter(Boolean))].sort();

  function openEditor(nextEditor: Exclude<Editor, null>, member?: CareMember) {
    if (nextEditor === 'availability' && member) {
      setAvailabilityDraft(member.availability.map((slot) => ({ ...slot })));
    } else {
      setDraft(member ? {
        name: member.name,
        email: member.email,
        phone: member.phone,
        staffType: member.staffType,
        department: member.department,
        specialty: member.specialty,
        experience: String(member.experience),
        fee: String(member.fee),
      } : emptyDraft());
    }
    setEditor(nextEditor);
  }

  function saveMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (editor === 'add') {
      const newMember: CareMember = {
        ...draft,
        id: `ST-${Date.now()}`,
        experience: Number(draft.experience),
        fee: Number(draft.fee),
        active: true,
        createdAt: new Date().toISOString().slice(0, 10),
        availability: defaultAvailability(),
      };
      setMembers((current) => [...current, newMember]);
      setNotice('Team member added to this browser-session preview. It has not been saved to the hospital directory.');
    } else if (selectedMember) {
      setMembers((current) => current.map((member) => member.id === selectedMember.id
        ? { ...member, ...draft, experience: Number(draft.experience), fee: Number(draft.fee) }
        : member));
      setNotice('Profile updated in this browser-session preview only.');
    }
    setEditor(null);
  }

  function saveAvailability(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedMember) return;
    setMembers((current) => current.map((member) => member.id === selectedMember.id
      ? { ...member, availability: availabilityDraft.map((slot) => ({ ...slot })) }
      : member));
    setNotice('Availability updated in this browser-session preview only.');
    setEditor(null);
  }

  function toggleActive(member: CareMember) {
    setMembers((current) => current.map((item) => item.id === member.id ? { ...item, active: !item.active } : item));
    setNotice(`${member.name} was ${member.active ? 'deactivated' : 'activated'} in this browser-session preview only.`);
  }

  function clearFilters() {
    const empty = { query: '', department: '', specialty: '', staffType: '' };
    setFilters(empty);
    setAppliedFilters(empty);
  }

  const closeDetails = () => router.push(basePath);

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
      <div className="demo-banner">Sample directory for demonstration. Profile, status and schedule changes are kept in this browser session only; they do not update hospital records.</div>

      <section className="care-team-stats" aria-label="Care team summary">
        <div className="care-team-stat"><span>Team members</span><b>{members.length}</b><small>Across {departments.length} departments</small></div>
        <div className="care-team-stat"><span>Active members</span><b>{activeCount}</b><small>Available for patient care</small></div>
        <div className="care-team-stat"><span>With availability</span><b>{availableCount}</b><small>Schedule set for this week</small></div>
      </section>

      <section className="panel care-team-directory">
        <form className="care-team-filters" onSubmit={(event) => { event.preventDefault(); setAppliedFilters(filters); }}>
          <label className="care-filter-field"><span>Search care team</span><div><Search size={15} /><input value={filters.query} onChange={(event) => setFilters({ ...filters, query: event.target.value })} placeholder="Name, email or phone" /></div></label>
          <label className="care-filter-field"><span>Department</span><select value={filters.department} onChange={(event) => setFilters({ ...filters, department: event.target.value })}><option value="">All departments</option>{departments.map((department) => <option key={department}>{department}</option>)}</select></label>
          <label className="care-filter-field"><span>Specialization</span><select value={filters.specialty} onChange={(event) => setFilters({ ...filters, specialty: event.target.value })}><option value="">All specializations</option>{specialties.map((specialty) => <option key={specialty}>{specialty}</option>)}</select></label>
          <label className="care-filter-field"><span>Staff type</span><select value={filters.staffType} onChange={(event) => setFilters({ ...filters, staffType: event.target.value })}><option value="">All staff</option>{(['Doctor', 'Nurse', 'Pharmacist', 'Technician'] as StaffType[]).map((type) => <option key={type}>{type}</option>)}</select></label>
          <button className="button button-primary care-filter-submit" type="submit">Apply filters</button>
          <button className="button button-secondary care-filter-clear" type="button" onClick={clearFilters}>Clear</button>
        </form>

        <div className="care-team-table-heading">
          <div><h2>Care team members</h2><p>{visibleMembers.length} {visibleMembers.length === 1 ? 'member' : 'members'} · Choose a profile to see its details</p></div>
          <span><ShieldCheck size={14} /> Role-protected directory</span>
        </div>
        <div className="care-team-table">
          <div className="care-team-table-head"><span>TEAM MEMBER</span><span>DEPARTMENT</span><span>SPECIALIZATION</span><span>ROLE</span><span>CONSULTATION</span><span>DETAILS</span></div>
          {visibleMembers.map((member, index) => (
            <div className="care-team-row" key={member.id}>
              <div className="care-member-cell"><span className={`care-member-avatar care-avatar-${index % 4}`}>{member.name.split(/\s+/).filter((part) => !['Dr.', 'Dr'].includes(part)).slice(0, 2).map((part) => part[0]).join('').toUpperCase()}</span><span><b>{member.name}</b><small>{member.active ? 'Active' : 'Inactive'} · {member.id}</small></span></div>
              <span className="care-team-cell">{member.department || '—'}</span>
              <span className="care-team-cell">{member.specialty || '—'}</span>
              <span><span className="care-role-pill">{member.staffType}</span></span>
              <span className="care-team-cell">{member.fee ? `₹${member.fee.toFixed(2)}` : '—'}</span>
              <Link className="care-view-button" href={`${basePath}/${member.id}`}>View</Link>
            </div>
          ))}
          {!visibleMembers.length && <div className="care-team-empty"><Search size={21} /><b>No matching team members</b><span>Try changing your search or filters.</span></div>}
        </div>
      </section>

      <div className="care-team-footer"><span><ShieldCheck size={14} /> Access to team records depends on your assigned role.</span><Link href={settingsPath}>Workspace settings <ArrowRight size={13} /></Link></div>
      {notice && <div className="inline-notice" role="status">{notice}<button onClick={() => setNotice('')}>Dismiss</button></div>}

      {recordId && loaded && (
        <div className="care-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) closeDetails(); }}>
          <section className="care-modal" role="dialog" aria-modal="true" aria-labelledby="care-modal-title">
            <header className="care-modal-header"><h2 id="care-modal-title">{selectedMember ? 'Record details' : 'Team member not found'}</h2><button className="care-modal-close" onClick={closeDetails} aria-label="Close details"><X size={20} /></button></header>
            {selectedMember ? (
              <div className="care-modal-body">
                <div className="care-profile-intro"><span className="care-profile-avatar"><UserRound size={23} /></span><div><h3>{selectedMember.name}</h3><p>{selectedMember.specialty} · {selectedMember.staffType}</p></div><span className={`care-status ${selectedMember.active ? 'is-active' : 'is-inactive'}`}>{selectedMember.active ? 'Active' : 'Inactive'}</span></div>
                <div className="care-profile-fields">
                  <Info label="Record ID" value={selectedMember.id} /><Info label="Department" value={selectedMember.department || 'Not assigned'} />
                  <Info label="Email" value={selectedMember.email} icon={<Mail size={14} />} /><Info label="Phone" value={selectedMember.phone || 'Not provided'} icon={<Phone size={14} />} />
                  <Info label="Staff type" value={selectedMember.staffType} /><Info label="Specialization" value={selectedMember.specialty || 'Not provided'} />
                  <Info label="Experience" value={`${selectedMember.experience} years`} /><Info label="Consultation fee" value={selectedMember.fee ? `₹${selectedMember.fee.toFixed(2)}` : 'Not applicable'} />
                </div>
                <div className="care-availability-heading"><div><h3>Availability</h3><p>Weekly schedule</p></div><CalendarClock size={18} /></div>
                <div className="care-availability-grid">{selectedMember.availability.map((slot) => <div className="care-availability-slot" key={slot.day}><span>{slot.day}</span><b>{slot.start} – {slot.end}</b><small className={slot.available ? 'slot-available' : ''}>{slot.available ? 'Available' : 'Unavailable'}</small></div>)}</div>
                <div className="care-profile-dates"><Info label="Created" value={selectedMember.createdAt} /><Info label="Last updated" value="This browser session" /></div>
                <div className="care-modal-actions">
                  <button className="button button-secondary" onClick={() => openEditor('edit', selectedMember)}>Edit details</button>
                  <button className="button button-secondary" onClick={() => toggleActive(selectedMember)}>{selectedMember.active ? 'Deactivate' : 'Activate'}</button>
                  <button className="button button-primary" onClick={() => openEditor('availability', selectedMember)}><Clock3 size={15} /> Update availability</button>
                </div>
                {notice && <div className="inline-notice" role="status">{notice}<button onClick={() => setNotice('')}>Dismiss</button></div>}
              </div>
            ) : <div className="care-not-found"><p>This sample profile is not in the current browser session.</p><button className="button button-secondary" onClick={closeDetails}><ArrowLeft size={15} /> Back to care team</button></div>}
          </section>
        </div>
      )}

      {editor && (
        <div className="care-modal-backdrop care-editor-backdrop">
          <section className="care-modal care-editor-modal" role="dialog" aria-modal="true" aria-labelledby="care-editor-title">
            <header className="care-modal-header"><h2 id="care-editor-title">{editor === 'add' ? 'Add team member' : editor === 'edit' ? 'Edit team member' : 'Update availability'}</h2><button className="care-modal-close" onClick={() => setEditor(null)} aria-label="Close form"><X size={20} /></button></header>
            {editor === 'availability' ? (
              <form className="care-editor-form" onSubmit={saveAvailability}>
                <p className="care-editor-hint">Set the weekly hours for {selectedMember?.name}. Changes are only saved in this browser session.</p>
                <div className="availability-editor">{availabilityDraft.map((slot, index) => <div className="availability-editor-row" key={slot.day}><label><input type="checkbox" checked={slot.available} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, available: event.target.checked } : item))} />{slot.day}</label><input aria-label={`${slot.day} start time`} type="time" value={slot.start} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, start: event.target.value } : item))} /><span>to</span><input aria-label={`${slot.day} end time`} type="time" value={slot.end} onChange={(event) => setAvailabilityDraft((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, end: event.target.value } : item))} /></div>)}</div>
                <div className="care-editor-actions"><button className="button button-secondary" type="button" onClick={() => setEditor(null)}>Cancel</button><button className="button button-primary" type="submit"><Check size={15} /> Save schedule</button></div>
              </form>
            ) : (
              <form className="care-editor-form" onSubmit={saveMember}>
                <p className="care-editor-hint">This form updates the browser-session preview only.</p>
                <label>Full name<input required value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} placeholder="e.g. Dr. Ananya Shah" /></label>
                <div className="care-form-two-col"><label>Email<input type="email" required value={draft.email} onChange={(event) => setDraft({ ...draft, email: event.target.value })} /></label><label>Phone<input value={draft.phone} onChange={(event) => setDraft({ ...draft, phone: event.target.value })} /></label></div>
                <div className="care-form-two-col"><label>Staff type<select value={draft.staffType} onChange={(event) => setDraft({ ...draft, staffType: event.target.value as StaffType })}>{(['Doctor', 'Nurse', 'Pharmacist', 'Technician'] as StaffType[]).map((type) => <option key={type}>{type}</option>)}</select></label><label>Department<input required value={draft.department} onChange={(event) => setDraft({ ...draft, department: event.target.value })} placeholder="e.g. Cardiology" /></label></div>
                <div className="care-form-three-col"><label>Specialization<input value={draft.specialty} onChange={(event) => setDraft({ ...draft, specialty: event.target.value })} /></label><label>Experience (years)<input type="number" min="0" value={draft.experience} onChange={(event) => setDraft({ ...draft, experience: event.target.value })} /></label><label>Consultation fee<input type="number" min="0" value={draft.fee} onChange={(event) => setDraft({ ...draft, fee: event.target.value })} /></label></div>
                <div className="care-editor-actions"><button className="button button-secondary" type="button" onClick={() => setEditor(null)}>Cancel</button><button className="button button-primary" type="submit"><Check size={15} /> {editor === 'add' ? 'Add member' : 'Save details'}</button></div>
              </form>
            )}
          </section>
        </div>
      )}
    </div>
  );
}

function Info({ label, value, icon }: { label: string; value: string; icon?: ReactNode }) {
  return <div className="care-info-field"><small>{label}</small><b>{icon}{value}</b></div>;
}

function isCareMember(value: unknown): value is CareMember {
  if (typeof value !== 'object' || value === null) return false;
  const member = value as Record<string, unknown>;
  return typeof member.id === 'string'
    && typeof member.name === 'string'
    && typeof member.email === 'string'
    && typeof member.phone === 'string'
    && typeof member.department === 'string'
    && typeof member.specialty === 'string'
    && typeof member.experience === 'number'
    && typeof member.fee === 'number'
    && typeof member.active === 'boolean'
    && typeof member.createdAt === 'string'
    && ['Doctor', 'Nurse', 'Pharmacist', 'Technician'].includes(String(member.staffType))
    && Array.isArray(member.availability)
    && member.availability.every((slot: unknown) => {
      if (typeof slot !== 'object' || slot === null) return false;
      const schedule = slot as Record<string, unknown>;
      return typeof schedule.day === 'string'
        && typeof schedule.start === 'string'
        && typeof schedule.end === 'string'
        && typeof schedule.available === 'boolean';
    });
}
