// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Kirmizi Kalem: bir metnin butun yazim hatalarini bulur, internetsiz. Kelime duzeltmesi TurkishCorrector'dan gelir;
 * burada metne ozgu isler eklenir: cumle basi buyuk harf, bitisik "mi / ki / de" ve konusma dili (gelicem).
 * Metni kendisi degistirmez; parcalari dondurur, karari kullanici verir. Saf Java: bilgisayarda da olculur.
 */
public final class RedPen {
    private RedPen() {}

    /** Metnin bir parcasi. fixed == null: dokunulmadi. doubt: iki turlu de dogru olabilir, kullaniciya sorulur. */
    public static final class Piece {
        public final String original;
        public final String fixed;
        public final boolean doubt;
        Piece(final String original, final String fixed, final boolean doubt) {
            this.original = original; this.fixed = fixed; this.doubt = doubt;
        }
    }

    private static final String VOWELS = "aeıioöuü";
    private static final String NARROW = "ıiuü";
    private static final Pattern ADDRESS = Pattern.compile(
            "[@#]|://|www\\.|\\.(com|net|org|tr|io|ai|gov|edu|dev|app|html?|pdf|apk|exe)\\b", Pattern.CASE_INSENSITIVE);

    /** Sozlukte dogruymus gibi duran ya da ekli bicime benzeyen bitisik yazimlar. */
    private static final Map<String, String> SPLIT = map(
            "yada", "ya da", "varmı", "var mı", "varmi", "var mı", "yokmu", "yok mu", "ozaman", "o zaman", "hemde", "hem de",
            "benimde", "benim de", "seninde", "senin de", "bizimde", "bizim de", "sizinde", "sizin de",
            "banada", "bana da", "sanada", "sana da", "bizede", "bize de", "sizede", "size de", "onada", "ona da",
            "benide", "beni de", "senide", "seni de", "onuda", "onu da", "bunuda", "bunu da", "şunuda", "şunu da",
            "yinede", "yine de", "dahada", "daha da", "gerçektende", "gerçekten de", "okadar", "o kadar", "bukadar", "bu kadar",
            "nekadar", "ne kadar", "demekki", "demek ki", "öyleki", "öyle ki", "değilki", "değil ki", "yeterki", "yeter ki");

    /** Konusma dili; yalniz yazi diline cevrilirken. */
    private static final Map<String, String> SPOKEN = map(
            "napıyorsun", "ne yapıyorsun", "napıyosun", "ne yapıyorsun", "napiyorsun", "ne yapıyorsun");

    /** Iki yazim da dogru olabilir: "bende kaldi" / "ben de geldim". */
    private static final Map<String, String> DOUBT = map(
            "bende", "ben de", "sende", "sen de", "bizde", "biz de", "sizde", "siz de", "oda", "o da", "buda", "bu da",
            "şuda", "şu da", "birde", "bir de", "onlarda", "onlar da", "bunlarda", "bunlar da");

    /** Sonundaki nokta cumleyi bitirmeyen kisaltmalar. */
    private static final Set<String> ABBREVIATIONS = new HashSet<>(Arrays.asList(
            "dr", "prof", "doç", "av", "sn", "hz", "vb", "vs", "bkz", "örn", "no", "tel", "mah", "cad", "sok", "apt", "st", "yy", "age", "çev", "haz"));

    private static Map<String, String> map(final String... pairs) {
        final Map<String, String> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put(pairs[i], pairs[i + 1]);
        return m;
    }

    /** @param startsSentence metnin basi cumle basi mi (secim cumlenin ortasindan baslayabilir) */
    public static List<Piece> check(final String text, final boolean startsSentence, final TurkishCorrector.Lexicon dictionary) {
        final Map<String, Integer> cache = new HashMap<>();
        final TurkishCorrector.Lexicon lexicon = w -> {
            Integer f = cache.get(w);
            if (f == null) { f = dictionary.frequency(w); cache.put(w, f); }
            return f;
        };
        final boolean shouting = isShouting(text);
        final List<Piece> out = new ArrayList<>();
        final StringBuilder plain = new StringBuilder();
        boolean sentenceStart = startsSentence;
        boolean ended = false; // cumle sonu isareti goruldu, bosluk bekleniyor
        String lastWord = "";
        int i = 0;
        while (i < text.length()) {
            final char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                if (ended) { sentenceStart = true; ended = false; }
                plain.append(c);
                i++;
                continue;
            }
            if (i == 0 || Character.isWhitespace(text.charAt(i - 1))) { // adres, e-posta, etiket: hic dokunma
                int end = i;
                while (end < text.length() && !Character.isWhitespace(text.charAt(end))) end++;
                if (ADDRESS.matcher(text.substring(i, end)).find()) {
                    plain.append(text, i, end);
                    sentenceStart = false;
                    i = end;
                    continue;
                }
            }
            if (!Character.isLetterOrDigit(c)) {
                if (c == '!' || c == '?' || c == '…') ended = true;
                else if (c == '.') ended = !lastWord.isEmpty() && !ABBREVIATIONS.contains(lastWord) && !Character.isDigit(lastWord.charAt(0))
                        && (lastWord.length() > 1 || "o".equals(lastWord));
                plain.append(c);
                i++;
                continue;
            }
            int end = i;
            boolean letters = true;
            while (end < text.length() && isWordChar(text, end)) {
                if (!Character.isLetter(text.charAt(end))) letters = false;
                end++;
            }
            final String token = text.substring(i, end);
            ended = false;
            lastWord = token.toLowerCase(TurkishCorrector.TR);
            i = end;
            final Piece piece = letters ? checkWord(token, sentenceStart, shouting, lexicon) : null;
            sentenceStart = false;
            if (piece == null) { plain.append(token); continue; }
            if (plain.length() > 0) { out.add(new Piece(plain.toString(), null, false)); plain.setLength(0); }
            out.add(piece);
        }
        if (plain.length() > 0) out.add(new Piece(plain.toString(), null, false));
        return out;
    }

    /** Kesme isareti, rakam ve alt cizgi kelimenin parcasidir; oyle kelimelere (Ahmet'in, 5kg) dokunulmaz. */
    private static boolean isWordChar(final String text, final int at) {
        final char c = text.charAt(at);
        if (Character.isLetterOrDigit(c) || c == '_' || Character.getType(c) == Character.NON_SPACING_MARK) return true;
        return (c == '\'' || c == '’') && at + 1 < text.length() && Character.isLetter(text.charAt(at + 1));
    }

    private static boolean isShouting(final String text) {
        int upper = 0, lower = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isUpperCase(text.charAt(i))) upper++;
            else if (Character.isLowerCase(text.charAt(i))) lower++;
        }
        return upper > 8 && upper > 3 * lower;
    }

    private static Piece checkWord(final String token, final boolean sentenceStart, final boolean shouting,
            final TurkishCorrector.Lexicon lexicon) {
        final String w = token.toLowerCase(TurkishCorrector.TR);
        final boolean firstUpper = Character.isUpperCase(token.charAt(0));
        final boolean allUpper = token.length() > 1 && token.equals(token.toUpperCase(TurkishCorrector.TR));
        final boolean mixed = !allUpper && !token.substring(1).equals(w.substring(1)); // iPhone, PanoHafiza
        if (mixed || allUpper && !shouting) return null; // kisaltma: TDK, APK
        final String doubt = DOUBT.get(w);
        String word = doubt != null || lexicon.frequency(w) == 255 ? null : fixWord(w, firstUpper && !sentenceStart && !shouting, lexicon);
        if (doubt != null) return new Piece(token, shape(doubt, firstUpper || sentenceStart, allUpper), true);
        if (word == null) word = w;
        final String fixed = shape(word, firstUpper || sentenceStart, allUpper);
        return fixed.equals(token) ? null : new Piece(token, fixed, false);
    }

    private static String shape(final String word, final boolean capital, final boolean upper) {
        if (upper) return word.toUpperCase(TurkishCorrector.TR);
        return capital ? word.substring(0, 1).toUpperCase(TurkishCorrector.TR) + word.substring(1) : word;
    }

    /** Kucuk harfli kelimenin dogrusu, degismeyecekse null. */
    private static String fixWord(final String w, final boolean looksLikeName, final TurkishCorrector.Lexicon lexicon) {
        if (w.length() < 2) return null;
        final String rewritten = rewrite(w, looksLikeName, true, lexicon);
        if (rewritten != null) return rewritten;
        final TurkishCorrector.Result result = TurkishCorrector.correct(w, looksLikeName, lexicon);
        final String loose = looseParticle(w, looksLikeName, true, result, lexicon);
        if (loose != null) return loose;
        return result.action == TurkishCorrector.Action.REPLACE ? result.word : null;
    }

    // ---- yazarken de kullanilan kurallar (TurkishSuggestions) ----

    /** "bende" gibi iki turlu de dogru olabilen kelimenin ayri yazimi, degilse null. */
    static String doubtful(final String w) { return DOUBT.get(w); }

    /**
     * Kelime duzeltmesinden once bakilir: kesin ayri yazilanlar (yada, geliyormusun) ve istenirse yazi dili (yapıcam).
     * @param spoken konusma dili yazi diline cevrilsin mi; kapaliyken "biliyomusun" yalniz ayrilir: "biliyo musun"
     */
    static String rewrite(final String w, final boolean looksLikeName, final boolean spoken, final TurkishCorrector.Lexicon lexicon) {
        if (w.length() < 2) return null;
        final String split = SPLIT.get(w);
        if (split != null) return split;
        if (spoken && SPOKEN.containsKey(w)) return SPOKEN.get(w);
        if (looksLikeName) return null;
        if (spoken) {
            final String written = writtenForm(w, lexicon);
            if (written != null) return written;
        }
        return lexicon.frequency(w) < 0 ? particle(w, true, spoken, lexicon) : null;
    }

    /** Kelime duzeltmesi daha iyi bir karsilik bulamadiysa (arasindaki → arasındaki) taninmayan kelimenin sonundaki mi/ki. */
    static String looseParticle(final String w, final boolean looksLikeName, final boolean spoken,
            final TurkishCorrector.Result result, final TurkishCorrector.Lexicon lexicon) {
        if (looksLikeName || lexicon.frequency(w) >= 0 || sameLetters(result.word, w) || TurkishCorrector.isKnown(w, lexicon)) return null;
        return particle(w, false, spoken, lexicon);
    }

    // ---- konusma dili -> yazi dili ----

    /** yapıcam → yapacağım, geliyom → geliyorum, gidiyoz → gidiyoruz; fiil degilse null. */
    static String writtenForm(final String w, final TurkishCorrector.Lexicon lexicon) {
        if (w.length() < 5 || lexicon.frequency(w) >= 0) return null;
        final int yo = w.lastIndexOf("yo");
        if (yo >= 2 && NARROW.indexOf(w.charAt(yo - 1)) >= 0) {
            final String rest = w.substring(yo + 2);
            final String full = rest.isEmpty() ? "r" : rest.equals("m") ? "rum" : rest.equals("n") ? "rsun" : rest.equals("z") ? "ruz"
                    : rest.equals("sun") ? "rsun" : rest.equals("sunuz") ? "rsunuz" : rest.equals("lar") ? "rlar" : null;
            if (full == null) return null;
            final String stem = w.substring(0, yo - 1);
            return knownVerb(stem + harmonize("ı", stem) + "yo" + full, lexicon); // söyliyom → söylüyorum
        }
        final String[][] endings = { { "cam", "cağım" }, { "cem", "ceğim" }, { "caz", "cağız" }, { "cez", "ceğiz" },
                { "can", "caksın" }, { "cen", "ceksin" } };
        for (final String[] e : endings) {
            if (!w.endsWith(e[0])) continue;
            String stem = w.substring(0, w.length() - 3);
            final char last = stem.charAt(stem.length() - 1);
            final boolean narrow = NARROW.indexOf(last) >= 0;
            if (!narrow && last != 'y') return null; // hocam, amcam
            if (narrow) stem = stem.substring(0, stem.length() - 1);
            if (stem.length() < 2) return null;
            final char a = e[0].charAt(1);
            if (stem.endsWith("y") && stem.length() >= 3) { // başlıy(ı)cam: unlu daralmis
                final char v = stem.charAt(stem.length() - 2);
                if (NARROW.indexOf(v) >= 0) {
                    final String wide = knownVerb(stem.substring(0, stem.length() - 2) + a + "y" + a + e[1], lexicon);
                    if (wide != null) return wide;
                }
            }
            final String closed = knownVerb(stem + a + e[1], lexicon);
            return closed != null || !narrow ? closed : knownVerb(stem + a + "y" + a + e[1], lexicon); // söylicem → söyleyeceğim
        }
        return null;
    }

    private static String knownVerb(final String word, final TurkishCorrector.Lexicon lexicon) {
        if (TurkishCorrector.isKnown(word, lexicon)) return word;
        final String variant = TurkishCorrector.correct(word, false, lexicon).word; // calisicam → calışacağım → çalışacağım
        return sameLetters(variant, word) ? variant : null;
    }

    /** Yalniz Turkce harfleri farkli mi (yarin / yarın). */
    private static boolean sameLetters(final String a, final String b) {
        return a != null && a.length() == b.length() && plain(a).equals(plain(b));
    }

    private static String plain(final String s) {
        return s.replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i').replace('ö', 'o').replace('ş', 's').replace('ü', 'u');
    }

    // ---- bitisik yazilan mi, ki, de ----

    private static final Pattern QUESTION = Pattern.compile("m[ıiuü](s[ıiuü]n([ıiuü]z)?|y[ıiuü][mz]|yd[ıiuü][mnk]?|ym[ıiuü]ş)?");

    /** Cekimi bitmis fiil: geldi, geliyorum, gelmiş, gelecek. Arkasindan gelen mi/ki/de ek olamaz, ayri yazilir. */
    private static final Pattern FINITE = Pattern.compile(".*(yor(um|uz|lar|sun)?|[dt][ıiuü][mk]?|m[ıiuü]ş|[ae]c[ae]k)");

    private static boolean isFinite(final String word, final TurkishCorrector.Lexicon lexicon) {
        return !word.equals("kaydı") && !word.equals("yedi") && FINITE.matcher(word).matches() && TurkishCorrector.isVerbForm(word, lexicon);
    }

    /** @param onlySure yalniz kesin olanlar: bitmis fiilden sonra ya da kisi ekli soru (gelirmisin); evimi, sendeki kalir */
    private static String particle(final String w, final boolean onlySure, final boolean spoken, final TurkishCorrector.Lexicon lexicon) {
        for (int cut = w.length() - 2; cut >= 3; cut--) {
            if (w.charAt(cut) != 'm' || !QUESTION.matcher(w.substring(cut)).matches()) continue;
            final String left = left(w.substring(0, cut), spoken, lexicon);
            if (left != null && (!onlySure || w.startsWith("s", cut + 2) || isFinite(left, lexicon))) return left + " " + harmonize(w.substring(cut), left);
        }
        final int cut = w.length() - 2;
        if (cut < 4) return null;
        final String tail = w.substring(cut);
        if (tail.equals("ki") || tail.equals("de") || tail.equals("da")) {
            final String left = left(w.substring(0, cut), spoken, lexicon);
            // "-de" yalniz bitmis fiilden sonra kesin ayridir (geldide); isimde bulunma eki olabilir
            if (left != null && (tail.equals("ki") && !onlySure
                    || isFinite(left, lexicon) && (tail.equals("ki") || !left.endsWith("m") || left.endsWith("yorum"))))
                return left + " " + (tail.equals("ki") ? tail : harmonizeWide(left));
        }
        return null;
    }

    /** Parcacigin solunda kalan kelimenin dogrusu; taninan bir kelime degilse null. */
    private static String left(final String word, final boolean spoken, final TurkishCorrector.Lexicon lexicon) {
        final String written = writtenForm(word, lexicon);
        if (written != null) return spoken ? written : word;
        final int f = lexicon.frequency(word);
        if (f >= (word.length() == 3 ? 110 : 75) || word.length() > 3 && f < 0 && TurkishCorrector.isKnown(word, lexicon)) return word;
        final String variant = TurkishCorrector.correct(word, false, lexicon).word;
        return sameLetters(variant, word) ? variant : null;
    }

    private static char lastVowel(final String word) {
        for (int i = word.length() - 1; i >= 0; i--) if (VOWELS.indexOf(word.charAt(i)) >= 0) return word.charAt(i);
        return 'a';
    }

    private static String harmonize(final String particle, final String left) {
        final char v = lastVowel(left);
        final char n = "aı".indexOf(v) >= 0 ? 'ı' : "ei".indexOf(v) >= 0 ? 'i' : "ou".indexOf(v) >= 0 ? 'u' : 'ü';
        final StringBuilder s = new StringBuilder(particle);
        for (int i = 0; i < s.length(); i++) if (NARROW.indexOf(s.charAt(i)) >= 0) s.setCharAt(i, n);
        return s.toString();
    }

    private static String harmonizeWide(final String left) {
        return "eiöü".indexOf(lastVowel(left)) >= 0 ? "de" : "da";
    }
}
