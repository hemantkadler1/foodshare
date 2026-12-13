import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Legend } from 'recharts';
import { Download, Printer } from 'lucide-react';
import { api } from '../services/api';
import { StatCard, StatusBadge } from './ui';

export interface DailySurplusPoint {
  date: string;
  recordedSurplus: number;
  publishedPortions: number;
  donatedPortions: number;
  availablePortions: number;
}

export interface CategorySurplusPoint {
  category: string;
  batches: number;
  totalPortions: number;
  donatedPortions: number;
  availablePortions: number;
}

export interface SurplusBatchItem {
  id: number;
  date: string;
  foodName: string;
  foodCategory: string;
  totalPortions: number;
  availablePortions: number;
  donatedPortions: number;
  status: string;
  safetyVerified: boolean;
  responsibleStaff: string;
}

export interface WeeklySurplusReportDto {
  startDate: string;
  endDate: string;
  totalSurplusPortions: number;
  donatedPortions: number;
  availablePortions: number;
  expiredPortions: number;
  batchCount: number;
  redistributionRatePct: number;
  dailyBreakdown: DailySurplusPoint[];
  categoryBreakdown: CategorySurplusPoint[];
  batches: SurplusBatchItem[];
}

function escapeCsv(value: string | number | boolean): string {
  const s = String(value ?? '');
  if (/[",\n]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`;
  }
  return s;
}

export const WeeklySurplusReport: React.FC<{ days?: number }> = ({ days = 7 }) => {
  const { data, isLoading } = useQuery({
    queryKey: ['weekly-surplus-report', days],
    queryFn: async () =>
      (await api.get<WeeklySurplusReportDto>(`/analytics/surplus-weekly?days=${days}`)).data,
  });

  const downloadCsv = () => {
    if (!data) return;
    const lines: string[] = [
      `Weekly Surplus Food Report (${data.startDate} to ${data.endDate})`,
      `Total Surplus Portions,${data.totalSurplusPortions}`,
      `Donated Portions,${data.donatedPortions}`,
      `Available Portions,${data.availablePortions}`,
      `Expired/Rejected Portions,${data.expiredPortions}`,
      `Redistribution Rate (%),${data.redistributionRatePct}`,
      '',
      'Daily Breakdown',
      'Date,Recorded Surplus,Published Portions,Donated Portions,Available Portions',
      ...data.dailyBreakdown.map((d) =>
        [d.date, d.recordedSurplus, d.publishedPortions, d.donatedPortions, d.availablePortions]
          .map(escapeCsv)
          .join(',')
      ),
      '',
      'Surplus Batches',
      'ID,Date,Food Name,Category,Total Portions,Donated Portions,Available Portions,Status,Safety Verified,Responsible Staff',
      ...data.batches.map((b) =>
        [
          b.id,
          b.date,
          b.foodName,
          b.foodCategory,
          b.totalPortions,
          b.donatedPortions,
          b.availablePortions,
          b.status,
          b.safetyVerified,
          b.responsibleStaff,
        ]
          .map(escapeCsv)
          .join(',')
      ),
    ];

    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `foodshare-weekly-surplus-report-${data.startDate}-to-${data.endDate}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  if (isLoading) {
    return (
      <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
        Loading weekly surplus food report...
      </div>
    );
  }

  if (!data) return null;

  return (
    <div className="space-y-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-lg font-bold text-slate-900">Weekly Surplus Food Report</h3>
          <p className="text-xs text-slate-500">
            Reporting window: {data.startDate} to {data.endDate} ({data.batchCount} surplus batches)
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={downloadCsv}
            className="inline-flex items-center gap-1.5 rounded-xl bg-brand-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-brand-700"
          >
            <Download className="h-3.5 w-3.5" />
            Export CSV
          </button>
          <button
            type="button"
            onClick={() => window.print()}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Printer className="h-3.5 w-3.5" />
            Print / PDF
          </button>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-4">
        <StatCard title="Published Surplus (7d)" value={data.totalSurplusPortions} />
        <StatCard title="Redistributed / Donated" value={data.donatedPortions} />
        <StatCard title="Currently Available" value={data.availablePortions} />
        <StatCard title="Redistribution Rate" value={`${data.redistributionRatePct}%`} />
      </div>

      <div>
        <h4 className="mb-3 text-sm font-semibold text-slate-800">Daily Surplus vs Redistribution</h4>
        <div className="h-64 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data.dailyBreakdown}>
              <XAxis dataKey="date" />
              <YAxis />
              <Tooltip />
              <Legend />
              <Bar dataKey="recordedSurplus" name="Recorded Surplus" fill="#f59e0b" />
              <Bar dataKey="publishedPortions" name="Published" fill="#0ea5e9" />
              <Bar dataKey="donatedPortions" name="Donated" fill="#16a34a" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {data.categoryBreakdown.length > 0 && (
        <div>
          <h4 className="mb-2 text-sm font-semibold text-slate-800">Category Summary</h4>
          <div className="overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead className="bg-slate-50 text-left font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-2.5">Category</th>
                  <th className="px-4 py-2.5">Batches</th>
                  <th className="px-4 py-2.5">Total Portions</th>
                  <th className="px-4 py-2.5">Donated</th>
                  <th className="px-4 py-2.5">Remaining</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.categoryBreakdown.map((c) => (
                  <tr key={c.category}>
                    <td className="px-4 py-2.5 font-medium text-slate-800">{c.category}</td>
                    <td className="px-4 py-2.5">{c.batches}</td>
                    <td className="px-4 py-2.5">{c.totalPortions}</td>
                    <td className="px-4 py-2.5 font-semibold text-emerald-700">{c.donatedPortions}</td>
                    <td className="px-4 py-2.5">{c.availablePortions}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div>
        <h4 className="mb-2 text-sm font-semibold text-slate-800">Surplus Batches (Last {days} Days)</h4>
        {data.batches.length === 0 ? (
          <p className="rounded-xl border border-dashed border-slate-200 p-4 text-center text-xs text-slate-500">
            No surplus food batches recorded in this 7-day window.
          </p>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead className="bg-slate-50 text-left font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-2.5">Date</th>
                  <th className="px-4 py-2.5">Food Item</th>
                  <th className="px-4 py-2.5">Category</th>
                  <th className="px-4 py-2.5">Total</th>
                  <th className="px-4 py-2.5">Donated</th>
                  <th className="px-4 py-2.5">Available</th>
                  <th className="px-4 py-2.5">Status</th>
                  <th className="px-4 py-2.5">Staff</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.batches.map((b) => (
                  <tr key={b.id}>
                    <td className="px-4 py-2.5 text-slate-500">{b.date}</td>
                    <td className="px-4 py-2.5 font-medium text-slate-900">{b.foodName}</td>
                    <td className="px-4 py-2.5 text-slate-600">{b.foodCategory}</td>
                    <td className="px-4 py-2.5">{b.totalPortions}</td>
                    <td className="px-4 py-2.5 font-semibold text-emerald-700">{b.donatedPortions}</td>
                    <td className="px-4 py-2.5">{b.availablePortions}</td>
                    <td className="px-4 py-2.5">
                      <StatusBadge status={b.status} />
                    </td>
                    <td className="px-4 py-2.5 text-slate-600">{b.responsibleStaff}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
