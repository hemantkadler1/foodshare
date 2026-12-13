import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Legend,
} from 'recharts';
import {
  AlertTriangle, BarChart3, Bell, CheckCircle, ClipboardCheck, LayoutDashboard, Send, Users,
} from 'lucide-react';
import { api, getErrorMessage } from '../../services/api';
import type { BookingExceptionDto, PagedResponse, WardenDashboard, WardenStudentRow } from '../../types';
import { PortalLayout, NavItem } from '../../layouts/PortalLayout';
import {
  EmptyState, ErrorBanner, LoadingSkeleton, Modal, StatCard, StatusBadge, SuccessBanner,
} from '../../components/ui';
import { NotificationsPanel } from '../notifications/NotificationsPanel';

const NAV: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> },
  { id: 'students', label: 'Student Management', icon: <Users className="h-4 w-4" /> },
  { id: 'monitoring', label: 'Meal Monitoring', icon: <ClipboardCheck className="h-4 w-4" /> },
  { id: 'exceptions', label: 'Exceptions & Approvals', icon: <AlertTriangle className="h-4 w-4" /> },
  { id: 'reports', label: 'Hostel Demand Reports', icon: <BarChart3 className="h-4 w-4" /> },
  { id: 'notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
];

export const WardenPortal: React.FC = () => {
  const qc = useQueryClient();
  const [tab, setTab] = useState('dashboard');
  const [selectedDate, setSelectedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [search, setSearch] = useState('');
  const [onlyPending, setOnlyPending] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [decisionTarget, setDecisionTarget] = useState<{ ex: BookingExceptionDto; approve: boolean } | null>(null);
  const [decisionReason, setDecisionReason] = useState('');

  const { data: dashboard, isLoading } = useQuery({
    queryKey: ['warden-dashboard', selectedDate],
    queryFn: async () => (await api.get<WardenDashboard>(`/warden/dashboard?date=${selectedDate}`)).data,
  });

  const { data: students } = useQuery({
    queryKey: ['warden-students', selectedDate, search, onlyPending],
    queryFn: async () =>
      (
        await api.get<PagedResponse<WardenStudentRow>>(
          `/warden/students?date=${selectedDate}&search=${encodeURIComponent(search)}&onlyPending=${onlyPending}&size=50`
        )
      ).data,
    enabled: tab === 'students',
  });

  const { data: exceptions } = useQuery({
    queryKey: ['warden-exceptions'],
    queryFn: async () => (await api.get<BookingExceptionDto[]>('/warden/booking-exceptions')).data,
    enabled: tab === 'exceptions' || tab === 'dashboard',
  });

  const { data: analytics } = useQuery({
    queryKey: ['warden-analytics'],
    queryFn: async () =>
      (await api.get<{ hostelName: string; totalStudents: number; dailyParticipation: Array<{ date: string; having: number; notHaving: number }> }>('/analytics/warden')).data,
    enabled: tab === 'reports',
  });

  const submitDemandMutation = useMutation({
    mutationFn: (mealTypeCode: string) =>
      api.post('/warden/demand/submit', {
        hostelId: dashboard?.hostelId,
        mealDate: selectedDate,
        mealTypeCode,
        notes: 'Verified by warden',
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Hostel meal demand submitted to Canteen Management.' });
      qc.invalidateQueries({ queryKey: ['warden-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const reminderMutation = useMutation({
    mutationFn: (mealTypeCode: string) =>
      api.post('/warden/reminders', {
        hostelId: dashboard?.hostelId,
        mealDate: selectedDate,
        mealTypeCode,
      }),
    onSuccess: (res) => {
      const count = (res.data as { remindersSent: number }).remindersSent;
      setFeedback({ type: 'ok', text: `Sent reminders to ${count} non-responding students.` });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const decideMutation = useMutation({
    mutationFn: async () => {
      if (!decisionTarget) return;
      const action = decisionTarget.approve ? 'approve' : 'reject';
      return api.post(`/warden/booking-exceptions/${decisionTarget.ex.id}/${action}`, { reason: decisionReason });
    },
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Exception decision recorded and audited.' });
      setDecisionTarget(null);
      setDecisionReason('');
      qc.invalidateQueries({ queryKey: ['warden-exceptions'] });
      qc.invalidateQueries({ queryKey: ['warden-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  return (
    <PortalLayout portalTitle="Warden Portal" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold text-slate-900">{dashboard?.hostelName || 'Hostel Management'}</h2>
            <p className="text-sm text-slate-500">Monitor student meal responses and verify demand</p>
          </div>
          <input
            type="date"
            value={selectedDate}
            onChange={(e) => setSelectedDate(e.target.value)}
            className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
          />
        </div>

        {feedback && (feedback.type === 'ok' ? <SuccessBanner message={feedback.text} /> : <ErrorBanner message={feedback.text} />)}

        {isLoading ? (
          <LoadingSkeleton rows={4} />
        ) : (
          <>
            {tab === 'dashboard' && dashboard && (
              <div className="space-y-6">
                <div className="grid gap-4 sm:grid-cols-3">
                  <StatCard title="Assigned Students" value={dashboard.totalStudents} icon={<Users className="h-5 w-5" />} />
                  <StatCard title="Booking Completion" value={`${dashboard.overallCompletionPercent}%`} icon={<CheckCircle className="h-5 w-5" />} />
                  <StatCard title="Pending Exceptions" value={dashboard.pendingExceptionsCount} accent="amber" icon={<AlertTriangle className="h-5 w-5" />} />
                </div>

                <div className="grid gap-4 md:grid-cols-3">
                  {dashboard.mealSummaries.map((ms) => (
                    <div key={ms.mealTypeCode} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
                      <div className="flex items-center justify-between">
                        <h3 className="text-base font-bold text-slate-900">{ms.mealTypeName}</h3>
                        <StatusBadge status={ms.summaryStatus} />
                      </div>
                      <div className="mt-4 space-y-2 text-sm">
                        <div className="flex justify-between"><span className="text-slate-500">Having</span><span className="font-bold text-brand-700">{ms.havingCount}</span></div>
                        <div className="flex justify-between"><span className="text-slate-500">Not Having</span><span className="font-semibold text-slate-700">{ms.notHavingCount}</span></div>
                        <div className="flex justify-between"><span className="text-slate-500">No Response</span><span className="font-semibold text-amber-700">{ms.noResponseCount}</span></div>
                        <div className="flex justify-between border-t border-slate-100 pt-2"><span className="text-slate-500">Completion</span><span className="font-bold">{ms.completionPercent}%</span></div>
                      </div>
                      <div className="mt-4 flex gap-2">
                        <button
                          onClick={() => submitDemandMutation.mutate(ms.mealTypeCode)}
                          className="flex-1 rounded-xl bg-brand-600 px-3 py-2 text-xs font-semibold text-white hover:bg-brand-700"
                        >
                          Submit to Canteen
                        </button>
                        <button
                          onClick={() => reminderMutation.mutate(ms.mealTypeCode)}
                          className="rounded-xl border border-slate-200 px-2.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
                          title="Send reminders to non-responders"
                        >
                          <Send className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'students' && (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center gap-3">
                  <input
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Search by student name or ID..."
                    className="w-full max-w-xs rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm"
                  />
                  <label className="flex items-center gap-2 text-sm text-slate-700">
                    <input
                      type="checkbox"
                      checked={onlyPending}
                      onChange={(e) => setOnlyPending(e.target.checked)}
                      className="h-4 w-4 rounded border-slate-300 text-brand-600"
                    />
                    Only Pending Responses
                  </label>
                </div>
                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-3">Student</th>
                        <th className="px-4 py-3">Room / Dept</th>
                        <th className="px-4 py-3">Breakfast</th>
                        <th className="px-4 py-3">Lunch</th>
                        <th className="px-4 py-3">Dinner</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(students?.content ?? []).map((st) => (
                        <tr key={st.studentId}>
                          <td className="px-4 py-3">
                            <p className="font-semibold text-slate-900">{st.fullName}</p>
                            <p className="text-xs text-slate-500">{st.studentCode}</p>
                          </td>
                          <td className="px-4 py-3 text-slate-600">{st.roomNumber} • {st.department}</td>
                          <td className="px-4 py-3"><StatusBadge status={st.breakfastStatus} /></td>
                          <td className="px-4 py-3"><StatusBadge status={st.lunchStatus} /></td>
                          <td className="px-4 py-3"><StatusBadge status={st.dinnerStatus} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {tab === 'monitoring' && dashboard && (
              <div className="space-y-4">
                <h3 className="text-lg font-bold text-slate-900">Meal Demand Verification ({selectedDate})</h3>
                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-3">Meal</th>
                        <th className="px-4 py-3">Total</th>
                        <th className="px-4 py-3">Having</th>
                        <th className="px-4 py-3">Not Having</th>
                        <th className="px-4 py-3">No Response</th>
                        <th className="px-4 py-3">Status</th>
                        <th className="px-4 py-3">Action</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {dashboard.mealSummaries.map((ms) => (
                        <tr key={ms.mealTypeCode}>
                          <td className="px-4 py-3 font-semibold">{ms.mealTypeName}</td>
                          <td className="px-4 py-3">{ms.totalStudents}</td>
                          <td className="px-4 py-3 font-bold text-brand-700">{ms.havingCount}</td>
                          <td className="px-4 py-3">{ms.notHavingCount}</td>
                          <td className="px-4 py-3 text-amber-700">{ms.noResponseCount}</td>
                          <td className="px-4 py-3"><StatusBadge status={ms.summaryStatus} /></td>
                          <td className="px-4 py-3">
                            <button
                              onClick={() => submitDemandMutation.mutate(ms.mealTypeCode)}
                              className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                            >
                              Verify & Submit
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {tab === 'exceptions' && (
              <div className="space-y-3">
                <h3 className="text-lg font-bold text-slate-900">Booking Exception Requests</h3>
                {!exceptions?.length ? (
                  <EmptyState title="No exception requests" description="Student post-cutoff requests will appear here." />
                ) : (
                  exceptions.map((ex) => (
                    <div key={ex.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4">
                      <div>
                        <p className="text-sm font-semibold text-slate-900">
                          {ex.studentName} ({ex.studentCode}) — {ex.mealDate} {ex.mealTypeCode} → {ex.requestedStatus}
                        </p>
                        <p className="text-xs text-slate-600">Student reason: {ex.studentReason}</p>
                        {ex.reviewReason && <p className="text-xs text-slate-500">Decision note: {ex.reviewReason}</p>}
                      </div>
                      <div className="flex items-center gap-2">
                        <StatusBadge status={ex.approvalStatus} />
                        {ex.approvalStatus === 'PENDING' && (
                          <>
                            <button
                              onClick={() => setDecisionTarget({ ex, approve: true })}
                              className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                            >
                              Approve
                            </button>
                            <button
                              onClick={() => setDecisionTarget({ ex, approve: false })}
                              className="rounded-lg border border-red-200 bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-100"
                            >
                              Reject
                            </button>
                          </>
                        )}
                      </div>
                    </div>
                  ))
                )}
              </div>
            )}

            {tab === 'reports' && analytics && (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <h3 className="mb-4 text-lg font-bold text-slate-900">7-Day Hostel Meal Participation</h3>
                <div className="h-72 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={analytics.dailyParticipation}>
                      <XAxis dataKey="date" />
                      <YAxis />
                      <Tooltip />
                      <Legend />
                      <Bar dataKey="having" name="Having Meal" fill="#16a34a" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="notHaving" name="Not Having" fill="#94a3b8" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>
            )}

            {tab === 'notifications' && <NotificationsPanel />}
          </>
        )}
      </div>

      <Modal
        open={Boolean(decisionTarget)}
        title={decisionTarget?.approve ? 'Approve Exception' : 'Reject Exception'}
        onClose={() => setDecisionTarget(null)}
      >
        <div className="space-y-4">
          <textarea
            value={decisionReason}
            onChange={(e) => setDecisionReason(e.target.value)}
            rows={3}
            placeholder="Mandatory reason for audit log..."
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <button
            onClick={() => decideMutation.mutate()}
            disabled={!decisionReason.trim() || decideMutation.isPending}
            className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
          >
            Confirm Decision
          </button>
        </div>
      </Modal>
    </PortalLayout>
  );
};
