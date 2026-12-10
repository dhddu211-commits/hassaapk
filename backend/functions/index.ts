import { computeOrderPricing } from '../pricing/pricing_engine';
import { selectEligibleCaptains, CaptainCandidate } from '../dispatch/dispatch_matcher';

export interface OrderLifecycleEvent {
  orderId: string;
  previousStatus: string;
  nextStatus: string;
  captainUid?: string;
  zoneId: string;
  subtotalIqd: number;
  captainEarningIqd: number;
}

export function onOrderStatusTransition(event: OrderLifecycleEvent) {
  if (event.nextStatus === 'DELIVERED' && event.previousStatus !== 'DELIVERED' && event.captainUid) {
    return {
      updateCaptainCounters: true,
      captainUid: event.captainUid,
      incrementDeliveries: 1,
      incrementEarningsIqd: event.captainEarningIqd,
    };
  }
  return { updateCaptainCounters: false };
}

export { computeOrderPricing, selectEligibleCaptains, CaptainCandidate };
