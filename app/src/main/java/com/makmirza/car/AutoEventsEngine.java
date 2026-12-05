package com.makmirza.car;

import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AutoEventsEngine {

    public static class EventInfo {
        public final String badge;
        public final String title;
        public final long targetMillis;
        public final String formattedDate;
        public final boolean isOngoing;

        public EventInfo(String badge, String title, long targetMillis, String formattedDate, boolean isOngoing) {
            this.badge = badge;
            this.title = title;
            this.targetMillis = targetMillis;
            this.formattedDate = formattedDate;
            this.isOngoing = isOngoing;
        }
    }

    private static class BreakWindow {
        final String title;
        final long startMs;
        final long endMs;

        BreakWindow(String title, long startMs, long endMs) {
            this.title = title;
            this.startMs = startMs;
            this.endMs = endMs;
        }
    }

    // --- RIGHT POD: AUTOMATIC ISLAMIC CALENDAR COUNTDOWN (UMM AL-QURA) ---
    public static EventInfo getNextIslamicEvent() {
        long now = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy", new Locale("ar"));

        if (Build.VERSION.SDK_INT >= 24) {
            try {
                android.icu.util.ULocale umAlQura = android.icu.util.ULocale.forLanguageTag("ar-SA-u-ca-islamic-umalqura");
                android.icu.util.IslamicCalendar cur = new android.icu.util.IslamicCalendar(umAlQura);
                cur.setTimeInMillis(now);
                int hYear = cur.get(android.icu.util.Calendar.YEAR);

                int[][] milestones = {
                    {0, 1},   // Muharram 1
                    {0, 10},  // Ashura
                    {8, 1},   // Ramadan 1
                    {9, 1},   // Eid al-Fitr
                    {11, 9},  // Day of Arafah
                    {11, 10}  // Eid al-Adha
                };
                String[] names = {
                    "رأس السنة الهجرية",
                    "يوم عاشوراء",
                    "شهر رمضان المبارك",
                    "عيد الفطر المبارك",
                    "يوم عرفة",
                    "عيد الأضحى المبارك"
                };
                String[] hijriLabels = {
                    "١ محرم",
                    "١٠ محرم",
                    "١ رمضان",
                    "١ شوال",
                    "٩ ذو الحجة",
                    "١٠ ذو الحجة"
                };

                for (int y = hYear; y <= hYear + 1; y++) {
                    for (int i = 0; i < milestones.length; i++) {
                        long ms = hijriToMillis(umAlQura, y, milestones[i][0], milestones[i][1]);
                        if (ms > now) {
                            String dateText = hijriLabels[i] + " " + y + " هـ";
                            return new EventInfo("🌙 التقويم الهجري", names[i], ms, dateText, false);
                        }
                    }
                }
            } catch (Throwable ignored) { }
        }

        long fallbackMs = makeStart(2027, 2, 8);
        return new EventInfo("🌙 التقويم الهجري", "شهر رمضان المبارك", fallbackMs, sdf.format(new Date(fallbackMs)), false);
    }

    // --- LEFT POD: AUTOMATIC SAUDI MOE SCHOOL HOLIDAYS (2026-2027 OFFICIAL + AUTO NEXT YEARS) ---
    public static EventInfo getNextSaudiSchoolEvent(boolean isWesternRegion) {
        long now = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy", new Locale("ar"));
        List<BreakWindow> list = new ArrayList<BreakWindow>();

        // Official Saudi MOE Calendar 1448-1449 AH (2026-2027)
        if (isWesternRegion) {
            // Makkah, Jeddah, Madinah & Taif track
            list.add(new BreakWindow("إجازة اليوم الوطني ٩٦", makeStart(2026, 9, 23), makeEnd(2026, 9, 26)));
            list.add(new BreakWindow("إجازة إضافية مطوّلة", makeStart(2026, 10, 25), makeEnd(2026, 10, 25)));
            list.add(new BreakWindow("إجازة الخريف", makeStart(2026, 11, 20), makeEnd(2026, 11, 28)));
            list.add(new BreakWindow("إجازة منتصف العام", makeStart(2027, 1, 8), makeEnd(2027, 1, 16)));
            list.add(new BreakWindow("إجازة يوم التأسيس", makeStart(2027, 2, 19), makeEnd(2027, 2, 22)));
            list.add(new BreakWindow("إجازة عيد الفطر", makeStart(2027, 2, 26), makeEnd(2027, 3, 13)));
            list.add(new BreakWindow("إجازة عيد الأضحى", makeStart(2027, 4, 30), makeEnd(2027, 5, 22)));
            list.add(new BreakWindow("إجازة نهاية العام", makeStart(2027, 7, 1), makeEnd(2027, 8, 28)));
            list.add(new BreakWindow("بداية العام ١٤٤٩هـ", makeStart(2027, 8, 29), makeEnd(2027, 8, 29)));
        } else {
            // General KSA Regions track (includes all prolonged weekends)
            list.add(new BreakWindow("إجازة اليوم الوطني ٩٦", makeStart(2026, 9, 23), makeEnd(2026, 9, 26)));
            list.add(new BreakWindow("إجازة إضافية مطوّلة", makeStart(2026, 10, 25), makeEnd(2026, 10, 25)));
            list.add(new BreakWindow("إجازة الخريف المطوّلة", makeStart(2026, 11, 20), makeEnd(2026, 11, 29)));
            list.add(new BreakWindow("منتصف العام المطوّلة", makeStart(2027, 1, 7), makeEnd(2027, 1, 16)));
            list.add(new BreakWindow("إجازة يوم التأسيس", makeStart(2027, 2, 19), makeEnd(2027, 2, 22)));
            list.add(new BreakWindow("إجازة عيد الفطر", makeStart(2027, 2, 26), makeEnd(2027, 3, 13)));
            list.add(new BreakWindow("إجازة إضافية مطوّلة", makeStart(2027, 4, 9), makeEnd(2027, 4, 11)));
            list.add(new BreakWindow("إجازة عيد الأضحى", makeStart(2027, 5, 7), makeEnd(2027, 5, 22)));
            list.add(new BreakWindow("إجازة نهاية العام", makeStart(2027, 6, 24), makeEnd(2027, 8, 21)));
            list.add(new BreakWindow("بداية العام ١٤٤٩هـ", makeStart(2027, 8, 22), makeEnd(2027, 8, 22)));
        }

        // Auto-generated schedule for 2027-2028 and all future years after 1448 AH finishes
        Calendar calNow = Calendar.getInstance();
        int curYear = Math.max(2027, calNow.get(Calendar.YEAR));
        for (int y = curYear; y <= curYear + 1; y++) {
            if (y > 2027 || now > makeEnd(2027, 8, 29)) {
                list.add(new BreakWindow("إجازة اليوم الوطني", makeStart(y, 9, 23), makeEnd(y, 9, 24)));
                long novFri = nthWeekdayOfMonth(y, 11, Calendar.FRIDAY, 3);
                list.add(new BreakWindow("إجازة الخريف", novFri, novFri + 8L * 86400000L));
            }
            if (y >= 2028) {
                long janFri = nthWeekdayOfMonth(y, 1, Calendar.FRIDAY, 2);
                list.add(new BreakWindow("إجازة منتصف العام", janFri, janFri + 8L * 86400000L));
                list.add(new BreakWindow("إجازة يوم التأسيس", makeStart(y, 2, 22), makeEnd(y, 2, 22)));
                long juneEnd = nthWeekdayOfMonth(y, 6, Calendar.THURSDAY, 4);
                list.add(new BreakWindow("إجازة نهاية العام", juneEnd, makeEnd(y, 8, 20)));
                long augStart = nthWeekdayOfMonth(y, 8, Calendar.SUNDAY, 4);
                list.add(new BreakWindow("بداية العام الدراسي", augStart, augStart + 86399000L));
            }
        }

        // Add future dynamic Hijri Eid school breaks for 1449 AH onward
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                android.icu.util.ULocale umAlQura = android.icu.util.ULocale.forLanguageTag("ar-SA-u-ca-islamic-umalqura");
                android.icu.util.IslamicCalendar cur = new android.icu.util.IslamicCalendar(umAlQura);
                cur.setTimeInMillis(now);
                int hYear = Math.max(1449, cur.get(android.icu.util.Calendar.YEAR));
                for (int hy = hYear; hy <= hYear + 1; hy++) {
                    long fitrStart = hijriToMillis(umAlQura, hy, 8, 19);
                    list.add(new BreakWindow("إجازة عيد الفطر", fitrStart, fitrStart + 15L * 86400000L));
                    long adhaStart = isWesternRegion
                            ? hijriToMillis(umAlQura, hy, 10, 23)
                            : hijriToMillis(umAlQura, hy, 11, 1);
                    list.add(new BreakWindow("إجازة عيد الأضحى", adhaStart, adhaStart + 15L * 86400000L));
                }
            } catch (Throwable ignored) { }
        }

        Collections.sort(list, new Comparator<BreakWindow>() {
            @Override
            public int compare(BreakWindow a, BreakWindow b) {
                return Long.compare(a.startMs, b.startMs);
            }
        });

        String regionTag = isWesternRegion ? "🎒 تعليم الغربية" : "🎒 وزارة التعليم";

        for (BreakWindow bw : list) {
            if (now >= bw.startMs && now <= bw.endMs) {
                long returnMs = bw.endMs + 1000L;
                return new EventInfo(regionTag + " • جارية", bw.title, returnMs, "العودة " + sdf.format(new Date(returnMs)), true);
            }
            if (bw.startMs > now) {
                return new EventInfo(regionTag, bw.title, bw.startMs, sdf.format(new Date(bw.startMs)), false);
            }
        }

        long fallback = makeStart(curYear + 1, 9, 23);
        return new EventInfo(regionTag, "إجازة اليوم الوطني", fallback, sdf.format(new Date(fallback)), false);
    }

    private static long hijriToMillis(android.icu.util.ULocale locale, int hYear, int hMonth0, int hDay) {
        android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar(locale);
        ic.set(android.icu.util.Calendar.YEAR, hYear);
        ic.set(android.icu.util.Calendar.MONTH, hMonth0);
        ic.set(android.icu.util.Calendar.DAY_OF_MONTH, hDay);
        ic.set(android.icu.util.Calendar.HOUR_OF_DAY, 0);
        ic.set(android.icu.util.Calendar.MINUTE, 0);
        ic.set(android.icu.util.Calendar.SECOND, 0);
        ic.set(android.icu.util.Calendar.MILLISECOND, 0);
        return ic.getTimeInMillis();
    }

    private static long makeStart(int year, int month1, int day) {
        Calendar c = Calendar.getInstance();
        c.set(year, month1 - 1, day, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static long makeEnd(int year, int month1, int day) {
        Calendar c = Calendar.getInstance();
        c.set(year, month1 - 1, day, 23, 59, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTimeInMillis();
    }

    private static long nthWeekdayOfMonth(int year, int month1, int dayOfWeek, int nth) {
        Calendar c = Calendar.getInstance();
        c.set(year, month1 - 1, 1, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        int diff = (dayOfWeek - c.get(Calendar.DAY_OF_WEEK) + 7) % 7;
        c.add(Calendar.DAY_OF_MONTH, diff + (nth - 1) * 7);
        return c.getTimeInMillis();
    }
}
