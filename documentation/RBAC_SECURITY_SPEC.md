# Zero-Trust RBAC & Security Specification

- **المصادقة**: Google Sign-In حصرياً عبر Jetpack `CredentialManager` (`GetSignInWithGoogleOption` + `GetGoogleIdOption`). لا يوجد تسجيل دخول مجهول أو كلمات مرور مخزنة.
- **Bootstrap Super Admin**: محصور بالحساب الموثق `dhddu211@gmail.com` مع اشتراط `email_verified == true` في قواعد Firestore (`firestore.rules`).
- **الأدوار الإدارية (9 أدوار)**: `SUPER_ADMIN`, `ADMIN`, `OPERATIONS_MANAGER`, `FINANCE_MANAGER`, `MERCHANT_MANAGER`, `CAPTAIN_MANAGER`, `SUPPORT_AGENT`, `AREA_MANAGER`, `AUDITOR`.
- **حماية البيانات**:
  - منع تعديل `SUPER_ADMIN` أو ترقية أي موظف إليه من لوحة الموظفين.
  - بوابة ملكية الأب (Parent Ownership Gate) لمنتجات وعروض المتجر.
  - منع تحديث إحداثيات GPS للكابتن إذا كان غير متصل (`available == false`).
  - سجلات `audit_logs` للكتابة فقط (Append-Only: `allow update, delete: if false`).
