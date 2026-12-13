import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck, Settings } from 'lucide-react';
import { api } from '../../services/api';
import type { NotificationItem, NotificationPreference, PagedResponse } from '../../types';
import { EmptyState, LoadingSkeleton } from '../../components/ui';

export const NotificationsPanel: React.FC = () => {
  const qc = useQueryClient();
  const [showPrefs, setShowPrefs] = useState(false);

  const { data, isLoading } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => (await api.get<PagedResponse<NotificationItem>>('/notifications?size=30')).data,
  });

  const { data: prefs } = useQuery({
    queryKey: ['notification-prefs'],
    queryFn: async () => (await api.get<NotificationPreference>('/notifications/preferences')).data,
    enabled: showPrefs,
  });

  const markRead = useMutation({
    mutationFn: (id: number) => api.post(`/notifications/${id}/read`),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['unread-count'] });
    },
  });

  const markAllRead = useMutation({
    mutationFn: () => api.post('/notifications/read-all'),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['unread-count'] });
    },
  });

  const updatePrefs = useMutation({
    mutationFn: (next: NotificationPreference) => api.put('/notifications/preferences', next),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['notification-prefs'] }),
  });

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Notification Center</h2>
          <p className="text-sm text-slate-500">Alerts, reminders, and workflow updates</p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={() => setShowPrefs((v) => !v)}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <Settings className="h-4 w-4" />
            Preferences
          </button>
          <button
            onClick={() => markAllRead.mutate()}
            className="inline-flex items-center gap-1.5 rounded-lg bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            <CheckCheck className="h-4 w-4" />
            Mark all read
          </button>
        </div>
      </div>

      {showPrefs && prefs && (
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h3 className="mb-3 text-sm font-semibold text-slate-900">Notification Preferences</h3>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {(
              [
                ['inAppEnabled', 'In-App Notifications'],
                ['pushEnabled', 'Push Notifications (FCM)'],
                ['emailEnabled', 'Email Notifications'],
                ['bookingReminders', 'Meal Booking Reminders'],
                ['surplusAlerts', 'Surplus Food Alerts'],
              ] as const
            ).map(([key, label]) => (
              <label key={key} className="flex items-center gap-2.5 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={prefs[key]}
                  onChange={(e) => updatePrefs.mutate({ ...prefs, [key]: e.target.checked })}
                  className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                />
                {label}
              </label>
            ))}
          </div>
        </div>
      )}

      {isLoading ? (
        <LoadingSkeleton rows={4} />
      ) : !data?.content.length ? (
        <EmptyState title="No notifications yet" description="You're all caught up." />
      ) : (
        <div className="space-y-2.5">
          {data.content.map((n) => (
            <div
              key={n.id}
              className={`flex items-start justify-between gap-4 rounded-xl border p-4 transition ${
                n.read ? 'border-slate-200 bg-white' : 'border-brand-200 bg-brand-50/50'
              }`}
            >
              <div className="flex items-start gap-3">
                <div className={`mt-0.5 rounded-lg p-2 ${n.read ? 'bg-slate-100 text-slate-500' : 'bg-brand-100 text-brand-700'}`}>
                  <Bell className="h-4 w-4" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <h4 className="text-sm font-semibold text-slate-900">{n.title}</h4>
                    <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">
                      {n.type}
                    </span>
                  </div>
                  <p className="mt-1 text-sm text-slate-600">{n.message}</p>
                  <p className="mt-1 text-xs text-slate-400">
                    {new Date(n.createdAt).toLocaleString()}
                  </p>
                </div>
              </div>
              {!n.read && (
                <button
                  onClick={() => markRead.mutate(n.id)}
                  className="shrink-0 rounded-lg border border-brand-200 bg-white px-2.5 py-1 text-xs font-medium text-brand-700 hover:bg-brand-50"
                >
                  Mark read
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
