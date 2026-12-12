#!/usr/bin/env bash
set -euo pipefail

mkdir -p builds .build-outputs

rm -rf \
  app/build/intermediates/merged_res* app/build/intermediates/packaged_res* app/build/intermediates/processed_res* app/build/intermediates/apk* app/build/outputs/apk* \
  customer/build/intermediates/merged_res* customer/build/intermediates/packaged_res* customer/build/intermediates/processed_res* customer/build/intermediates/apk* customer/build/outputs/apk* \
  captain/build/intermediates/merged_res* captain/build/intermediates/packaged_res* captain/build/intermediates/processed_res* captain/build/intermediates/apk* captain/build/outputs/apk* \
  merchant/build/intermediates/merged_res* merchant/build/intermediates/packaged_res* merchant/build/intermediates/processed_res* merchant/build/intermediates/apk* merchant/build/outputs/apk* \
  admin/build/intermediates/merged_res* admin/build/intermediates/packaged_res* admin/build/intermediates/processed_res* admin/build/intermediates/apk* admin/build/outputs/apk* \
  shared/build/intermediates/merged_res* shared/build/intermediates/packaged_res* shared/build/intermediates/processed_res* \
  .gradle/configuration-cache

./gradlew --no-build-cache --no-configuration-cache \
  :customer:assembleDebug :captain:assembleDebug :merchant:assembleDebug :admin:assembleDebug :app:assembleDebug

cp -f customer/build/outputs/apk/debug/customer-debug.apk builds/HASSA_CUSTOMER.apk
cp -f captain/build/outputs/apk/debug/captain-debug.apk builds/HASSA_CAPTAIN.apk
cp -f merchant/build/outputs/apk/debug/merchant-debug.apk builds/HASSA_MERCHANT.apk
cp -f admin/build/outputs/apk/debug/admin-debug.apk builds/HASSA_ADMIN.apk
cp -f app/build/outputs/apk/debug/app-debug.apk .build-outputs/app-debug.apk

ls -lh builds/ .build-outputs/
