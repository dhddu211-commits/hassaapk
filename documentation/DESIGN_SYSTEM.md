# HASSA Design System

- **الهوية اللونية**:
  - الأساسي (Primary Yellow): `#FFD400` (على خلفية Navy `#101B36` أو كنص `#101B36` على الأصفر)
  - الثانوي (Turquoise): `#20C9B7` / المتوافق مع تباين WCAG AA على الخلفية الفاتحة `#007A6E`
  - الداكن الأنيق (Dark Theme): `#171B24` خلفية، `#1E2430` أسطح
  - الفاتح (Light Theme): `#F5F6F8` خلفية، `#FFFFFF` أسطح
- **الخطوط المضمنة محلياً (`shared/src/main/res/font/`)**:
  - `ibm_plex_sans_arabic.ttf` (واجهة عربية RTL أصلية)
  - `plus_jakarta_sans.ttf` (أرقام وعناوين إنجليزية LTR)
- **التوافق التكيفي**: دعم RTL/LTR الكامل عبر `LocalLayoutDirection`، `WindowInsets.safeDrawing`، ومساحات لمس ≥ 48dp.
