import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Bell, CheckCircle2, Clock, HeartHandshake, LayoutDashboard, MapPin, PackageCheck, ShieldAlert,
} from 'lucide-react';
import { api, getErrorMessage } from '../../services/api';
import type { DonationItem, NearbySurplus, OrganisationDashboard } from '../../types';
import { PortalLayout, NavItem } from '../../layouts/PortalLayout';
import {
  EmptyState, ErrorBanner, LoadingSkeleton, Modal, StatCard, StatusBadge, SuccessBanner,
} from '../../components/ui';
import { NotificationsPanel } from '../notifications/NotificationsPanel';

const NAV: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> },
  { id: 'nearby', label: 'Nearby Donations', icon: <MapPin className="h-4 w-4" /> },
  { id: 'donations', label: 'My Collections', icon: <PackageCheck className="h-4 w-4" /> },
  { id: 'notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
];

export const OrganisationPortal: React.FC = () => {
  const qc = useQueryClient();
  const [tab, setTab] = useState('dashboard');
  const [maxKm, setMaxKm] = useState(25);
  const [category, setCategory] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [acceptTarget, setAcceptTarget] = useState<NearbySurplus | null>(null);
  const [portions, setPortions] = useState(10);
  const [acceptNotes, setAcceptNotes] = useState('');

  const [handoverTarget, setHandoverTarget] = useState<DonationItem | null>(null);
  const [handedOverBy, setHandedOverBy] = useState('Canteen Staff');
  const [receivedBy, setReceivedBy] = useState('');
  const [condNotes, setCondNotes] = useState('Good condition, warm and sealed');

  const { data: dashboard, isLoading } = useQuery({
    queryKey: ['org-dashboard'],
    queryFn: async () => (await api.get<OrganisationDashboard>('/organisations/dashboard')).data,
  });

  const { data: nearby } = useQuery({
    queryKey: ['org-nearby', maxKm, category],
    queryFn: async () =>
      (await api.get<NearbySurplus[]>(`/organisations/nearby-donations?maxDistanceKm=${maxKm}&category=${encodeURIComponent(category)}`)).data,
    enabled: tab === 'nearby',
  });

  const acceptMutation = useMutation({
    mutationFn: () =>
      api.post(`/organisations/donations/${acceptTarget?.surplusId}/accept`, {
        requestedPortions: portions,
        notes: acceptNotes,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Donation accepted! Please collect before the pickup deadline.' });
      setAcceptTarget(null);
      qc.invalidateQueries({ queryKey: ['org-dashboard'] });
      qc.invalidateQueries({ queryKey: ['org-nearby'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const handoverMutation = useMutation({
    mutationFn: () =>
      api.post(`/organisations/donations/${handoverTarget?.requestId}/confirm-receipt`, {
        portionsDelivered: handoverTarget?.requestedPortions ?? 1,
        handedOverBy,
        receivedBy,
        conditionNotes: condNotes,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Donation receipt confirmed and handover recorded.' });
      setHandoverTarget(null);
      qc.invalidateQueries({ queryKey: ['org-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const renderSurplusCard = (item: NearbySurplus) => (
    <div key={item.surplusId} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <p className="text-xs font-semibold text-brand-700">{item.collegeName} • {item.canteenName}</p>
          <h4 className="mt-0.5 text-base font-bold text-slate-900">{item.foodName}</h4>
          <p className="mt-1 text-xs text-slate-600">{item.availablePortions} portions available ({item.dietaryInfo})</p>
        </div>
        <span className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold text-brand-700">
          {item.distanceKm} km away
        </span>
      </div>
      <div className="mt-3 space-y-1 text-xs text-slate-500">
        <p>Location: {item.collectionLocation}</p>
        <p>Storage: {item.storageConditions} • {item.packagingDetails}</p>
        <p className="flex items-center gap-1 font-medium text-amber-700">
          <Clock className="h-3.5 w-3.5" /> Pickup by: {new Date(item.pickupDeadline).toLocaleString()}
        </p>
      </div>
      <button
        onClick={() => {
          setAcceptTarget(item);
          setPortions(item.availablePortions);
        }}
        disabled={dashboard?.profile.verificationStatus !== 'VERIFIED'}
        className="mt-4 w-full rounded-xl bg-brand-600 py-2 text-xs font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
      >
        Accept Donation (Full or Partial)
      </button>
    </div>
  );

  return (
    <PortalLayout portalTitle="Organisation Portal" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      <div className="mx-auto max-w-6xl space-y-6">
        {feedback && (feedback.type === 'ok' ? <SuccessBanner message={feedback.text} /> : <ErrorBanner message={feedback.text} />)}

        {isLoading ? (
          <LoadingSkeleton rows={4} />
        ) : dashboard && (
          <>
            {dashboard.profile.verificationStatus !== 'VERIFIED' && (
              <div className="flex items-center gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
                <ShieldAlert className="h-5 w-5 shrink-0" />
                <div>
                  <p className="font-semibold">Verification Status: {dashboard.profile.verificationStatus}</p>
                  <p className="text-xs">Only verified organisations can accept food donations. Please wait for college administration approval.</p>
                </div>
              </div>
            )}

            {tab === 'dashboard' && (
              <div className="space-y-6">
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h2 className="text-xl font-bold text-slate-900">{dashboard.profile.name}</h2>
                      <p className="text-sm text-slate-500">{dashboard.profile.category} • Serves {dashboard.profile.peopleServed} people</p>
                    </div>
                    <StatusBadge status={dashboard.profile.verificationStatus} />
                  </div>
                </div>

                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                  <StatCard title="Nearby Available" value={dashboard.nearbyDonationsCount} icon={<MapPin className="h-5 w-5" />} />
                  <StatCard title="Active Accepted" value={dashboard.acceptedCount} accent="amber" icon={<HeartHandshake className="h-5 w-5" />} />
                  <StatCard title="Completed Collections" value={dashboard.completedCount} icon={<CheckCircle2 className="h-5 w-5" />} />
                  <StatCard title="Portions Received" value={dashboard.totalPortionsReceived} icon={<PackageCheck className="h-5 w-5" />} />
                </div>

                <div>
                  <h3 className="mb-3 text-lg font-bold text-slate-900">Nearby Safe Surplus</h3>
                  {!dashboard.nearbyDonations.length ? (
                    <EmptyState title="No nearby surplus right now" description="You will be notified when nearby canteens list safe surplus food." />
                  ) : (
                    <div className="grid gap-4 md:grid-cols-2">{dashboard.nearbyDonations.map(renderSurplusCard)}</div>
                  )}
                </div>
              </div>
            )}

            {tab === 'nearby' && (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center gap-3">
                  <select value={maxKm} onChange={(e) => setMaxKm(Number(e.target.value))} className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm">
                    <option value={5}>Within 5 km</option>
                    <option value={15}>Within 15 km</option>
                    <option value={25}>Within 25 km</option>
                    <option value={50}>Within 50 km</option>
                  </select>
                  <select value={category} onChange={(e) => setCategory(e.target.value)} className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm">
                    <option value="">All Categories</option>
                    <option value="COOKED_MEALS">Cooked Meals</option>
                    <option value="GRAINS">Grains</option>
                    <option value="BAKERY">Bakery</option>
                  </select>
                </div>
                {!(nearby ?? []).length ? (
                  <EmptyState title="No matching donations" description="Try expanding your distance filter." />
                ) : (
                  <div className="grid gap-4 md:grid-cols-2">{(nearby ?? []).map(renderSurplusCard)}</div>
                )}
              </div>
            )}

            {tab === 'donations' && (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-3">Food</th>
                      <th className="px-4 py-3">College / Location</th>
                      <th className="px-4 py-3">Portions</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {dashboard.recentDonations.map((d) => (
                      <tr key={d.requestId}>
                        <td className="px-4 py-3 font-medium">{d.foodName}</td>
                        <td className="px-4 py-3 text-slate-600">{d.collegeName} • {d.collectionLocation}</td>
                        <td className="px-4 py-3 font-semibold">{d.requestedPortions}</td>
                        <td className="px-4 py-3"><StatusBadge status={d.status} /></td>
                        <td className="px-4 py-3">
                          {d.status === 'ACCEPTED' && (
                            <button
                              onClick={() => {
                                setHandoverTarget(d);
                                setReceivedBy(dashboard.profile.contactPerson);
                              }}
                              className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                            >
                              Confirm Receipt
                            </button>
                          )}
                          {d.status === 'COMPLETED' && <span className="text-xs text-slate-500">Received by {d.receivedBy}</span>}
                        </td>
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

      <Modal open={Boolean(acceptTarget)} title="Accept Food Donation" onClose={() => setAcceptTarget(null)}>
        {acceptTarget && (
          <div className="space-y-4">
            <p className="text-sm text-slate-600">
              {acceptTarget.foodName} — Max available: {acceptTarget.availablePortions} portions
            </p>
            <div>
              <label className="block text-xs font-medium text-slate-600">Portions to Collect</label>
              <input
                type="number"
                min={1}
                max={acceptTarget.availablePortions}
                value={portions}
                onChange={(e) => setPortions(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <input
              value={acceptNotes}
              onChange={(e) => setAcceptNotes(e.target.value)}
              placeholder="Collection notes (e.g., Volunteer arriving at 2 PM)"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <button
              onClick={() => acceptMutation.mutate()}
              disabled={portions < 1 || portions > acceptTarget.availablePortions}
              className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
            >
              Confirm Acceptance
            </button>
          </div>
        )}
      </Modal>

      <Modal open={Boolean(handoverTarget)} title="Confirm Donation Handover" onClose={() => setHandoverTarget(null)}>
        <div className="space-y-3">
          <input value={handedOverBy} onChange={(e) => setHandedOverBy(e.target.value)} placeholder="Handed Over By (Canteen Staff)" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input value={receivedBy} onChange={(e) => setReceivedBy(e.target.value)} placeholder="Received By (Organisation Rep)" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input value={condNotes} onChange={(e) => setCondNotes(e.target.value)} placeholder="Condition Notes" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <button
            onClick={() => handoverMutation.mutate()}
            disabled={!receivedBy.trim()}
            className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
          >
            Confirm Receipt
          </button>
        </div>
      </Modal>
    </PortalLayout>
  );
};
