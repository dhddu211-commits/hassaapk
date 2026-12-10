# دليل البناء والنشر — HASSA Ecosystem

## 1. بناء ملفات APK المستقلة الأربعة
نفّذ السكربت التالي لإنتاج الحزم الأربعة في مجلد `builds/`:
```bash
bash scripts/build_all_apks.sh
```
ينتج عن ذلك:
- `builds/HASSA_CUSTOMER.apk` (`com.hassa.customer`)
- `builds/HASSA_CAPTAIN.apk` (`com.hassa.captain`)
- `builds/HASSA_MERCHANT.apk` (`com.hassa.merchant`)
- `builds/HASSA_ADMIN.apk` (`com.hassa.admin`)

## 2. اختبار قواعد الأمان
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## 3. تهيئة السوبر أدمن لأول مرة
سجّل الدخول بحساب Google المالك (`dhddu211@gmail.com`) في تطبيق `HASSA_ADMIN` أو بوابة الإدارة واضغط **"تهيئة حساب السوبر أدمن ومناطق نينوى الافتراضية"**.
