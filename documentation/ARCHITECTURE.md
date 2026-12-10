# هسّه | HASSA — المعمارية الموحدة للمنظومة

## 1. هيكل المشاريع (4 تطبيقات مستقلة + نواة مشتركة + بوابة المعاينة)
- **`:customer`** (`com.hassa.customer` -> `HASSA_CUSTOMER.apk`): تطبيق الزبون الأصلي (التسوق من 14 فئة في نينوى، السلة، العناوين، الطلبات الخاصة، تتبع الطلب بـ 8 مراحل، التقييم والدعم).
- **`:captain`** (`com.hassa.captain` -> `HASSA_CAPTAIN.apk`): تطبيق الكابتن الأصلي (توثيق المركبات والقدرة الاستيعابية، حالة التوفر مع إذن GPS المصرّح به، لوحة الطلبات المفتوحة، خطوات التوصيل، الأرباح والتسويات).
- **`:merchant`** (`com.hassa.merchant` -> `HASSA_MERCHANT.apk`): تطبيق التاجر الأصلي (ملف المتجر والاعتماد، إدارة المنتجات والمخزون، العروض الترويجية، استقبال وإدارة الطلبات، التسويات).
- **`:admin`** (`com.hassa.admin` -> `HASSA_ADMIN.apk`): تطبيق الإدارة والسوبر أدمن الأصلي (مؤشرات الأداء التنفيذية، العمليات والطلبات الخاصة، إدارة الطاقم وRBAC، مناطق نينوى والتسعير، التسويات، تذاكر الدعم، سجل التدقيق غير القابل للتعديل، وغرفة قيادة Super Admin).
- **`:shared`**: النواة المشتركة (`HassaEnums`, `HassaEngines`, `HassaModels`, `HassaRepository`, `HassaAuth`, `HassaTheme`, `HassaComponents`, ومكونات الشاشات).
- **`:app`** (`com.aistudio.hassa.nqyrak`): بوابة التشغيل والمعاينة التفاعلية التي تتيح اختبار كافة التطبيقات الأربعة على نفس قاعدة البيانات المركزية.

## 2. قاعدة البيانات المركزية
- Cloud Firestore Database ID: `ai-studio-android-hassa-c7c4505d-2d8c-4a70-949e-6459ee32e947`
- المجموعات الرئيسية: `users`, `users/{uid}/addresses`, `admins`, `zones`, `merchants`, `merchants/{id}/products`, `merchants/{id}/offers`, `captains`, `orders`, `custom_requests`, `settlements`, `support_tickets`, `audit_logs`, `platform_config`.
