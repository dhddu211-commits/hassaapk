#!/usr/bin/env bash
set -euo pipefail

mkdir -p builds

./gradlew :customer:assembleDebug :captain:assembleDebug :merchant:assembleDebug :admin:assembleDebug

cp customer/build/outputs/apk/debug/customer-debug.apk builds/HASSA_CUSTOMER.apk
cp captain/build/outputs/apk/debug/captain-debug.apk builds/HASSA_CAPTAIN.apk
cp merchant/build/outputs/apk/debug/merchant-debug.apk builds/HASSA_MERCHANT.apk
cp admin/build/outputs/apk/debug/admin-debug.apk builds/HASSA_ADMIN.apk

ls -lh builds/
