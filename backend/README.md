# HASSA Central Backend

المنظومة الخلفية الموحدة لشركة **هسّه | HASSA** في محافظة نينوى:
- Database: Cloud Firestore (`ai-studio-android-hassa-c7c4505d-2d8c-4a70-949e-6459ee32e947`)
- Auth & Identity: Google Sign-In via Firebase Authentication (`email_verified == true`)
- Security: Zero-Trust RBAC Rules (`/firestore.rules`) + Immutable Audit Logs (`/audit_logs`)
- Core Engines:
  - `pricing/pricing_engine.ts`: حساب أجور التوصيل حسب مناطق نينوى (القيارة، الجدعة، جنوب الموصل، القرى القريبة، حمام العليل، الشورة، بقية نينوى) وحساب العمولات.
  - `dispatch/dispatch_matcher.ts`: ترشيح ومطابقة الكباتن حسب المنطقة ونوع المركبة والحمولة القصوى (دراجة، ستوتة، كيا حمل، حمل صغيرة، سيارة خاصة).
  - `security/rbac_matrix.ts`: مصفوفة الصلاحيات الكاملة لـ 9 أدوار إدارية + Bootstrap Super Admin.
  - `functions/index.ts`: Firebase Cloud Functions triggers لتحديث إحصائيات الكباتن والطلبات والتنبيهات.
