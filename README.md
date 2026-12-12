# makmirzaCar 2.2 — Luxury Automotive Cockpit Launcher

[![Total APK Downloads](https://img.shields.io/github/downloads/makmirza/MakmirzaCar2/total?style=for-the-badge&color=E5B85B&label=APK%20Downloads)](https://github.com/makmirza/MakmirzaCar2/releases/latest/download/app-release.apk)
[![Latest Release](https://img.shields.io/github/v/release/makmirza/MakmirzaCar2?style=for-the-badge&color=34D399&label=Latest%20Version)](https://github.com/makmirza/MakmirzaCar2/releases/latest)

A custom glassmorphic Android automotive launcher designed for landscape car head units and Android AI boxes (such as CarlinKit TBox Ambient), engineered to stay fast and light on automotive hardware while combining GPS telemetry, navigation, prayer alerts, steering-wheel Tasbeeh, weather & astronomy, and vehicle maintenance in a distraction-free cockpit.

---

## Key Features (English)

- **Luxury Cockpit & Anti-Dropout GPS Speedometer:**
  - Live GPS speedometer with **zero-hold hysteresis filtering** (prevents `100 → 0 → 100` dropouts across bridges/tunnels), subtle `GPS ±m` / `COAST` signal badge, overspeed alerts (visual + optional spoken warning), KM/H or MPH toggle, and off-road pitch/roll inclinometer.
  - **Inverted-T Brushed-Silver Screensaver** featuring a large speedometer, classic Swiss watch dial with Arabic calligraphic weekday, silver telemetry mini-dials (Altitude, Heading, Temp/AQI, Max Speed), bottom prayer bar, and live top-center turn-by-turn navigation preview.
- **Prayer Alerts, Azan/Iqamah Audio & Steering-Wheel Tasbeeh:**
  - Accurate local prayer times (Umm Al-Qura, MWL, Egyptian, Karachi, ISNA, and more) with ±15-minute per-prayer adjustments.
  - **Organized Prayer Audio Engine:** Choose between **Azan (`Allahu Akbar ×2` + `Qad Qamat As-Salah` MP3)** or **Voice Alerts (`Male` / `Female`)**, enable the **10-minute Pre-Azan reminder**, and toggle **Iqamah (+15 min)**—with automatic car-media audio ducking and lazy TTS memory unloading.
  - **Smart Steering-Wheel Tasbeeh:** Bind any physical steering-wheel button (e.g., *Next*) for hands-free Adhkar while driving, with 100-count milestones and Morning/Evening reminders; turning it off restores normal media control immediately.
- **Navigation, Smart Parking QR & Weather/Astronomy Hub:**
  - Quick launch for **Google Maps** and **Waze**, one-tap **Home / Work** pins, and a **Smart Parking QR Code** generator.
  - Expandable **Weather & Astronomy Hub** with 24-hour hourly forecast, 7-day forecast, live Moon Phase, Stargazing Index, astronomical events, and editable world cities.
- **8×4 Free-Grid Widget Board, Maintenance & Manual Fuel Tracker:**
  - Dedicated pages supporting standard Android widgets (long-press to resize `1×1` to `8×4`, move, or remove).
  - Track engine oil & tire intervals, 30-day startup alerts for Fahas, Insurance, Istimara, Driving License & Battery, plus a **100% manual Fuel & Spending Log** (`L/100 km`, `Cost/100 km`, monthly spend, and editable currency defaulting to `SAR`).
- **Unified Backup & Automatic GitHub Updates:**
  - Daily Auto-Backup and manual JSON export/restore covering settings, layout sizes, maintenance, fuel logs, trip history, Tasbeeh stats, weather cities, and car photo.
  - Built-in **Automatic & Manual GitHub OTA Updates** plus a live **GitHub Releases APK download counter** inside Settings.

---

## المميزات الرئيسية (العربية)

- **لوحة قيادة زجاجية فاخرة وعداد سرعة مستقر:**
  - عداد سرعة GPS مباشر مزوّد **بفلتر ثبات الإشارة** لمنع هبوط السرعة المفاجئ (`100 ← 0 ← 100`) تحت الجسور والأنفاق، مع مؤشر دقة الإشارة، تنبيه تجاوز السرعة (مرئي وصوتي اختياري)، ومقياس ميلان الطرق الوعرة.
  - **شاشة توقف فضية بتصميم حرف T المقلوب** تضم عداد السرعة الكبير، ساعة سويسرية مع اسم اليوم بالخط العربي، دوائر قياس فضية، شريط مواقيت الصلاة، وعرض اتجاهات الملاحة المباشرة.
- **تنبيهات الصلاة والأذان والإقامة والمسبحة عبر المقود:**
  - تنبيهات منظمة في الإعدادات: الاختيار بين **الأذان الصوتي (الله أكبر ×2 وقد قامت الصلاة)** أو **التنبيه الصوتي (بصوت رجل أو امرأة)**، مع **تنبيه قبل الأذان بـ 10 دقائق**، وتنبيه **الإقامة بعد 15 دقيقة**، وخفض تلقائي لصوت الموسيقى أثناء التنبيه.
  - **المسبحة الذكية:** ربط أي زر في مقود السيارة للتسبيح أثناء القيادة دون لمس الشاشة، مع عودة الزر تلقائياً للتحكم بالصوتيات عند إيقافها.
- **الملاحة الذكية، مركز الطقس والفلك، ولوحة الويدجت (8×4):**
  - تشغيل سريع لخرائط جوجل و Waze، اختصارات البيت والعمل، و**رمز QR لموقف السيارة**.
  - توقعات الطقس لـ 24 ساعة و 7 أيام، طور القمر، مؤشر صفاء السماء للرصد الفلكي، والأحداث الفلكية القادمة.
  - صفحات حرة لإضافة ويدجت أندرويد وتكبيرها أو تصغيرها وتحريكها بحرية.
- **الصيانة، حاسبة الوقود اليدوية، والنسخ الاحتياطي والتحديث التلقائي:**
  - متابعة الزيت والإطارات وتنبيهات انتهاء الفحص والتأمين والاستمارة ورخصة القيادة والبطارية، مع **حاسبة وقود يدوية** لحساب الاستهلاك لكل 100 كم ومصروف الشهر بالريال (`SAR`) أو أي عملة.
  - نسخ احتياطي يومي ويدوي شامل، و**تحقق تلقائي ويدوي من التحديثات مباشرة من GitHub** مع عدّاد التحميلات المباشر.

---

## Installation & Updates

1. Download the latest signed APK directly: **[Download latest `app-release.apk`](https://github.com/makmirza/MakmirzaCar2/releases/latest/download/app-release.apk)**.
2. Install on your Android car head unit or AI box and grant **Location** and **Notification Access**.
3. Future releases are detected automatically in-app (or manually via **Settings → About & Updates → Check for Update Now**).

---

## Open-Source Licenses & Credits

- **Arabic Calligraphic Font (`ae_Cortoba`):** Typeface and data © 2003, Arabeyes.org (Hesham Darweesh; regenerated by Nadim Shaikli). Distributed under the **GNU General Public License (GPL)**. Full license text is bundled in `app/src/main/assets/fonts/ae_Cortoba-GPL.txt`.
- **Weather & Geocoding Data:** Powered by [Open-Meteo.com](https://open-meteo.com/) under **CC BY 4.0**.
- **Libraries:** OkHttp & ZXing Core (**Apache License 2.0**), MapLibre Native (**BSD 2-Clause License**).