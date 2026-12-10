export interface ZonePricingRule {
  zoneId: string;
  baseFeeIqd: number;
  perKmIqd: number;
  isLaunchZone: boolean;
}

export const NINEVEH_ZONES: Record<string, ZonePricingRule> = {
  qayyarah: { zoneId: 'qayyarah', baseFeeIqd: 2500, perKmIqd: 500, isLaunchZone: true },
  jadaa: { zoneId: 'jadaa', baseFeeIqd: 2500, perKmIqd: 500, isLaunchZone: true },
  south_mosul: { zoneId: 'south_mosul', baseFeeIqd: 3500, perKmIqd: 600, isLaunchZone: true },
  nearby_villages: { zoneId: 'nearby_villages', baseFeeIqd: 4000, perKmIqd: 700, isLaunchZone: true },
  hammam_al_alil: { zoneId: 'hammam_al_alil', baseFeeIqd: 4500, perKmIqd: 750, isLaunchZone: false },
  al_shura: { zoneId: 'al_shura', baseFeeIqd: 4500, perKmIqd: 750, isLaunchZone: false },
  nineveh_other: { zoneId: 'nineveh_other', baseFeeIqd: 6000, perKmIqd: 900, isLaunchZone: false },
};

export function computeOrderPricing(params: {
  subtotalIqd: number;
  zoneId: string;
  distanceKm?: number;
  couponDiscountPercent?: number;
  commissionPercent?: number;
  captainSharePercent?: number;
}) {
  const zone = NINEVEH_ZONES[params.zoneId] ?? NINEVEH_ZONES.qayyarah;
  const distanceKm = Math.max(0, params.distanceKm ?? 3);
  const subtotal = Math.max(0, Math.round(params.subtotalIqd));
  const discountPct = Math.min(90, Math.max(0, params.couponDiscountPercent ?? 0));
  const discountIqd = Math.round((subtotal * discountPct) / 100);
  const extraKm = Math.max(0, distanceKm - 2);
  const deliveryFeeIqd = Math.round(zone.baseFeeIqd + extraKm * zone.perKmIqd);
  const commissionIqd = Math.round((subtotal * Math.min(50, Math.max(0, params.commissionPercent ?? 12))) / 100);
  const captainEarningIqd = Math.round((deliveryFeeIqd * Math.min(100, Math.max(10, params.captainSharePercent ?? 80))) / 100);
  const totalIqd = Math.max(0, subtotal - discountIqd + deliveryFeeIqd);
  return { subtotalIqd: subtotal, discountIqd, deliveryFeeIqd, commissionIqd, captainEarningIqd, totalIqd };
}
