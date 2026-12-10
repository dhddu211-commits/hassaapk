export type VehicleType =
  | 'MOTORCYCLE'
  | 'STOUTA'
  | 'KIA_TRUCK'
  | 'SMALL_CARGO'
  | 'PRIVATE_CAR'
  | 'OTHER_APPROVED';

export interface CaptainCandidate {
  uid: string;
  zoneId: string;
  vehicleType: VehicleType;
  maxWeightKg: number;
  available: boolean;
  vehicleApproved: boolean;
  approvalStatus: 'PENDING' | 'APPROVED' | 'SUSPENDED' | 'REJECTED';
}

export function selectEligibleCaptains(
  captains: CaptainCandidate[],
  orderZoneId: string,
  requiredWeightKg: number,
): CaptainCandidate[] {
  return captains
    .filter((c) => c.approvalStatus === 'APPROVED' && c.vehicleApproved && c.available)
    .filter((c) => c.zoneId === orderZoneId || c.zoneId === 'nineveh_other')
    .filter((c) => c.maxWeightKg >= requiredWeightKg)
    .sort((a, b) => a.maxWeightKg - b.maxWeightKg);
}
