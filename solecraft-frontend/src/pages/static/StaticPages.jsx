import { useState } from 'react';
import { useToast } from '../../hooks/useToast';

export function AboutPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 py-12 space-y-6">
      <h1 className="font-serif text-4xl font-semibold text-neutral-900">About SOLECRAFT</h1>
      <p className="text-base text-neutral-600 leading-relaxed">
        SOLECRAFT is an independent footwear label built around one principle: every pair should balance architectural silhouette with all-day anatomical comfort.
      </p>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 pt-4">
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <h3 className="font-bold text-neutral-900">Precision Fit</h3>
          <p className="mt-1 text-xs text-neutral-600">Lasted across EU/UK sizing standards with breathable engineered uppers.</p>
        </div>
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <h3 className="font-bold text-neutral-900">Direct Craft</h3>
          <p className="mt-1 text-xs text-neutral-600">Designed in-house and shipped straight from our central fulfillment hub.</p>
        </div>
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <h3 className="font-bold text-neutral-900">Built to Last</h3>
          <p className="mt-1 text-xs text-neutral-600">High-abrasion rubber outsoles and dual-density midsoles tested for daily miles.</p>
        </div>
      </div>
    </div>
  );
}

export function ContactPage() {
  const [form, setForm] = useState({ name: '', email: '', message: '' });
  const toast = useToast();

  const handleSubmit = (e) => {
    e.preventDefault();
    toast.success('Message received! Our SOLECRAFT support team will respond shortly.');
    setForm({ name: '', email: '', message: '' });
  };

  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 py-12 space-y-6">
      <div>
        <h1 className="font-serif text-4xl font-semibold text-neutral-900">Contact Us</h1>
        <p className="text-sm text-neutral-500 mt-1">Sizing questions, order support, or wholesale inquiries</p>
      </div>
      <form onSubmit={handleSubmit} className="bg-white rounded-3xl border border-neutral-200 p-7 space-y-4">
        <input
          type="text"
          required
          placeholder="Your Name"
          value={form.name}
          onChange={(e) => setForm({ ...form, name: e.target.value })}
          className="w-full h-11 px-4 rounded-xl border border-neutral-200 text-sm"
        />
        <input
          type="email"
          required
          placeholder="Your Email"
          value={form.email}
          onChange={(e) => setForm({ ...form, email: e.target.value })}
          className="w-full h-11 px-4 rounded-xl border border-neutral-200 text-sm"
        />
        <textarea
          rows={4}
          required
          placeholder="How can we help?"
          value={form.message}
          onChange={(e) => setForm({ ...form, message: e.target.value })}
          className="w-full p-4 rounded-xl border border-neutral-200 text-sm"
        />
        <button type="submit" className="px-6 h-11 rounded-full bg-neutral-900 text-white text-sm font-semibold hover:bg-[#8B6B4D]">
          Send Message
        </button>
      </form>
    </div>
  );
}

export function PrivacyPolicyPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 py-12 space-y-4">
      <h1 className="font-serif text-4xl font-semibold text-neutral-900">Privacy Policy</h1>
      <p className="text-sm text-neutral-600 leading-relaxed">
        SOLECRAFT collects only the information necessary to process your footwear orders, manage deliveries, and personalize your account experience. Passwords are encrypted with BCrypt, and payment verification is performed securely on our backend servers.
      </p>
    </div>
  );
}

export function TermsPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 py-12 space-y-4">
      <h1 className="font-serif text-4xl font-semibold text-neutral-900">Terms & Conditions</h1>
      <p className="text-sm text-neutral-600 leading-relaxed">
        Orders placed on SOLECRAFT are subject to live inventory verification. Cancellations are accepted prior to shipment dispatch, and unworn pairs may be requested for return within 7 days of delivery.
      </p>
    </div>
  );
}
