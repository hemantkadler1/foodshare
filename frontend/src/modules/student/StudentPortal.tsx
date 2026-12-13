import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Bell, CalendarDays, Check, ClipboardList, Clock, History, Home, Lock, User as UserIcon, X,
} from 'lucide-react';
import { api, getErrorMessage } from '../../services/api';
import type {
  BookingDto, BookingExceptionDto, MealSlot, PagedResponse, StudentDashboard,
} from '../../types';
import { PortalLayout, NavItem } from '../../layouts/PortalLayout';
import {
  EmptyState, ErrorBanner, LoadingSkeleton, Modal, StatCard, StatusBadge, SuccessBanner,
} from '../../components/ui';
import { NotificationsPanel } from '../notifications/NotificationsPanel';

const NAV: NavItem[] = [
  { id: 'home', label: 'Home', icon: <Home className="h-4 w-4" /> },
  { id: 'planner', label: 'Meal Planner', icon: <CalendarDays className="h-4 w-4" /> },
  { id: 'bookings', label: 'My Bookings', icon: <ClipboardList className="h-4 w-4" /> },
  { id: 'notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
  { id: 'history', label: 'Meal History', icon: <History className="h-4 w-4" /> },
  { id: 'profile', label: 'Profile', icon: <UserIcon className="h-4 w-4" /> },
];

export const StudentPortal: React.FC = () => {
  const qc = useQueryClient();
  const [tab, setTab] = useState('home');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [exceptionSlot, setExceptionSlot] = useState<MealSlot | null>(null);
  const [exStatus, setExStatus] = useState<'HAVING' | 'NOT_HAVING'>('HAVING');
  const [exReason, setExReason] = useState('');
  const [dietPref, setDietPref] = useState('');
  const [allergies, setAllergies] = useState('');

  const { data: dashboard, isLoading } = useQuery({
    queryKey: ['student-dashboard'],
    queryFn: async () => (await api.get<StudentDashboard>('/student/dashboard')).data,
  });

  const { data: slots } = useQuery({
    queryKey: ['student-meals'],
    queryFn: async () => (await api.get<MealSlot[]>('/student/meals')).data,
    enabled: tab === 'planner' || tab === 'home',
  });

  const { data: history } = useQuery({
    queryKey: ['student-history'],
    queryFn: async () => (await api.get<PagedResponse<BookingDto>>('/student/bookings?size=30')).data,
    enabled: tab === 'history' || tab === 'bookings',
  });

  const { data: exceptions } = useQuery({
    queryKey: ['student-exceptions'],
    queryFn: async () => (await api.get<BookingExceptionDto[]>('/student/exceptions')).data,
    enabled: tab === 'bookings',
  });

  const bookMutation = useMutation({
    mutationFn: async (vars: { slot: MealSlot; status: 'HAVING' | 'NOT_HAVING' }) => {
      if (vars.slot.bookingId) {
        return api.put(`/student/bookings/${vars.slot.bookingId}`, { status: vars.status });
      }
      return api.post('/student/bookings', {
        mealDate: vars.slot.mealDate,
        mealTypeCode: vars.slot.mealTypeCode,
        status: vars.status,
      });
    },
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Meal selection saved.' });
      qc.invalidateQueries({ queryKey: ['student-dashboard'] });
      qc.invalidateQueries({ queryKey: ['student-meals'] });
      qc.invalidateQueries({ queryKey: ['student-history'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const exceptionMutation = useMutation({
    mutationFn: async () => {
      if (!exceptionSlot) return;
      return api.post('/student/exceptions', {
        mealDate: exceptionSlot.mealDate,
        mealTypeCode: exceptionSlot.mealTypeCode,
        requestedStatus: exStatus,
        reason: exReason,
      });
    },
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Exception request submitted to your hostel warden.' });
      setExceptionSlot(null);
      setExReason('');
      qc.invalidateQueries({ queryKey: ['student-exceptions'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const updateProfileMutation = useMutation({
    mutationFn: () =>
      api.put('/student/profile', {
        dietaryPreference: dietPref || dashboard?.profile.dietaryPreference,
        allergies,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Profile updated.' });
      qc.invalidateQueries({ queryKey: ['student-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const renderSlotCard = (slot: MealSlot) => (
    <div key={`${slot.mealDate}_${slot.mealTypeCode}`} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <p className="text-xs font-medium text-slate-500">{slot.mealDate}</p>
          <h4 className="text-base font-bold text-slate-900">{slot.mealTypeName}</h4>
          <p className="mt-0.5 flex items-center gap-1 text-xs text-slate-500">
            <Clock className="h-3.5 w-3.5" /> {slot.startTime.slice(0, 5)} – {slot.endTime.slice(0, 5)} (Cutoff {slot.cutoffTime.slice(0, 5)})
          </p>
        </div>
        <div className="flex items-center gap-2">
          <StatusBadge status={slot.bookingStatus} />
          {slot.locked && (
            <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">
              <Lock className="h-3 w-3" /> Locked
            </span>
          )}
        </div>
      </div>

      {slot.menuItems.length > 0 && (
        <div className="mt-3 rounded-lg bg-slate-50 p-2.5">
          <p className="text-xs font-semibold text-slate-700">{slot.menuTitle || 'Menu'}</p>
          <div className="mt-1 flex flex-wrap gap-1.5">
            {slot.menuItems.map((mi) => (
              <span key={mi.id} className="rounded-md border border-slate-200 bg-white px-2 py-0.5 text-xs text-slate-700">
                {mi.itemName} ({mi.dietaryInfo})
              </span>
            ))}
          </div>
        </div>
      )}

      <div className="mt-3 flex flex-wrap gap-2">
        {!slot.locked ? (
          <>
            <button
              onClick={() => bookMutation.mutate({ slot, status: 'HAVING' })}
              disabled={bookMutation.isPending}
              className={`inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl px-3 py-2 text-xs font-semibold transition ${
                slot.bookingStatus === 'HAVING'
                  ? 'bg-brand-600 text-white'
                  : 'border border-brand-200 bg-brand-50 text-brand-800 hover:bg-brand-100'
              }`}
            >
              <Check className="h-4 w-4" /> Having Meal
            </button>
            <button
              onClick={() => bookMutation.mutate({ slot, status: 'NOT_HAVING' })}
              disabled={bookMutation.isPending}
              className={`inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl px-3 py-2 text-xs font-semibold transition ${
                slot.bookingStatus === 'NOT_HAVING'
                  ? 'bg-slate-800 text-white'
                  : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
              }`}
            >
              <X className="h-4 w-4" /> Not Having
            </button>
          </>
        ) : (
          <button
            onClick={() => {
              setExceptionSlot(slot);
              setExStatus(slot.bookingStatus === 'HAVING' ? 'NOT_HAVING' : 'HAVING');
            }}
            className="w-full rounded-xl border border-amber-300 bg-amber-50 px-3 py-2 text-xs font-semibold text-amber-800 hover:bg-amber-100"
          >
            Request Warden Exception
          </button>
        )}
      </div>
    </div>
  );

  return (
    <PortalLayout portalTitle="Student Portal" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      <div className="mx-auto max-w-5xl space-y-6">
        {feedback && (feedback.type === 'ok' ? <SuccessBanner message={feedback.text} /> : <ErrorBanner message={feedback.text} />)}

        {isLoading ? (
          <LoadingSkeleton rows={4} />
        ) : !dashboard ? (
          <ErrorBanner message="Unable to load student dashboard." />
        ) : (
          <>
            {tab === 'home' && (
              <div className="space-y-6">
                <div className="rounded-2xl border border-brand-200 bg-white p-5 shadow-sm">
                  <div className="flex flex-wrap items-center justify-between gap-4">
                    <div>
                      <p className="text-xs font-semibold uppercase tracking-wide text-brand-700">
                        {dashboard.profile.collegeName}
                      </p>
                      <h2 className="mt-1 text-2xl font-bold text-slate-900">{dashboard.profile.fullName}</h2>
                      <p className="text-sm text-slate-600">
                        ID: {dashboard.profile.studentCode} • {dashboard.profile.hostelName} (Room {dashboard.profile.roomNumber})
                      </p>
                    </div>
                    <button
                      onClick={() => setTab('planner')}
                      className="rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700"
                    >
                      Plan Next 7 Days
                    </button>
                  </div>
                </div>

                <div className="grid gap-4 sm:grid-cols-3">
                  <StatCard title="Today's Date" value={dashboard.today} subtitle="Asia/Kolkata" icon={<CalendarDays className="h-5 w-5" />} />
                  <StatCard title="Pending Selections (7d)" value={dashboard.pendingSelectionsCount} subtitle="Respond before cutoff" accent="amber" icon={<Clock className="h-5 w-5" />} />
                  <StatCard title="Upcoming Confirmed" value={dashboard.upcomingBookings.filter((b) => b.status === 'HAVING').length} subtitle="Meals marked HAVING" icon={<Check className="h-5 w-5" />} />
                </div>

                <div>
                  <h3 className="mb-3 text-lg font-bold text-slate-900">Today's Meals</h3>
                  <div className="grid gap-4 md:grid-cols-3">
                    {dashboard.todayMeals.map(renderSlotCard)}
                  </div>
                </div>
              </div>
            )}

            {tab === 'planner' && (
              <div className="space-y-4">
                <div>
                  <h2 className="text-xl font-bold text-slate-900">7-Day Meal Planner</h2>
                  <p className="text-sm text-slate-500">Select HAVING or NOT HAVING for each meal before the cutoff deadline.</p>
                </div>
                <div className="grid gap-4 md:grid-cols-3">
                  {(slots ?? []).map(renderSlotCard)}
                </div>
              </div>
            )}

            {tab === 'bookings' && (
              <div className="space-y-6">
                <div>
                  <h2 className="text-xl font-bold text-slate-900">My Bookings & Exceptions</h2>
                  <p className="text-sm text-slate-500">Active meal bookings and warden exception requests.</p>
                </div>
                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-3">Date</th>
                        <th className="px-4 py-3">Meal</th>
                        <th className="px-4 py-3">Status</th>
                        <th className="px-4 py-3">State</th>
                        <th className="px-4 py-3">Override Note</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(history?.content ?? []).map((b) => (
                        <tr key={b.id}>
                          <td className="px-4 py-3 font-medium">{b.mealDate}</td>
                          <td className="px-4 py-3">{b.mealTypeName}</td>
                          <td className="px-4 py-3"><StatusBadge status={b.status} /></td>
                          <td className="px-4 py-3">{b.locked ? 'Locked' : 'Editable'}</td>
                          <td className="px-4 py-3 text-slate-500">{b.overrideReason || '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <div>
                  <h3 className="mb-2 text-base font-bold text-slate-900">Exception Requests</h3>
                  {!exceptions?.length ? (
                    <EmptyState title="No exception requests" description="Requests submitted after cutoff appear here." />
                  ) : (
                    <div className="space-y-2">
                      {exceptions.map((ex) => (
                        <div key={ex.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white p-4">
                          <div>
                            <p className="text-sm font-semibold text-slate-900">
                              {ex.mealDate} • {ex.mealTypeCode} → {ex.requestedStatus}
                            </p>
                            <p className="text-xs text-slate-500">Reason: {ex.studentReason}</p>
                            {ex.reviewReason && <p className="text-xs text-slate-600">Warden note: {ex.reviewReason}</p>}
                          </div>
                          <StatusBadge status={ex.approvalStatus} />
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}

            {tab === 'notifications' && <NotificationsPanel />}

            {tab === 'history' && (
              <div className="space-y-4">
                <h2 className="text-xl font-bold text-slate-900">Meal Booking History</h2>
                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-3">Date</th>
                        <th className="px-4 py-3">Meal</th>
                        <th className="px-4 py-3">Status</th>
                        <th className="px-4 py-3">Updated</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(history?.content ?? []).map((b) => (
                        <tr key={b.id}>
                          <td className="px-4 py-3 font-medium">{b.mealDate}</td>
                          <td className="px-4 py-3">{b.mealTypeName}</td>
                          <td className="px-4 py-3"><StatusBadge status={b.status} /></td>
                          <td className="px-4 py-3 text-slate-500">{new Date(b.updatedAt).toLocaleString()}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {tab === 'profile' && (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 className="text-lg font-bold text-slate-900">Student Profile</h2>
                <div className="mt-4 grid gap-4 sm:grid-cols-2 text-sm">
                  <div><span className="text-slate-500">Name:</span> <span className="font-medium">{dashboard.profile.fullName}</span></div>
                  <div><span className="text-slate-500">Student Code:</span> <span className="font-medium">{dashboard.profile.studentCode}</span></div>
                  <div><span className="text-slate-500">College:</span> <span className="font-medium">{dashboard.profile.collegeName}</span></div>
                  <div><span className="text-slate-500">Hostel / Room:</span> <span className="font-medium">{dashboard.profile.hostelName} / {dashboard.profile.roomNumber}</span></div>
                  <div><span className="text-slate-500">Department:</span> <span className="font-medium">{dashboard.profile.department}</span></div>
                  <div><span className="text-slate-500">Email:</span> <span className="font-medium">{dashboard.profile.email}</span></div>
                </div>
                <div className="mt-6 border-t border-slate-100 pt-5 space-y-3">
                  <h3 className="text-sm font-semibold text-slate-900">Dietary Preferences</h3>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <select
                      value={dietPref || dashboard.profile.dietaryPreference}
                      onChange={(e) => setDietPref(e.target.value)}
                      className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    >
                      <option value="VEG">Vegetarian</option>
                      <option value="NON_VEG">Non-Vegetarian</option>
                      <option value="VEGAN">Vegan</option>
                      <option value="JAIN">Jain</option>
                    </select>
                    <input
                      value={allergies || dashboard.profile.allergies || ''}
                      onChange={(e) => setAllergies(e.target.value)}
                      placeholder="Allergies (e.g., Peanuts, Dairy)"
                      className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                  <button
                    onClick={() => updateProfileMutation.mutate()}
                    className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
                  >
                    Save Preferences
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </div>

      <Modal open={Boolean(exceptionSlot)} title="Request Booking Exception" onClose={() => setExceptionSlot(null)}>
        {exceptionSlot && (
          <div className="space-y-4">
            <p className="text-sm text-slate-600">
              {exceptionSlot.mealDate} • {exceptionSlot.mealTypeName}
            </p>
            <select
              value={exStatus}
              onChange={(e) => setExStatus(e.target.value as 'HAVING' | 'NOT_HAVING')}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="HAVING">HAVING</option>
              <option value="NOT_HAVING">NOT HAVING</option>
            </select>
            <textarea
              value={exReason}
              onChange={(e) => setExReason(e.target.value)}
              rows={3}
              placeholder="Explain why you need this change after the cutoff..."
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <button
              onClick={() => exceptionMutation.mutate()}
              disabled={!exReason.trim() || exceptionMutation.isPending}
              className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
            >
              Submit Request
            </button>
          </div>
        )}
      </Modal>
    </PortalLayout>
  );
};
