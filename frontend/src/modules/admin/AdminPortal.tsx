import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Legend } from 'recharts';
import {
  BarChart3, Bell, Building, Building2, Clock, FileText, GraduationCap,
  HeartHandshake, LayoutDashboard, ShieldCheck, Upload, Users, Utensils,
} from 'lucide-react';
import { api, getErrorMessage } from '../../services/api';
import type { OrganisationProfile, PagedResponse } from '../../types';
import { PortalLayout, NavItem } from '../../layouts/PortalLayout';
import {
  ErrorBanner, LoadingSkeleton, StatCard, StatusBadge, SuccessBanner,
} from '../../components/ui';
import { NotificationsPanel } from '../notifications/NotificationsPanel';
import { WeeklySurplusReport } from '../../components/WeeklySurplusReport';

const NAV: NavItem[] = [
  { id: 'overview', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" /> },
  { id: 'colleges', label: 'Colleges', icon: <GraduationCap className="h-4 w-4" /> },
  { id: 'hostels', label: 'Hostels', icon: <Building className="h-4 w-4" /> },
  { id: 'canteens', label: 'Canteens', icon: <Utensils className="h-4 w-4" /> },
  { id: 'users', label: 'Users & CSV Import', icon: <Users className="h-4 w-4" /> },
  { id: 'organisations', label: 'Organisations', icon: <Building2 className="h-4 w-4" /> },
  { id: 'schedules', label: 'Meal Configuration', icon: <Clock className="h-4 w-4" /> },
  { id: 'analytics', label: 'Reports & Analytics', icon: <BarChart3 className="h-4 w-4" /> },
  { id: 'audit', label: 'Audit Logs', icon: <FileText className="h-4 w-4" /> },
  { id: 'notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
];

export const AdminPortal: React.FC = () => {
  const qc = useQueryClient();
  const [tab, setTab] = useState('overview');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Forms
  const [collegeCode, setCollegeCode] = useState('');
  const [collegeName, setCollegeName] = useState('');
  const [hostelCode, setHostelCode] = useState('');
  const [hostelName, setHostelName] = useState('');
  const [canteenCode, setCanteenCode] = useState('');
  const [canteenName, setCanteenName] = useState('');

  const { data: dashboard, isLoading } = useQuery({
    queryKey: ['admin-dashboard'],
    queryFn: async () =>
      (await api.get<{ collegesCount: number; hostelsCount: number; studentsCount: number; canteensCount: number; verifiedOrgsCount: number; pendingOrgsCount: number }>('/admin/dashboard')).data,
  });

  const { data: colleges } = useQuery({
    queryKey: ['admin-colleges'],
    queryFn: async () => (await api.get<Array<{ id: number; code: string; name: string; city: string }>>('/admin/colleges')).data,
    enabled: tab === 'colleges',
  });

  const { data: hostels } = useQuery({
    queryKey: ['admin-hostels'],
    queryFn: async () => (await api.get<Array<{ id: number; code: string; name: string; totalCapacity: number }>>('/admin/hostels')).data,
    enabled: tab === 'hostels',
  });

  const { data: canteens } = useQuery({
    queryKey: ['admin-canteens'],
    queryFn: async () => (await api.get<Array<{ id: number; code: string; name: string; capacityPerMeal: number }>>('/admin/canteens')).data,
    enabled: tab === 'canteens',
  });

  const { data: users } = useQuery({
    queryKey: ['admin-users'],
    queryFn: async () =>
      (await api.get<PagedResponse<{ id: number; email: string; fullName: string; roles: string[]; active: boolean }>>('/admin/users?size=50')).data,
    enabled: tab === 'users',
  });

  const { data: orgs } = useQuery({
    queryKey: ['admin-orgs'],
    queryFn: async () => (await api.get<OrganisationProfile[]>('/admin/organisations')).data,
    enabled: tab === 'organisations',
  });

  const { data: schedules } = useQuery({
    queryKey: ['admin-schedules'],
    queryFn: async () =>
      (await api.get<Array<{ id: number; mealTypeCode: string; mealTypeName: string; startTime: string; endTime: string; sameDayCutoffTime: string }>>('/admin/meal-schedules')).data,
    enabled: tab === 'schedules',
  });

  const { data: analytics } = useQuery({
    queryKey: ['admin-analytics'],
    queryFn: async () =>
      (await api.get<{ totalBookings: number; totalActualPrepared: number; totalMealsServed: number; totalPortionsDonated: number; hostelComparison: Array<{ hostelName: string; todayHaving: number; todayNotHaving: number; todayNoResponse: number }> }>('/analytics/admin')).data,
    enabled: tab === 'analytics',
  });

  const { data: auditLogs } = useQuery({
    queryKey: ['admin-audit'],
    queryFn: async () =>
      (await api.get<PagedResponse<{ id: number; actorEmail: string; action: string; entityType: string; details: string; createdAt: string }>>('/admin/audit-logs?size=30')).data,
    enabled: tab === 'audit',
  });

  const createCollege = useMutation({
    mutationFn: () => api.post('/admin/colleges', { code: collegeCode, name: collegeName }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'College created.' });
      setCollegeCode('');
      setCollegeName('');
      qc.invalidateQueries({ queryKey: ['admin-colleges'] });
      qc.invalidateQueries({ queryKey: ['admin-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const createHostel = useMutation({
    mutationFn: () => api.post('/admin/hostels', { code: hostelCode, name: hostelName, totalCapacity: 250 }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Hostel created.' });
      setHostelCode('');
      setHostelName('');
      qc.invalidateQueries({ queryKey: ['admin-hostels'] });
      qc.invalidateQueries({ queryKey: ['admin-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const createCanteen = useMutation({
    mutationFn: () => api.post('/admin/canteens', { code: canteenCode, name: canteenName, capacityPerMeal: 500 }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Canteen created.' });
      setCanteenCode('');
      setCanteenName('');
      qc.invalidateQueries({ queryKey: ['admin-canteens'] });
      qc.invalidateQueries({ queryKey: ['admin-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const verifyOrgMutation = useMutation({
    mutationFn: (vars: { organisationId: number; approve: boolean; reason?: string }) =>
      api.post('/admin/organisations/verify', vars),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Organisation verification updated.' });
      qc.invalidateQueries({ queryKey: ['admin-orgs'] });
      qc.invalidateQueries({ queryKey: ['admin-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const handleCsvUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const form = new FormData();
    form.append('file', file);
    try {
      const res = await api.post<{ importedCount: number; skippedCount: number }>('/admin/students/import', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setFeedback({ type: 'ok', text: `Imported ${res.data.importedCount} students (skipped ${res.data.skippedCount}).` });
      qc.invalidateQueries({ queryKey: ['admin-users'] });
      qc.invalidateQueries({ queryKey: ['admin-dashboard'] });
    } catch (err) {
      setFeedback({ type: 'err', text: getErrorMessage(err) });
    }
  };

  return (
    <PortalLayout portalTitle="Super Admin" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      <div className="mx-auto max-w-6xl space-y-6">
        {feedback && (feedback.type === 'ok' ? <SuccessBanner message={feedback.text} /> : <ErrorBanner message={feedback.text} />)}

        {isLoading ? (
          <LoadingSkeleton rows={4} />
        ) : (
          <>
            {tab === 'overview' && dashboard && (
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                <StatCard title="Colleges" value={dashboard.collegesCount} icon={<GraduationCap className="h-5 w-5" />} />
                <StatCard title="Hostels" value={dashboard.hostelsCount} icon={<Building className="h-5 w-5" />} />
                <StatCard title="Active Students" value={dashboard.studentsCount} icon={<Users className="h-5 w-5" />} />
                <StatCard title="Canteens" value={dashboard.canteensCount} icon={<Utensils className="h-5 w-5" />} />
                <StatCard title="Verified Organisations" value={dashboard.verifiedOrgsCount} icon={<ShieldCheck className="h-5 w-5" />} />
                <StatCard title="Pending Org Approvals" value={dashboard.pendingOrgsCount} accent="amber" icon={<HeartHandshake className="h-5 w-5" />} />
              </div>
            )}

            {tab === 'colleges' && (
              <div className="space-y-4">
                <div className="flex flex-wrap gap-2 rounded-xl border border-slate-200 bg-white p-4">
                  <input value={collegeCode} onChange={(e) => setCollegeCode(e.target.value)} placeholder="Code (e.g., IIT-B)" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={collegeName} onChange={(e) => setCollegeName(e.target.value)} placeholder="College Name" className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <button onClick={() => createCollege.mutate()} disabled={!collegeCode || !collegeName} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    Add College
                  </button>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-4 space-y-2">
                  {(colleges ?? []).map((c) => (
                    <div key={c.id} className="flex justify-between border-b border-slate-100 py-2 text-sm last:border-0">
                      <span className="font-semibold">{c.name}</span>
                      <span className="text-slate-500">{c.code}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'hostels' && (
              <div className="space-y-4">
                <div className="flex flex-wrap gap-2 rounded-xl border border-slate-200 bg-white p-4">
                  <input value={hostelCode} onChange={(e) => setHostelCode(e.target.value)} placeholder="Code (e.g., GH-1)" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={hostelName} onChange={(e) => setHostelName(e.target.value)} placeholder="Hostel Name" className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <button onClick={() => createHostel.mutate()} disabled={!hostelCode || !hostelName} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    Add Hostel
                  </button>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-4 space-y-2">
                  {(hostels ?? []).map((h) => (
                    <div key={h.id} className="flex justify-between border-b border-slate-100 py-2 text-sm last:border-0">
                      <span className="font-semibold">{h.name} ({h.code})</span>
                      <span className="text-slate-500">Capacity: {h.totalCapacity}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'canteens' && (
              <div className="space-y-4">
                <div className="flex flex-wrap gap-2 rounded-xl border border-slate-200 bg-white p-4">
                  <input value={canteenCode} onChange={(e) => setCanteenCode(e.target.value)} placeholder="Code" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={canteenName} onChange={(e) => setCanteenName(e.target.value)} placeholder="Canteen Name" className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <button onClick={() => createCanteen.mutate()} disabled={!canteenCode || !canteenName} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    Add Canteen
                  </button>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-4 space-y-2">
                  {(canteens ?? []).map((c) => (
                    <div key={c.id} className="flex justify-between border-b border-slate-100 py-2 text-sm last:border-0">
                      <span className="font-semibold">{c.name} ({c.code})</span>
                      <span className="text-slate-500">Cap/meal: {c.capacityPerMeal}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'users' && (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4">
                  <div>
                    <h3 className="text-sm font-bold text-slate-900">Bulk Import Students (CSV)</h3>
                    <p className="text-xs text-slate-500">Headers: email,fullName,studentCode,hostelCode,department,roomNumber</p>
                  </div>
                  <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-700">
                    <Upload className="h-4 w-4" /> Upload CSV
                    <input type="file" accept=".csv" onChange={handleCsvUpload} className="hidden" />
                  </label>
                </div>

                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr><th className="px-4 py-3">Name</th><th className="px-4 py-3">Email</th><th className="px-4 py-3">Roles</th></tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(users?.content ?? []).map((u) => (
                        <tr key={u.id}>
                          <td className="px-4 py-3 font-medium">{u.fullName}</td>
                          <td className="px-4 py-3 text-slate-600">{u.email}</td>
                          <td className="px-4 py-3">{u.roles.join(', ')}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {tab === 'organisations' && (
              <div className="space-y-3">
                {(orgs ?? []).map((o) => (
                  <div key={o.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4">
                    <div>
                      <h4 className="font-bold text-slate-900">{o.name} ({o.category})</h4>
                      <p className="text-xs text-slate-600">Reg: {o.registrationNumber} • {o.contactPerson} • {o.mobileNumber}</p>
                      <p className="text-xs text-slate-500">{o.fullAddress}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <StatusBadge status={o.verificationStatus} />
                      {o.verificationStatus === 'PENDING' && (
                        <>
                          <button
                            onClick={() => verifyOrgMutation.mutate({ organisationId: o.id, approve: true })}
                            className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                          >
                            Verify
                          </button>
                          <button
                            onClick={() => verifyOrgMutation.mutate({ organisationId: o.id, approve: false, reason: 'Incomplete registration details' })}
                            className="rounded-lg border border-red-200 bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-100"
                          >
                            Reject
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}

            {tab === 'schedules' && (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr><th className="px-4 py-3">Meal</th><th className="px-4 py-3">Serving Window</th><th className="px-4 py-3">Same-Day Cutoff</th></tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(schedules ?? []).map((s) => (
                      <tr key={s.id}>
                        <td className="px-4 py-3 font-semibold">{s.mealTypeName}</td>
                        <td className="px-4 py-3">{s.startTime} – {s.endTime}</td>
                        <td className="px-4 py-3 font-medium text-amber-700">{s.sameDayCutoffTime}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {tab === 'analytics' && analytics && (
              <div className="space-y-6">
                <div className="grid gap-4 sm:grid-cols-4">
                  <StatCard title="Today's Bookings" value={analytics.totalBookings} />
                  <StatCard title="Prepared (7d)" value={analytics.totalActualPrepared} />
                  <StatCard title="Served (7d)" value={analytics.totalMealsServed} />
                  <StatCard title="Donated Portions" value={analytics.totalPortionsDonated} />
                </div>
                <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                  <h3 className="mb-4 text-base font-bold text-slate-900">Hostel Participation Comparison</h3>
                  <div className="h-72 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={analytics.hostelComparison}>
                        <XAxis dataKey="hostelName" />
                        <YAxis />
                        <Tooltip />
                        <Legend />
                        <Bar dataKey="todayHaving" name="Having" fill="#16a34a" />
                        <Bar dataKey="todayNotHaving" name="Not Having" fill="#64748b" />
                        <Bar dataKey="todayNoResponse" name="No Response" fill="#f59e0b" />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>
                <WeeklySurplusReport days={7} />
              </div>
            )}

            {tab === 'audit' && (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-xs">
                  <thead className="bg-slate-50 text-left font-semibold uppercase text-slate-500">
                    <tr><th className="px-4 py-3">Time</th><th className="px-4 py-3">Actor</th><th className="px-4 py-3">Action</th><th className="px-4 py-3">Details</th></tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(auditLogs?.content ?? []).map((l) => (
                      <tr key={l.id}>
                        <td className="px-4 py-2.5 text-slate-500">{new Date(l.createdAt).toLocaleString()}</td>
                        <td className="px-4 py-2.5 font-medium">{l.actorEmail || 'system'}</td>
                        <td className="px-4 py-2.5 font-semibold text-brand-700">{l.action}</td>
                        <td className="px-4 py-2.5 text-slate-600">{l.details}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {tab === 'notifications' && <NotificationsPanel />}
          </>
        )}
      </div>
    </PortalLayout>
  );
};
