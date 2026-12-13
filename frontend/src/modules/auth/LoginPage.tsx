import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Building2, Leaf, LocateFixed, Lock, Mail } from 'lucide-react';
import { useAuth } from '../../app/AuthContext';
import { api, getErrorMessage } from '../../services/api';
import { ErrorBanner, Modal, SuccessBanner } from '../../components/ui';

const loginSchema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type LoginForm = z.infer<typeof loginSchema>;

const orgSchema = z.object({
  email: z.string().email(),
  password: z.string().min(8, 'Password must be at least 8 characters'),
  fullName: z.string().min(2),
  organisationName: z.string().min(2),
  category: z.enum(['NGO', 'ASHRAM', 'OLD_AGE_HOME', 'ORPHANAGE', 'CHARITABLE_ORG']),
  contactPerson: z.string().min(2),
  mobileNumber: z.string().min(8),
  fullAddress: z.string().min(5),
  latitude: z.coerce.number(),
  longitude: z.coerce.number(),
  registrationNumber: z.string().min(2),
  peopleServed: z.coerce.number().min(1),
  operatingHours: z.string().min(3),
  preferredFoodCategories: z.string().optional(),
  dietaryRestrictions: z.string().optional(),
  maxDistanceKm: z.coerce.number().min(1).default(25),
});

type OrgForm = z.infer<typeof orgSchema>;

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const [error, setError] = useState<string | null>(null);
  const [orgModal, setOrgModal] = useState(false);
  const [orgSuccess, setOrgSuccess] = useState<string | null>(null);
  const [orgError, setOrgError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({ resolver: zodResolver(loginSchema) });

  const orgForm = useForm<OrgForm>({
    resolver: zodResolver(orgSchema),
    defaultValues: {
      category: 'NGO',
      latitude: 28.58,
      longitude: 77.05,
      peopleServed: 50,
      operatingHours: '07:00 - 21:00',
      maxDistanceKm: 25,
    },
  });

  const onSubmit = async (values: LoginForm) => {
    setError(null);
    try {
      await login(values.email, values.password);
    } catch (e) {
      setError(getErrorMessage(e));
    }
  };

  const onRegisterOrg = async (values: OrgForm) => {
    setOrgError(null);
    setOrgSuccess(null);
    try {
      await api.post('/organisations/register', values);
      setOrgSuccess('Registration submitted! College administration will verify your account shortly.');
      orgForm.reset();
    } catch (e) {
      setOrgError(getErrorMessage(e));
    }
  };

  const detectLocation = () => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition((pos) => {
      orgForm.setValue('latitude', Number(pos.coords.latitude.toFixed(6)));
      orgForm.setValue('longitude', Number(pos.coords.longitude.toFixed(6)));
    });
  };

  return (
    <div className="flex min-h-screen flex-col justify-center bg-gradient-to-br from-brand-50 via-white to-slate-50 px-4 py-12">
      <div className="mx-auto w-full max-w-md">
        <div className="mb-8 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-600 text-white shadow-md">
            <Leaf className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-3xl font-extrabold tracking-tight text-slate-900">FOODSHARE</h1>
          <p className="mt-1.5 text-sm text-slate-600">
            Prevent First. Redistribute the Remaining Safe Surplus.
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-7 shadow-sm">
          <h2 className="text-lg font-semibold text-slate-900">Sign in to your portal</h2>
          <p className="mt-1 text-xs text-slate-500">
            Student, Warden, Canteen Manager, NGO/Ashram & College Admin
          </p>

          <form onSubmit={handleSubmit(onSubmit)} className="mt-5 space-y-4">
            {error && <ErrorBanner message={error} />}

            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">Email</label>
              <div className="relative">
                <Mail className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
                <input
                  type="email"
                  {...register('email')}
                  placeholder="you@college.edu"
                  className="w-full rounded-xl border border-slate-300 py-2 pl-9 pr-3 text-sm focus:border-brand-600 focus:outline-none focus:ring-1 focus:ring-brand-600"
                />
              </div>
              {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
            </div>

            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">Password</label>
              <div className="relative">
                <Lock className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
                <input
                  type="password"
                  {...register('password')}
                  placeholder="••••••••"
                  className="w-full rounded-xl border border-slate-300 py-2 pl-9 pr-3 text-sm focus:border-brand-600 focus:outline-none focus:ring-1 focus:ring-brand-600"
                />
              </div>
              {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-700 disabled:opacity-60"
            >
              {isSubmitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <div className="mt-6 border-t border-slate-100 pt-5 text-center">
            <p className="text-xs text-slate-500">Are you an NGO, Ashram, Orphanage or Old-Age Home?</p>
            <button
              type="button"
              onClick={() => setOrgModal(true)}
              className="mt-2 inline-flex items-center gap-1.5 text-sm font-semibold text-brand-700 hover:text-brand-800"
            >
              <Building2 className="h-4 w-4" />
              Register Partner Organisation
            </button>
          </div>
        </div>
      </div>

      <Modal open={orgModal} title="Register Partner Organisation" onClose={() => setOrgModal(false)}>
        <form onSubmit={orgForm.handleSubmit(onRegisterOrg)} className="space-y-3">
          {orgError && <ErrorBanner message={orgError} />}
          {orgSuccess && <SuccessBanner message={orgSuccess} />}
          <div className="grid gap-3 sm:grid-cols-2">
            <input {...orgForm.register('organisationName')} placeholder="Organisation Name" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <select {...orgForm.register('category')} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
              <option value="NGO">NGO</option>
              <option value="ASHRAM">Ashram</option>
              <option value="OLD_AGE_HOME">Old-Age Home</option>
              <option value="ORPHANAGE">Orphanage</option>
              <option value="CHARITABLE_ORG">Charitable Org</option>
            </select>
            <input {...orgForm.register('contactPerson')} placeholder="Contact Person" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('fullName')} placeholder="Account Holder Full Name" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('email')} type="email" placeholder="Email" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('password')} type="password" placeholder="Password (min 8 chars)" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('mobileNumber')} placeholder="Mobile Number" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('registrationNumber')} placeholder="Govt Reg. Number" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('peopleServed')} type="number" placeholder="People Served" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('operatingHours')} placeholder="Operating Hours" className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <input {...orgForm.register('fullAddress')} placeholder="Full Address" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <div className="flex items-center gap-2">
            <input {...orgForm.register('latitude')} type="number" step="any" placeholder="Latitude" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <input {...orgForm.register('longitude')} type="number" step="any" placeholder="Longitude" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <button type="button" onClick={detectLocation} className="inline-flex shrink-0 items-center gap-1 rounded-lg border border-slate-300 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50">
              <LocateFixed className="h-4 w-4" /> GPS
            </button>
          </div>
          <button type="submit" disabled={orgForm.formState.isSubmitting} className="w-full rounded-xl bg-brand-600 py-2.5 text-sm font-semibold text-white hover:bg-brand-700">
            {orgForm.formState.isSubmitting ? 'Submitting...' : 'Submit Registration'}
          </button>
        </form>
      </Modal>
    </div>
  );
};
