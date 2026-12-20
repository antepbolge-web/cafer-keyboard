// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sozle yazilan tarihi bulur: "yarın", "haftaya salı", "3 gün sonra". Metnin sonuna bakar. Turkce harfsiz yazim da olur.
 * Anlami iki turlu olabilirse iki tarih doner. Saf Java.
 */
public final class DatePhrase {
    /** Metnin sonundaki ifadenin uzunlugu (tarihle degistirilecek kisim). */
    public final int length;
    /** gg.aa.yyyy */
    public final List<String> dates;

    private DatePhrase(final int length, final List<String> dates) { this.length = length; this.dates = dates; }

    private static final String[] DAYS = { "pazartesi", "sali", "carsamba", "persembe", "cuma", "cumartesi", "pazar" };
    private static final List<String> NUMBERS = Arrays.asList("sifir", "bir", "iki", "uc", "dort", "bes", "alti", "yedi", "sekiz", "dokuz", "on");
    private static final String DAY = "(pazartesi|sali|carsamba|persembe|cumartesi|cuma|pazar)( gunu)?";
    private static final String START = "(?:^|[^\\p{L}\\p{N}])(";
    private static final Pattern SIMPLE = Pattern.compile(START + "evvelsi gun|obur gun|bugun|yarin|dun|haftaya bugun|haftaya|ay sonu|ay basi)$");
    private static final Pattern WEEKDAY = Pattern.compile(START + "(haftaya|gelecek hafta|onumuzdeki hafta|bu|onumuzdeki|gelecek|gecen) " + DAY + ")$");
    private static final Pattern NAMED_DAY = Pattern.compile(START + DAY.replace("?", "") + ")$");
    private static final Pattern COUNTED = Pattern.compile(START + "(\\d{1,3}|bir|iki|uc|dort|bes|alti|yedi|sekiz|dokuz|on) (gun|hafta|ay|yil) (sonra|once))$");

    /** @return metnin sonunda tarih ifadesi yoksa null */
    public static DatePhrase find(final CharSequence text, final Calendar today) {
        if (text == null || text.length() < 3) return null;
        final String t = fold(text.toString());
        Matcher m = SIMPLE.matcher(t);
        if (m.find()) {
            final Calendar d = (Calendar) today.clone();
            switch (m.group(1)) {
                case "bugun": break;
                case "yarin": d.add(Calendar.DATE, 1); break;
                case "dun": d.add(Calendar.DATE, -1); break;
                case "obur gun": d.add(Calendar.DATE, 2); break;
                case "evvelsi gun": d.add(Calendar.DATE, -2); break;
                case "ay sonu": d.set(Calendar.DATE, d.getActualMaximum(Calendar.DATE)); break;
                case "ay basi": d.set(Calendar.DATE, 1); d.add(Calendar.MONTH, 1); break;
                default: d.add(Calendar.DATE, 7);
            }
            return result(m.group(1), d);
        }
        m = COUNTED.matcher(t);
        if (m.find()) {
            final int spelled = NUMBERS.indexOf(m.group(2));
            final int count = (spelled > 0 ? spelled : Integer.parseInt(m.group(2))) * ("once".equals(m.group(4)) ? -1 : 1);
            final Calendar d = (Calendar) today.clone();
            switch (m.group(3)) {
                case "gun": d.add(Calendar.DATE, count); break;
                case "hafta": d.add(Calendar.DATE, 7 * count); break;
                case "ay": d.add(Calendar.MONTH, count); break;
                default: d.add(Calendar.YEAR, count);
            }
            return result(m.group(1), d);
        }
        final int now = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7; // pazartesi 0
        m = WEEKDAY.matcher(t);
        if (m.find()) {
            final int day = Arrays.asList(DAYS).indexOf(m.group(3));
            final int next = day > now ? day - now : day - now + 7; // bundan sonraki ilk
            final String which = m.group(2);
            if (which.equals("gecen")) return result(m.group(1), plus(today, next - 7 == 0 ? -7 : next - 7));
            if (which.equals("bu")) return result(m.group(1), plus(today, day == now ? 0 : next));
            if (which.equals("onumuzdeki") || which.equals("gelecek"))
                return day > now ? result(m.group(1), plus(today, next), plus(today, next + 7)) : result(m.group(1), plus(today, next));
            final int nextWeek = 7 - now + day; // gelecek takvim haftasi
            // pazar gunu "haftaya salı" oburgun mu, sonraki hafta mi: ikisi de gosterilir
            return nextWeek <= 3 ? result(m.group(1), plus(today, nextWeek), plus(today, nextWeek + 7)) : result(m.group(1), plus(today, nextWeek));
        }
        m = NAMED_DAY.matcher(t);
        if (m.find()) {
            final int day = Arrays.asList(DAYS).indexOf(m.group(2));
            return result(m.group(1), plus(today, day > now ? day - now : day - now + 7));
        }
        return null;
    }

    private static Calendar plus(final Calendar today, final int days) {
        final Calendar d = (Calendar) today.clone();
        d.add(Calendar.DATE, days);
        return d;
    }

    private static DatePhrase result(final String phrase, final Calendar... days) {
        final List<String> dates = new ArrayList<>();
        for (final Calendar d : days) dates.add(String.format(Locale.ROOT, "%02d.%02d.%04d",
                d.get(Calendar.DATE), d.get(Calendar.MONTH) + 1, d.get(Calendar.YEAR)));
        return new DatePhrase(phrase.length(), dates);
    }

    /** Kucuk harf, Turkce harfsiz; uzunluk degismez. */
    private static String fold(final String s) {
        final StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            final char c = s.charAt(i);
            final int at = "çğıöşüÇĞİIÖŞÜ".indexOf(c);
            b.append(at >= 0 ? "cgiosucgiiosu".charAt(at) : Character.toLowerCase(c));
        }
        return b.toString();
    }
}
