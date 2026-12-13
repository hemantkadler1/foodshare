import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Legend } from 'recharts';
import {
  BarChart3, Bell, Building, Calculator, ChefHat, ClipboardList, HeartHandshake,
  LayoutDashboard, Package, Plus, Settings, ShieldCheck, Utensils,
} from 'lucide-react';
import { api, getErrorMessage } from '../../services/api';
import type { CanteenDashboard, DemandEstimate, SurplusView } from '../../types';
import { PortalLayout, NavItem } from '../../layouts/PortalLayout';
import {
  EmptyState, ErrorBanner, LoadingSkeleton, Modal, StatCard, StatusBadge, SuccessBanner,
} from '../../components/ui';
import { NotificationsPanel } from '../notifications/NotificationsPanel';
import { WeeklySurplusReport } from '../../components/WeeklySurplusReport';

const NAV: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> },
  { id: 'menus', label: 'Menu Management', icon: <Utensils className="h-4 w-4" /> },
  { id: 'hostels', label: 'Hostel-wise Demand', icon: <Building className="h-4 w-4" /> },
  { id: 'planner', label: 'Preparation Planner', icon: <Calculator className="h-4 w-4" /> },
  { id: 'preparation', label: 'Preparation & Served', icon: <ChefHat className="h-4 w-4" /> },
  { id: 'inventory', label: 'Food Inventory', icon: <Package className="h-4 w-4" /> },
  { id: 'surplus', label: 'Surplus Food', icon: <ShieldCheck className="h-4 w-4" /> },
  { id: 'donations', label: 'Donations', icon: <HeartHandshake className="h-4 w-4" /> },
  { id: 'analytics', label: 'Analytics', icon: <BarChart3 className="h-4 w-4" /> },
  { id: 'settings', label: 'Settings', icon: <Settings className="h-4 w-4" /> },
  { id: 'notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
];

export const CanteenPortal: React.FC = () => {
  const qc = useQueryClient();
  const [tab, setTab] = useState('dashboard');
  const [selectedDate, setSelectedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Override prediction modal
  const [overrideTarget, setOverrideTarget] = useState<DemandEstimate | null>(null);
  const [overrideQty, setOverrideQty] = useState(0);
  const [overrideReason, setOverrideReason] = useState('');

  // Menu form
  const [menuMeal, setMenuMeal] = useState('LUNCH');
  const [menuTitle, setMenuTitle] = useState('');
  const [menuItemName, setMenuItemName] = useState('');

  // Prep form
  const [prepMeal, setPrepMeal] = useState('LUNCH');
  const [prepName, setPrepName] = useState('');
  const [prepPlanned, setPrepPlanned] = useState(400);
  const [prepActual, setPrepActual] = useState(400);
  const [prepKitchen, setPrepKitchen] = useState('Main Kitchen');
  const [prepStaff, setPrepStaff] = useState('Chef Ramesh');

  // Consumption modal
  const [consPrepId, setConsPrepId] = useState<number | null>(null);
  const [mealsServed, setMealsServed] = useState(0);

  // Surplus form
  const [surplusFood, setSurplusFood] = useState('');
  const [surplusCat, setSurplusCat] = useState('COOKED_MEALS');
  const [surplusPortions, setSurplusPortions] = useState(30);
  const [surplusQtyDesc, setSurplusQtyDesc] = useState('30 Meal Boxes');
  const [surplusStorage, setSurplusStorage] = useState('Hot Bain Marie at 65°C');
  const [surplusPkg, setSurplusPkg] = useState('Food-grade sealed steel containers');
  const [surplusLoc, setSurplusLoc] = useState('Central Canteen Dispatch Bay');
  const [surplusStaff, setSurplusStaff] = useState('Suresh Nair');
  const [surplusDeadlineHours, setSurplusDeadlineHours] = useState(3);
  const [safetyVerified, setSafetyVerified] = useState(false);

  // Settings
  const [bufferPct, setBufferPct] = useState(5);
  const [nonRespRate, setNonRespRate] = useState(0.7);

  const { data: dashboard, isLoading } = useQuery({
    queryKey: ['canteen-dashboard', selectedDate],
    queryFn: async () => (await api.get<CanteenDashboard>(`/canteen/dashboard?date=${selectedDate}`)).data,
  });

  const { data: hostelDemand } = useQuery({
    queryKey: ['canteen-hostel-demand', selectedDate],
    queryFn: async () =>
      (await api.get<Array<{ hostelId: number; hostelName: string; mealTypeCode: string; totalStudents: number; havingCount: number; notHavingCount: number; noResponseCount: number; summaryStatus: string }>>(`/canteen/demand?date=${selectedDate}`)).data,
    enabled: tab === 'hostels',
  });

  const { data: menus } = useQuery({
    queryKey: ['canteen-menus', selectedDate],
    queryFn: async () =>
      (await api.get<Array<{ id: number; menuDate: string; mealTypeCode: string; title: string; items: Array<{ id: number; itemName: string; dietaryInfo: string }> }>>(`/canteen/menus?startDate=${selectedDate}&endDate=${selectedDate}`)).data,
    enabled: tab === 'menus',
  });

  const { data: preps } = useQuery({
    queryKey: ['canteen-preps'],
    queryFn: async () =>
      (await api.get<Array<{ id: number; mealDate: string; mealTypeCode: string; mealName: string; plannedQty: number; actualPreparedQty: number; kitchenLocation: string; responsibleStaff: string }>>('/canteen/preparation')).data,
    enabled: tab === 'preparation',
  });

  const { data: consumptions } = useQuery({
    queryKey: ['canteen-consumptions'],
    queryFn: async () =>
      (await api.get<Array<{ id: number; preparationId: number; mealDate: string; mealTypeCode: string; actualPreparedQty: number; mealsServed: number; mealsRemaining: number }>>('/canteen/consumption')).data,
    enabled: tab === 'preparation',
  });

  const { data: inventory } = useQuery({
    queryKey: ['canteen-inventory'],
    queryFn: async () =>
      (await api.get<Array<{ id: number; itemName: string; category: string; quantity: number; unit: string; reorderLevel: number }>>('/canteen/inventory')).data,
    enabled: tab === 'inventory',
  });

  const { data: surplusList } = useQuery({
    queryKey: ['canteen-surplus'],
    queryFn: async () => (await api.get<SurplusView[]>('/canteen/surplus')).data,
    enabled: tab === 'surplus',
  });

  const { data: donations } = useQuery({
    queryKey: ['canteen-donations'],
    queryFn: async () =>
      (await api.get<Array<{ requestId: number; foodName: string; organisationName: string; organisationCategory: string; requestedPortions: number; status: string; receivedBy: string | null }>>('/canteen/donations')).data,
    enabled: tab === 'donations',
  });

  const { data: analytics } = useQuery({
    queryKey: ['canteen-analytics'],
    queryFn: async () =>
      (await api.get<{ totalPlannedQty: number; totalActualPrepared: number; totalMealsServed: number; totalSurplusRecorded: number; totalPortionsDonated: number; dailyTrend: Array<{ date: string; plannedQty: number; actualPreparedQty: number; mealsServed: number; mealsRemaining: number }> }>('/analytics/canteen')).data,
    enabled: tab === 'analytics',
  });

  const overrideMutation = useMutation({
    mutationFn: () =>
      api.post(`/canteen/demand/${overrideTarget?.id}/override`, {
        overriddenQty: overrideQty,
        reason: overrideReason,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Preparation quantity overridden and audited.' });
      setOverrideTarget(null);
      setOverrideReason('');
      qc.invalidateQueries({ queryKey: ['canteen-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const saveMenuMutation = useMutation({
    mutationFn: () =>
      api.post('/canteen/menus', {
        menuDate: selectedDate,
        mealTypeCode: menuMeal,
        title: menuTitle || `${menuMeal} Menu`,
        published: true,
        items: menuItemName.split(',').map((s) => s.trim()).filter(Boolean).map((name) => ({
          itemName: name,
          category: 'MAIN',
          dietaryInfo: 'VEG',
          available: true,
        })),
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Menu saved to database.' });
      setMenuTitle('');
      setMenuItemName('');
      qc.invalidateQueries({ queryKey: ['canteen-menus'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const recordPrepMutation = useMutation({
    mutationFn: () =>
      api.post('/canteen/preparation', {
        mealDate: selectedDate,
        mealTypeCode: prepMeal,
        mealName: prepName,
        plannedQty: prepPlanned,
        actualPreparedQty: prepActual,
        kitchenLocation: prepKitchen,
        responsibleStaff: prepStaff,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Food preparation recorded.' });
      setPrepName('');
      qc.invalidateQueries({ queryKey: ['canteen-preps'] });
      qc.invalidateQueries({ queryKey: ['canteen-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const recordConsMutation = useMutation({
    mutationFn: () => api.post('/canteen/consumption', { preparationId: consPrepId, mealsServed }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Meals served recorded and surplus calculated.' });
      setConsPrepId(null);
      qc.invalidateQueries({ queryKey: ['canteen-consumptions'] });
      qc.invalidateQueries({ queryKey: ['canteen-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const publishSurplusMutation = useMutation({
    mutationFn: () =>
      api.post('/canteen/surplus', {
        foodName: surplusFood,
        foodCategory: surplusCat,
        totalPortions: surplusPortions,
        quantityDescription: surplusQtyDesc,
        preparedAt: new Date(Date.now() - 30 * 60 * 1000).toISOString(),
        storageConditions: surplusStorage,
        packagingDetails: surplusPkg,
        collectionLocation: surplusLoc,
        pickupDeadline: new Date(Date.now() + surplusDeadlineHours * 3600 * 1000).toISOString(),
        dietaryInfo: 'VEG',
        responsibleStaff: surplusStaff,
        safetyVerified,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Safe surplus food published and nearby organisations notified!' });
      setSurplusFood('');
      setSafetyVerified(false);
      qc.invalidateQueries({ queryKey: ['canteen-surplus'] });
      qc.invalidateQueries({ queryKey: ['canteen-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  const saveSettingsMutation = useMutation({
    mutationFn: () =>
      api.put('/canteen/settings', {
        defaultBufferPercent: bufferPct,
        defaultNonResponderRate: nonRespRate,
      }),
    onSuccess: () => {
      setFeedback({ type: 'ok', text: 'Canteen estimation settings updated.' });
      qc.invalidateQueries({ queryKey: ['canteen-dashboard'] });
    },
    onError: (e) => setFeedback({ type: 'err', text: getErrorMessage(e) }),
  });

  return (
    <PortalLayout portalTitle="Canteen Management" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold text-slate-900">{dashboard?.canteenName || 'Canteen Portal'}</h2>
            <p className="text-sm text-slate-500">Demand forecasting, preparation tracking & safe surplus redistribution</p>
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
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                  <StatCard title="Confirmed Bookings" value={dashboard.totalConfirmedBookings} icon={<ClipboardList className="h-5 w-5" />} />
                  <StatCard title="Suggested Prep" value={dashboard.totalSuggestedPrep} subtitle={`Est. demand: ${dashboard.totalEstimatedDemand}`} icon={<Calculator className="h-5 w-5" />} />
                  <StatCard title="Actual Prepared / Served" value={`${dashboard.totalActualPrepared} / ${dashboard.totalMealsServed}`} icon={<ChefHat className="h-5 w-5" />} />
                  <StatCard title="Remaining / Active Surplus" value={`${dashboard.totalRemainingFood} / ${dashboard.activeSurplusListings}`} accent="amber" icon={<HeartHandshake className="h-5 w-5" />} />
                </div>

                <div className="grid gap-4 md:grid-cols-3">
                  {dashboard.mealDemands.map((d) => (
                    <div key={d.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
                      <h3 className="text-base font-bold text-slate-900">{d.mealTypeName}</h3>
                      <p className="mt-1 text-xs text-slate-500">{d.formulaExplanation}</p>
                      <div className="mt-4 space-y-1.5 text-sm">
                        <div className="flex justify-between"><span className="text-slate-500">Confirmed Having</span><span className="font-bold text-brand-700">{d.confirmedHaving}</span></div>
                        <div className="flex justify-between"><span className="text-slate-500">No Response</span><span className="text-amber-700">{d.noResponseCount}</span></div>
                        <div className="flex justify-between"><span className="text-slate-500">Suggested Prep</span><span className="font-bold">{d.overriddenQty ?? d.suggestedPreparationQty}</span></div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'planner' && dashboard && (
              <div className="space-y-4">
                <h3 className="text-lg font-bold text-slate-900">Smart Preparation Planner</h3>
                <div className="space-y-3">
                  {dashboard.mealDemands.map((d) => (
                    <div key={d.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        <div>
                          <h4 className="text-base font-bold text-slate-900">{d.mealTypeName} ({d.mealDate})</h4>
                          <p className="mt-1 text-xs font-mono text-slate-600">{d.formulaExplanation}</p>
                          <p className="mt-1 text-xs text-slate-500">
                            Confidence: {Math.round(d.confidenceScore * 100)}% • Historical avg served: {d.historicalAvgServed}
                          </p>
                        </div>
                        <div className="flex items-center gap-3">
                          <div className="text-right">
                            <p className="text-xs text-slate-500">Recommended</p>
                            <p className="text-xl font-bold text-brand-700">{d.overriddenQty ?? d.suggestedPreparationQty}</p>
                          </div>
                          <button
                            onClick={() => {
                              setOverrideTarget(d);
                              setOverrideQty(d.overriddenQty ?? d.suggestedPreparationQty);
                            }}
                            className="rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                          >
                            Override
                          </button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'hostels' && (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-3">Hostel</th>
                      <th className="px-4 py-3">Meal</th>
                      <th className="px-4 py-3">Total</th>
                      <th className="px-4 py-3">Having</th>
                      <th className="px-4 py-3">Not Having</th>
                      <th className="px-4 py-3">No Response</th>
                      <th className="px-4 py-3">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(hostelDemand ?? []).map((r, idx) => (
                      <tr key={idx}>
                        <td className="px-4 py-3 font-medium">{r.hostelName}</td>
                        <td className="px-4 py-3">{r.mealTypeCode}</td>
                        <td className="px-4 py-3">{r.totalStudents}</td>
                        <td className="px-4 py-3 font-bold text-brand-700">{r.havingCount}</td>
                        <td className="px-4 py-3">{r.notHavingCount}</td>
                        <td className="px-4 py-3 text-amber-700">{r.noResponseCount}</td>
                        <td className="px-4 py-3"><StatusBadge status={r.summaryStatus} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {tab === 'menus' && (
              <div className="grid gap-6 lg:grid-cols-2">
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
                  <h3 className="text-base font-bold text-slate-900">Create / Update Daily Menu</h3>
                  <select value={menuMeal} onChange={(e) => setMenuMeal(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                    <option value="BREAKFAST">Breakfast</option>
                    <option value="LUNCH">Lunch</option>
                    <option value="DINNER">Dinner</option>
                  </select>
                  <input value={menuTitle} onChange={(e) => setMenuTitle(e.target.value)} placeholder="Menu Title (e.g., Special Thali)" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <textarea value={menuItemName} onChange={(e) => setMenuItemName(e.target.value)} rows={3} placeholder="Comma-separated items (e.g., Dal Tadka, Jeera Rice, Roti, Salad)" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <button onClick={() => saveMenuMutation.mutate()} disabled={!menuItemName.trim()} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    Publish Menu
                  </button>
                </div>
                <div className="space-y-3">
                  {(menus ?? []).map((m) => (
                    <div key={m.id} className="rounded-xl border border-slate-200 bg-white p-4">
                      <p className="text-xs font-semibold text-brand-700">{m.mealTypeCode} • {m.menuDate}</p>
                      <h4 className="font-bold text-slate-900">{m.title}</h4>
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {m.items.map((it) => (
                          <span key={it.id} className="rounded bg-slate-100 px-2 py-0.5 text-xs text-slate-700">{it.itemName}</span>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'preparation' && (
              <div className="space-y-6">
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="mb-3 text-base font-bold text-slate-900">Record Food Preparation</h3>
                  <div className="grid gap-3 sm:grid-cols-3">
                    <select value={prepMeal} onChange={(e) => setPrepMeal(e.target.value)} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
                      <option value="BREAKFAST">Breakfast</option>
                      <option value="LUNCH">Lunch</option>
                      <option value="DINNER">Dinner</option>
                    </select>
                    <input value={prepName} onChange={(e) => setPrepName(e.target.value)} placeholder="Meal Name" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input type="number" value={prepPlanned} onChange={(e) => setPrepPlanned(Number(e.target.value))} placeholder="Planned Qty" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input type="number" value={prepActual} onChange={(e) => setPrepActual(Number(e.target.value))} placeholder="Actual Prepared" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input value={prepKitchen} onChange={(e) => setPrepKitchen(e.target.value)} placeholder="Kitchen Location" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input value={prepStaff} onChange={(e) => setPrepStaff(e.target.value)} placeholder="Responsible Staff" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  </div>
                  <button onClick={() => recordPrepMutation.mutate()} disabled={!prepName.trim()} className="mt-3 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    Record Preparation
                  </button>
                </div>

                <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-3">Date / Meal</th>
                        <th className="px-4 py-3">Name</th>
                        <th className="px-4 py-3">Planned / Actual</th>
                        <th className="px-4 py-3">Staff</th>
                        <th className="px-4 py-3">Action</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(preps ?? []).map((p) => (
                        <tr key={p.id}>
                          <td className="px-4 py-3">{p.mealDate} ({p.mealTypeCode})</td>
                          <td className="px-4 py-3 font-medium">{p.mealName}</td>
                          <td className="px-4 py-3">{p.plannedQty} / <span className="font-bold">{p.actualPreparedQty}</span></td>
                          <td className="px-4 py-3 text-slate-600">{p.responsibleStaff}</td>
                          <td className="px-4 py-3">
                            <button
                              onClick={() => {
                                setConsPrepId(p.id);
                                setMealsServed(p.actualPreparedQty);
                              }}
                              className="rounded-lg bg-brand-50 px-3 py-1.5 text-xs font-semibold text-brand-800 hover:bg-brand-100"
                            >
                              Record Served
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                {(consumptions ?? []).length > 0 && (
                  <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                    <table className="min-w-full divide-y divide-slate-200 text-sm">
                      <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                        <tr>
                          <th className="px-4 py-3">Date / Meal</th>
                          <th className="px-4 py-3">Prepared</th>
                          <th className="px-4 py-3">Served</th>
                          <th className="px-4 py-3">Remaining (Surplus)</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {consumptions?.map((c) => (
                          <tr key={c.id}>
                            <td className="px-4 py-3">{c.mealDate} ({c.mealTypeCode})</td>
                            <td className="px-4 py-3">{c.actualPreparedQty}</td>
                            <td className="px-4 py-3 font-semibold text-brand-700">{c.mealsServed}</td>
                            <td className="px-4 py-3 font-bold text-amber-700">{c.mealsRemaining}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            )}

            {tab === 'inventory' && (
              <div className="rounded-xl border border-slate-200 bg-white p-5">
                <h3 className="mb-3 text-base font-bold text-slate-900">Kitchen Inventory</h3>
                {!inventory?.length ? (
                  <EmptyState title="No inventory items" description="Add kitchen stock items via the API or inventory manager." />
                ) : (
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                      <tr><th className="px-4 py-2">Item</th><th className="px-4 py-2">Category</th><th className="px-4 py-2">Qty</th></tr>
                    </thead>
                    <tbody>
                      {inventory.map((i) => (
                        <tr key={i.id} className="border-t border-slate-100">
                          <td className="px-4 py-2 font-medium">{i.itemName}</td>
                          <td className="px-4 py-2">{i.category}</td>
                          <td className="px-4 py-2">{i.quantity} {i.unit}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            )}

            {tab === 'surplus' && (
              <div className="grid gap-6 lg:grid-cols-2">
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
                  <h3 className="text-base font-bold text-slate-900">Publish Safe Surplus Food</h3>
                  <input value={surplusFood} onChange={(e) => setSurplusFood(e.target.value)} placeholder="Food Name (e.g., Veg Biryani)" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <div className="grid gap-3 sm:grid-cols-2">
                    <select value={surplusCat} onChange={(e) => setSurplusCat(e.target.value)} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
                      <option value="COOKED_MEALS">Cooked Meals</option>
                      <option value="GRAINS">Grains & Rice</option>
                      <option value="BAKERY">Bakery</option>
                      <option value="DAIRY">Dairy</option>
                    </select>
                    <input type="number" value={surplusPortions} onChange={(e) => setSurplusPortions(Number(e.target.value))} placeholder="Portions" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input value={surplusQtyDesc} onChange={(e) => setSurplusQtyDesc(e.target.value)} placeholder="Quantity Desc" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                    <input type="number" value={surplusDeadlineHours} onChange={(e) => setSurplusDeadlineHours(Number(e.target.value))} placeholder="Pickup window (hrs)" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  </div>
                  <input value={surplusStorage} onChange={(e) => setSurplusStorage(e.target.value)} placeholder="Storage Conditions" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={surplusPkg} onChange={(e) => setSurplusPkg(e.target.value)} placeholder="Packaging Details" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={surplusLoc} onChange={(e) => setSurplusLoc(e.target.value)} placeholder="Collection Location" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <input value={surplusStaff} onChange={(e) => setSurplusStaff(e.target.value)} placeholder="Responsible Staff" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  <label className="flex items-start gap-2 rounded-xl border border-brand-200 bg-brand-50 p-3 text-xs text-brand-900">
                    <input type="checkbox" checked={safetyVerified} onChange={(e) => setSafetyVerified(e.target.checked)} className="mt-0.5 h-4 w-4 rounded border-brand-400 text-brand-600" />
                    <span>I verify this food was prepared hygienically, stored at safe temperature, properly packaged, and is safe for consumption until the pickup deadline.</span>
                  </label>
                  <button onClick={() => publishSurplusMutation.mutate()} disabled={!surplusFood.trim() || !safetyVerified} className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
                    <Plus className="h-4 w-4" /> Publish Surplus Listing
                  </button>
                </div>

                <div className="space-y-3">
                  {(surplusList ?? []).map((s) => (
                    <div key={s.id} className="rounded-xl border border-slate-200 bg-white p-4">
                      <div className="flex items-center justify-between">
                        <h4 className="font-bold text-slate-900">{s.foodName}</h4>
                        <StatusBadge status={s.status} />
                      </div>
                      <p className="mt-1 text-xs text-slate-600">
                        Available: {s.availablePortions} / {s.totalPortions} portions • {s.collectionLocation}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">Pickup by: {new Date(s.pickupDeadline).toLocaleString()}</p>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'donations' && (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-3">Food</th>
                      <th className="px-4 py-3">Organisation</th>
                      <th className="px-4 py-3">Portions</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Received By</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(donations ?? []).map((d) => (
                      <tr key={d.requestId}>
                        <td className="px-4 py-3 font-medium">{d.foodName}</td>
                        <td className="px-4 py-3">{d.organisationName} ({d.organisationCategory})</td>
                        <td className="px-4 py-3">{d.requestedPortions}</td>
                        <td className="px-4 py-3"><StatusBadge status={d.status} /></td>
                        <td className="px-4 py-3 text-slate-500">{d.receivedBy || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {tab === 'analytics' && analytics && (
              <div className="space-y-6">
                <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                  <h3 className="mb-4 text-lg font-bold text-slate-900">7-Day Preparation vs Consumption</h3>
                  <div className="h-72 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={analytics.dailyTrend}>
                        <XAxis dataKey="date" />
                        <YAxis />
                        <Tooltip />
                        <Legend />
                        <Bar dataKey="actualPreparedQty" name="Prepared" fill="#16a34a" />
                        <Bar dataKey="mealsServed" name="Served" fill="#0ea5e9" />
                        <Bar dataKey="mealsRemaining" name="Remaining" fill="#f59e0b" />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>
                <WeeklySurplusReport days={7} />
              </div>
            )}

            {tab === 'settings' && (
              <div className="max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
                <h3 className="text-base font-bold text-slate-900">Demand Estimation Settings</h3>
                <div>
                  <label className="block text-xs font-medium text-slate-600">Default Preparation Buffer (%)</label>
                  <input type="number" step="0.5" value={bufferPct} onChange={(e) => setBufferPct(Number(e.target.value))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-600">Non-Responder Participation Rate (0.0 – 1.0)</label>
                  <input type="number" step="0.05" min="0" max="1" value={nonRespRate} onChange={(e) => setNonRespRate(Number(e.target.value))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <button onClick={() => saveSettingsMutation.mutate()} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700">
                  Save Settings
                </button>
              </div>
            )}

            {tab === 'notifications' && <NotificationsPanel />}
          </>
        )}
      </div>

      <Modal open={Boolean(overrideTarget)} title="Override Preparation Quantity" onClose={() => setOverrideTarget(null)}>
        <div className="space-y-4">
          <input type="number" value={overrideQty} onChange={(e) => setOverrideQty(Number(e.target.value))} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <textarea value={overrideReason} onChange={(e) => setOverrideReason(e.target.value)} rows={3} placeholder="Mandatory reason for override..." className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <button onClick={() => overrideMutation.mutate()} disabled={!overrideReason.trim()} className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50">
            Save Override
          </button>
        </div>
      </Modal>

      <Modal open={Boolean(consPrepId)} title="Record Meals Served" onClose={() => setConsPrepId(null)}>
        <div className="space-y-4">
          <label className="block text-sm text-slate-600">Actual Meals Served</label>
          <input type="number" value={mealsServed} onChange={(e) => setMealsServed(Number(e.target.value))} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <button onClick={() => recordConsMutation.mutate()} className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700">
            Save Consumption
          </button>
        </div>
      </Modal>
    </PortalLayout>
  );
};
