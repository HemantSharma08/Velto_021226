import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function PaymentPage() {
  const { orderId } = useParams();
  const navigate = useNavigate();
  const toast = useToast();

  const [payment, setPayment] = useState(null);
  const [gatewayPaymentId, setGatewayPaymentId] = useState('pay_test_1001');
  const [gatewaySignature, setGatewaySignature] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    async function init() {
      setLoading(true);
      try {
        const res = await customerService.initiatePayment({
          orderId: Number(orderId),
          paymentMethod: 'ONLINE',
        });
        setPayment(res);
      } catch (err) {
        setError(extractApiError(err));
      } finally {
        setLoading(false);
      }
    }
    init();
  }, [orderId]);

  const handleVerify = async (simulateFailure = false) => {
    if (!payment) return;
    try {
      await customerService.verifyPayment({
        paymentId: payment.id,
        gatewayPaymentId: gatewayPaymentId.trim(),
        gatewaySignature: gatewaySignature.trim(),
        simulateFailure,
      });
      toast.success('Payment verified and order confirmed!');
      navigate(`/order-confirmation/${orderId}`);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (loading) return <LoadingSpinner label="Initializing payment session..." />;
  if (error) return <div className="max-w-xl mx-auto p-6"><ErrorAlert message={error} /></div>;
  if (!payment) return null;

  return (
    <div className="max-w-xl mx-auto px-4 py-12">
      <div className="bg-white rounded-3xl border border-neutral-200 p-8 shadow-sm space-y-5">
        <div className="flex items-center gap-3">
          <div className="h-11 w-11 rounded-2xl bg-neutral-900 text-white flex items-center justify-center">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-neutral-900">Complete Payment</h1>
            <p className="text-xs text-neutral-500">
              Provider: {payment.providerName} {payment.simulatedMode ? '(Local Test Mode)' : ''}
            </p>
          </div>
        </div>

        <div className="rounded-2xl bg-neutral-50 p-4 space-y-1.5 text-sm">
          <div className="flex justify-between">
            <span className="text-neutral-500">Order #</span>
            <span className="font-semibold">{payment.orderNumber}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-neutral-500">Gateway Order ID</span>
            <span className="font-mono text-xs">{payment.gatewayOrderId}</span>
          </div>
          <div className="flex justify-between pt-2 border-t border-neutral-200 font-bold text-base">
            <span>Amount Payable</span>
            <span>{formatCurrency(payment.amount)}</span>
          </div>
        </div>

        {payment.simulatedMode && (
          <div className="rounded-xl bg-amber-50 border border-amber-200 p-3 text-xs text-amber-800">
            Local test mode active (no live Razorpay credentials). Backend verifies HMAC-SHA256 signatures before marking payment as SUCCESS.
          </div>
        )}

        <div className="space-y-3">
          <div>
            <label className="text-xs font-medium text-neutral-700">Gateway Payment ID</label>
            <input
              type="text"
              value={gatewayPaymentId}
              onChange={(e) => setGatewayPaymentId(e.target.value)}
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm font-mono"
            />
          </div>
          <div>
            <label className="text-xs font-medium text-neutral-700">Gateway HMAC Signature</label>
            <input
              type="text"
              value={gatewaySignature}
              onChange={(e) => setGatewaySignature(e.target.value)}
              placeholder="Paste HMAC-SHA256 signature"
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm font-mono"
            />
          </div>
        </div>

        <div className="flex flex-col sm:flex-row gap-3 pt-2">
          <button
            type="button"
            onClick={() => handleVerify(false)}
            className="flex-1 h-11 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
          >
            Verify & Confirm Payment
          </button>
          {payment.simulatedMode && (
            <button
              type="button"
              onClick={() => handleVerify(true)}
              className="px-4 h-11 rounded-full border border-red-200 text-red-600 text-xs font-medium hover:bg-red-50"
            >
              Simulate Failure
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
