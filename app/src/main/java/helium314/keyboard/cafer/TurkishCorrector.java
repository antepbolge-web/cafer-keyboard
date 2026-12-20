// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Turkce yazim duzeltmesi; internetsiz, yalniz telefondaki sozluge bakar. HeliBoard'un kendi duzeltmesinin
 * ustune dort is ekler: Turkce harf onarimi (guzel), ekli dogru kelimeyi koruma (yurttakilerden),
 * tek harf hatasi (gelyiorum) ve bitisik yazilmis iki kelime (bugünhava).
 * Android'e bagli degildir: gercek sozlukle bilgisayarda da olculebilsin diye saf Java.
 */
public final class TurkishCorrector {
    private TurkishCorrector() {}

    /** Kelimenin sikligi (0-255), sozlukte yoksa -1. Kelime kucuk harfle sorulur. */
    public interface Lexicon { int frequency(String word); }

    public enum Action {
        /** Karar HeliBoard'un. */ NONE,
        /** Kelime dogru gorunuyor: duzeltme yapma. */ KEEP,
        /** word ile degistir. */ REPLACE
    }

    public static final class Result {
        public final Action action;
        public final String word;
        Result(final Action action, final String word) { this.action = action; this.word = word; }
    }

    public static final Locale TR = new Locale("tr");
    private static final Result NONE = new Result(Action.NONE, null);
    private static final Result KEEP = new Result(Action.KEEP, null);

    private static final String VOWELS = "aeıioöuü";
    private static final String LETTERS = "abcçdefgğhıijklmnoöprsştuüvyz";
    private static final String[] ROWS = { "qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç" };
    private static final int MAX_VARIANT_LETTERS = 8;

    /** Sozlukte dogruymus gibi duran ya da tek harfle bulunamayan, sik yapilan yanlislar (TDK yazimi). */
    private static final Map<String, String> COMMON = new HashMap<>();
    static {
        final String[] pairs = {
            "herkez", "herkes", "yanlız", "yalnız", "yanliz", "yalnız", "yalnış", "yanlış", "yalnis", "yanlış",
            "birşey", "bir şey", "birsey", "bir şey", "herşey", "her şey", "hersey", "her şey",
            "hiçbirşey", "hiçbir şey", "hicbirsey", "hiçbir şey", "birşeyler", "bir şeyler", "herşeyi", "her şeyi",
            "hergün", "her gün", "hergun", "her gün", "birsürü", "bir sürü", "pekçok", "pek çok", "birdaha", "bir daha",
            "arasıra", "ara sıra", "tabiki", "tabii ki", "tabikide", "tabii ki de", "hoşçakal", "hoşça kal",
            "hoşçakalın", "hoşça kalın", "şöför", "şoför", "şöfor", "şoför", "süpriz", "sürpriz", "supriz", "sürpriz",
            "orjinal", "orijinal", "malesef", "maalesef", "mahlesef", "maalesef", "egzos", "egzoz",
            "eşortman", "eşofman", "döküman", "doküman", "insiyatif", "inisiyatif", "klavuz", "kılavuz",
            "entellektüel", "entelektüel", "aferim", "aferin", "muhattap", "muhatap", "laboratuar", "laboratuvar",
            "stajer", "stajyer", "antreman", "antrenman", "sezeryan", "sezaryen", "kirbit", "kibrit", "kiprik", "kirpik",
        };
        for (int i = 0; i < pairs.length; i += 2) COMMON.put(pairs[i], pairs[i + 1]);
    }

    /** 2014 tarihli sozlukte olmayan ama dogru kelimeler; ekli halleri de korunur. */
    private static final Set<String> EXTRA = new HashSet<>(Arrays.asList(
            "selamün", "aleyküm", "aleykümselam", "mektubat", "mektubatı", "rabbani", "hatme", "sahi",
            "excel", "word", "whatsapp", "youtube", "instagram", "google", "gmail", "chrome", "android", "claude",
            "chatgpt", "xiaomi", "redmi", "apk", "pdf", "wifi", "uygulama", "abicim", "hocam"));

    /** Yanina bitisik yazilabilen kisa kelimeler; bunun disinda 2-3 harfli parca bolunmez (kutu un, yaz unda). */
    private static final Set<String> SHORT_WORDS = new HashSet<>(Arrays.asList(
            "ve", "bu", "şu", "mi", "mı", "mu", "mü", "bir", "çok", "iyi", "var", "yok", "gel", "şey", "ama",
            "her", "hiç", "ben", "sen", "biz", "siz", "gün", "niye", "ile", "için"));

    /**
     * @param typed yazilan kelime (buyuk/kucuk harf fark etmez)
     * @param looksLikeName kullanici ilk harfi kendisi buyuttu: ozel ad olabilir, yalniz harf onarimi yapilir
     */
    public static Result correct(final String typed, final boolean looksLikeName, final Lexicon dictionary) {
        final Lexicon lexicon = word -> Math.max(dictionary.frequency(word), EXTRA.contains(word) ? 100 : -1);
        final String w = typed.toLowerCase(TR);
        if (w.length() < 2 || w.length() > 30) return NONE;
        for (int i = 0; i < w.length(); i++) if (!Character.isLetter(w.charAt(i))) return NONE;

        final int own = lexicon.frequency(w);
        if (own == 255) return KEEP; // kullanicinin kendi sozlugu
        final String common = COMMON.get(w);
        if (common != null) return new Result(Action.REPLACE, common);

        final String variant = bestVariant(w, lexicon);
        final int variantFrequency = variant == null ? -1 : lexicon.frequency(variant);
        if (own >= 0) {
            // "yarin" sozlukte var ama "yarın" cok daha sik: yalniz seyrek ve Turkce harfsiz yazimda degistir
            if (w.length() >= 4 && own < 75 && variantFrequency >= 95 && variantFrequency >= own + 30 && isPlain(w))
                return new Result(Action.REPLACE, variant);
            return NONE;
        }
        final boolean correctForm = isInflected(w, lexicon);
        // "donduk" da dogru bir bicim: ancak karsiligi cok sik ise degistir
        if (variantFrequency >= (correctForm ? 90 : w.length() <= 3 ? 100 : w.length() == 4 ? 80 : 50))
            return new Result(Action.REPLACE, variant);
        if (correctForm) return KEEP;
        final String inflected = bestInflectedVariant(w, lexicon);
        if (inflected != null) return new Result(Action.REPLACE, inflected);
        final String future = futureTense(w, lexicon);
        if (future != null) return new Result(Action.REPLACE, future);
        if (looksLikeName) return KEEP;

        final Best near = bestNeighbour(w, lexicon);
        if (near != null && near.score >= 85) return new Result(Action.REPLACE, near.word);
        final String split = bestSplit(w, lexicon);
        if (split != null) return new Result(Action.REPLACE, split);
        return near != null ? new Result(Action.REPLACE, near.word) : NONE;
    }

    /** Sozlukte olan ya da kurala uygun ek almis kelime. Kucuk harfle sorulur. */
    static boolean isKnown(final String w, final Lexicon dictionary) {
        return EXTRA.contains(w) || dictionary.frequency(w) >= 0 || w.length() > 2 && isInflected(w, dictionary);
    }

    /** geldi, gelir, gelmiş gibi bir fiil cekimi mi (kok, mastari sozlukte olan her sey). */
    static boolean isVerbForm(final String w, final Lexicon lexicon) {
        for (int cut = w.length() - 1; cut >= 2; cut--)
            if (infinitive(w.substring(0, cut), lexicon) >= 60 && verbMatches(w, cut, 0, 0)) return true;
        return false;
    }

    // ---- Turkce harf onarimi ----

    private static char twin(final char c) {
        switch (c) {
            case 'c': return 'ç'; case 'ç': return 'c';
            case 'g': return 'ğ'; case 'ğ': return 'g';
            case 'i': return 'ı'; case 'ı': return 'i';
            case 'o': return 'ö'; case 'ö': return 'o';
            case 's': return 'ş'; case 'ş': return 's';
            case 'u': return 'ü'; case 'ü': return 'u';
            default: return 0;
        }
    }

    private static boolean isPlain(final String w) {
        for (int i = 0; i < w.length(); i++) if ("çğıöşü".indexOf(w.charAt(i)) >= 0) return false;
        return true;
    }

    private interface Scorer { int score(String word); }

    private static String bestVariant(final String w, final Lexicon lexicon) {
        return best(w, lexicon::frequency);
    }

    private static String bestInflectedVariant(final String w, final Lexicon lexicon) {
        return best(w, v -> inflectedScore(v, lexicon));
    }

    private static String best(final String w, final Scorer scorer) {
        final int[] at = new int[MAX_VARIANT_LETTERS];
        int n = 0;
        for (int i = 0; i < w.length(); i++) {
            // kullanici ç ğ ö ş ü yazdiysa bilerek yazmistir; ı/i yan yana, iki yone de bakilir
            if (twin(w.charAt(i)) == 0 || "çğöşü".indexOf(w.charAt(i)) >= 0) continue;
            if (n == MAX_VARIANT_LETTERS) return null;
            at[n++] = i;
        }
        String best = null;
        int bestScore = -1;
        final char[] chars = w.toCharArray();
        for (int mask = 1; mask < (1 << n); mask++) {
            for (int b = 0; b < n; b++) {
                final char c = w.charAt(at[b]);
                chars[at[b]] = (mask & (1 << b)) != 0 ? twin(c) : c;
            }
            final String v = new String(chars);
            final int score = scorer.score(v);
            if (score > bestScore) { bestScore = score; best = v; }
        }
        return bestScore < 0 ? null : best;
    }

    // ---- ekli kelime ----

    /** A: a/e, I: ı/i/u/ü, D: d/t, C: c/ç; parantezli harf yalniz unluden sonra; rakam = sira (kucukten buyuge). */
    private static final String[][] SUFFIXES = {
        { "1", "lI", "lIk", "sIz", "CI", "lIğ", "CIlIk" },
        { "2", "lAr" },
        { "3", "*Im", "*In", "(s)I", "*ImIz", "*InIz" },
        { "4", "(y)I", "(y)A", "DA", "DAn", "*nIn", "nI", "nA", "nDA", "nDAn", "(y)lA", "cA" },
        { "5", "ki" },
        { "6", "DIr", "(y)DI", "(y)DIm", "(y)DIk", "(y)DIlAr", "(y)mIş", "(y)sA", "(y)ken", "yIz", "sInIz" },
    };

    /** Fiil ekleri; kok, mastari (-mak/-mek) sozlukte olan her seydir. "+" = arkasindan isim eki gelebilir. */
    private static final String[][] VERB_SUFFIXES = {
        { "1", "mA", "(y)AmA", "(y)AbIl", "*Il", "*In", "DIr", "t", "*Iş" },
        { "2", "DIm", "DIn", "DI", "DIk", "DInIz", "DIlAr", "mIş", "mIşIm", "mIşsIn", "mIşIz", "mIşsInIz", "mIşlAr",
               "*Iyor", "*Iyorum", "*Iyorsun", "*Iyoruz", "*Iyorsunuz", "*Iyorlar", "*Iyom", "*Iyon", "*Iyoz",
               "(y)AcAk", "(y)AcAğIm", "(y)AcAksIn", "(y)AcAğIz", "(y)AcAksInIz", "(y)AcAklAr", "(y)IcAm", "(y)IcAz",
               "*Ir", "*IrIm", "*IrsIn", "*IrIz", "*IrsInIz", "*IrlAr", "Ar", "ArIm", "ArsIn", "ArIz", "ArsInIz", "ArlAr",
               "z", "zsIn", "zsInIz", "zlAr", "m", "yIz", "mAz", "mAm", "mAzsIn", "mAyIz", "mAzsInIz", "mAzlAr",
               "mAlI", "mAlIyIm", "mAlIsIn", "mAlIyIz", "mAlIsInIz", "mAlIlAr", "sAm", "sAn", "sA", "sAk", "sAnIz", "sAlAr",
               "sIn", "sInlAr", "(y)In", "(y)InIz", "(y)AyIm", "(y)AlIm", "(y)Ip", "(y)ArAk", "(y)IncA", "mAdAn",
               "mAktA", "mAktAdIr", "mAktAydI", "mAktAdIrlAr", "mAksIzIn", "DIkçA" },
        { "3", "mA", "mAk", "(y)An", "DIk", "DIğ", "(y)AcAğ", "(y)Iş", "mAyA", "mAyI", "(y)IcI" },
    };

    private static boolean isInflected(final String w, final Lexicon lexicon) {
        return inflectedScore(w, lexicon) >= 0;
    }

    /** Kok sozlukte ve kalan kisim kurala uygun eklerse kokun sikligi, degilse -1. */
    private static int inflectedScore(final String w, final Lexicon lexicon) {
        for (int cut = w.length() - 1; cut >= 2; cut--) {
            final String stem = w.substring(0, cut);
            final int f = stemFrequency(stem, w.charAt(cut), lexicon);
            if (f >= (cut == 2 ? 130 : cut == 3 ? 90 : 60) && suffixesMatch(w, cut, 0, 0)) return f;
        }
        for (int cut = w.length() - 1; cut >= 2; cut--) {
            final String root = w.substring(0, cut);
            int f = infinitive(root, lexicon);
            // gid-iyor, ed-en: kok git-, et-; basl-ıyor: kok basla-, gel-me-yor degil gel-mi-yor
            if (f < 0 && VOWELS.indexOf(w.charAt(cut)) >= 0) {
                if (root.endsWith("d")) f = infinitive(root.substring(0, cut - 1) + "t", lexicon);
                if (f < 0 && w.startsWith("yor", cut + 1)) f = Math.max(infinitive(root + "a", lexicon), infinitive(root + "e", lexicon));
            }
            if (f >= 60 && verbMatches(w, cut, 0, 0)) return f;
        }
        return -1;
    }

    private static int infinitive(final String root, final Lexicon lexicon) {
        char last = 0;
        for (int i = root.length() - 1; i >= 0 && last == 0; i--)
            if (VOWELS.indexOf(root.charAt(i)) >= 0) last = root.charAt(i);
        return last == 0 ? -1 : lexicon.frequency(root + ("eiöü".indexOf(last) >= 0 ? "mek" : "mak"));
    }

    private static boolean verbMatches(final String w, final int from, final int rank, final int depth) {
        for (final String[] group : VERB_SUFFIXES) {
            final int r = group[0].charAt(0) - '0';
            if (r <= rank) continue;
            for (int s = 1; s < group.length; s++) {
                final int end = matchSuffix(w, from, group[s]);
                if (end < 0) continue;
                if (r == 1) { // olumsuz ve yeterlik: gel-me-di, yap-a-ma-dı, gel-mi-yor
                    if (end < w.length() && verbMatches(w, end, depth + 1 == 3 ? 1 : 0, depth + 1)) return true;
                } else if (r == 2) {
                    if (end == w.length() || suffixesMatch(w, end, 5, 2)) return true;
                } else if (end == w.length() ? !group[s].endsWith("ğ") : suffixesMatch(w, end, 1, 1)) return true;
            }
        }
        // gelmiyor: olumsuzluk ekinin unlusu daralir
        return rank == 0 && w.charAt(from) == 'm' && from + 2 <= w.length() && w.startsWith("yor", from + 2)
                && matchSuffix(w, from, "mIyor") > 0 && personAfterYor(w.substring(from + 5));
    }

    private static boolean personAfterYor(final String rest) {
        return Arrays.asList("", "um", "sun", "uz", "sunuz", "lar", "du", "dum", "dun", "duk", "dunuz", "lardı", "muş", "sa", "dur").contains(rest);
    }

    private static int stemFrequency(final String stem, final char next, final Lexicon lexicon) {
        final int f = lexicon.frequency(stem);
        if (f >= 0 || VOWELS.indexOf(next) < 0) return f;
        final int last = stem.length() - 1;
        final int i = "bcdğ".indexOf(stem.charAt(last)); // kitab-ı, ağac-ı, kanad-ı, çocuğ-u
        return i < 0 ? -1 : lexicon.frequency(stem.substring(0, last) + "pçtk".charAt(i));
    }

    private static boolean suffixesMatch(final String w, final int from, final int rank, final int depth) {
        if (from == w.length()) return true;
        if (depth == 4) return false;
        for (final String[] group : SUFFIXES) {
            final int r = group[0].charAt(0) - '0';
            if (r <= rank) continue;
            for (int s = 1; s < group.length; s++) {
                final int end = matchSuffix(w, from, group[s]);
                // "-ki"den sonra yeniden cogul ve hal eki gelir: yurttakilerden
                if (end > 0 && suffixesMatch(w, end, r == 5 ? 1 : r, depth + 1)) return true;
            }
        }
        return false;
    }

    /** Ek, w'nin from konumunda unlu ve unsuz uyumuyla duruyorsa bittigi yer, yoksa -1. */
    private static int matchSuffix(final String w, final int from, final String suffix) {
        final char before = w.charAt(from - 1);
        final boolean afterVowel = VOWELS.indexOf(before) >= 0;
        char lastVowel = 0;
        for (int i = from - 1; i >= 0 && lastVowel == 0; i--)
            if (VOWELS.indexOf(w.charAt(i)) >= 0) lastVowel = w.charAt(i);
        if (lastVowel == 0) return -1;
        // zamir n'si yalniz iyelikten (ı i u ü) ya da -ki'den sonra gelir: evi-ni, evdeki-nden
        if (suffix.charAt(0) == 'n' && "ıiuü".indexOf(before) < 0) return -1;
        if (afterVowel && suffix.charAt(0) == 'A') return -1;
        int at = from;
        int i = 0;
        if (suffix.charAt(0) == '(') { // (y)I: unluden sonra y-
            if (afterVowel) {
                if (at >= w.length() || w.charAt(at) != suffix.charAt(1)) return -1;
                at++;
            }
            i = 3;
        } else if (suffix.charAt(0) == '*') { // *Im: unluden sonra ekin ilk unlusu duser; *nIn: unsuzden sonra n duser
            final boolean startsWithVowel = suffix.charAt(1) == 'I';
            i = startsWithVowel == afterVowel ? 2 : 1;
        }
        for (; i < suffix.length(); i++, at++) {
            if (at >= w.length()) return -1;
            final char c = w.charAt(at);
            final char p = suffix.charAt(i);
            final char previous = w.charAt(at - 1);
            final boolean front = "eiöü".indexOf(lastVowel) >= 0;
            final boolean round = "oöuü".indexOf(lastVowel) >= 0;
            final boolean voiceless = "fstkçşhp".indexOf(previous) >= 0;
            final char expected;
            switch (p) {
                case 'A': expected = front ? 'e' : 'a'; break;
                case 'I': expected = front ? (round ? 'ü' : 'i') : (round ? 'u' : 'ı'); break;
                case 'D': expected = voiceless ? 't' : 'd'; break;
                case 'C': expected = voiceless ? 'ç' : 'c'; break;
                default: expected = p;
            }
            if (c != expected) return -1;
            if (VOWELS.indexOf(c) >= 0) lastVowel = c;
        }
        return at;
    }

    /** "başlıyacak", "gelmiyecek": gelecek zamanda unlu daralmaz: başlayacak, gelmeyecek. */
    private static String futureTense(final String w, final Lexicon lexicon) {
        for (int i = 2; i + 4 < w.length(); i++) {
            if ("ıiuü".indexOf(w.charAt(i)) < 0) continue;
            final boolean back = w.startsWith("yaca", i + 1);
            if (!back && !w.startsWith("yece", i + 1)) continue;
            final String fixed = w.substring(0, i) + (back ? 'a' : 'e') + w.substring(i + 1);
            if (lexicon.frequency(fixed) >= 0 || isInflected(fixed, lexicon)) return fixed;
            final String variant = bestVariant(fixed, lexicon);
            return variant != null ? variant : bestInflectedVariant(fixed, lexicon);
        }
        return null;
    }

    // ---- bitisik iki kelime ----

    private static String bestSplit(final String w, final Lexicon lexicon) {
        if (w.length() < 6) return null;
        String best = null;
        int bestScore = -1;
        for (int cut = 2; cut <= w.length() - 2; cut++) {
            final int left = partFrequency(w.substring(0, cut), lexicon);
            if (left < 105) continue;
            final int right = partFrequency(w.substring(cut), lexicon);
            if (right < 105) continue;
            final int score = Math.min(left, right);
            if (score > bestScore) { bestScore = score; best = w.substring(0, cut) + " " + w.substring(cut); }
        }
        return best;
    }

    private static int partFrequency(final String part, final Lexicon lexicon) {
        return part.length() < 4 && !SHORT_WORDS.contains(part) ? -1 : lexicon.frequency(part);
    }

    // ---- tek harf hatasi ----

    private static Best bestNeighbour(final String w, final Lexicon lexicon) {
        final int n = w.length();
        if (n < 5) return null;
        final Best best = new Best(lexicon);
        for (int i = 0; i + 1 < n; i++) // harf yer degistirmis: gelyiorum
            if (w.charAt(i) != w.charAt(i + 1))
                best.offer(w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2), 0);
        for (int i = 0; i < n; i++) // fazla harf; ayni harf iki kez ise daha olasi
            best.offer(w.substring(0, i) + w.substring(i + 1), i > 0 && w.charAt(i) == w.charAt(i - 1) ? 0 : i == n - 1 || i == 0 ? 35 : 12);
        for (int l = 0; l < LETTERS.length(); l++) {
            final char c = LETTERS.charAt(l);
            for (int i = 0; i <= n; i++) // eksik harf: tşekkürler
                best.offer(w.substring(0, i) + c + w.substring(i), i == n || i == 0 ? 25 : 8);
            for (int i = 0; i < n; i++) // yanlis harf; yan tus daha olasi
                if (w.charAt(i) != c)
                    best.offer(w.substring(0, i) + c + w.substring(i + 1), (areNeighbours(w.charAt(i), c) ? 5 : 30) + (i == 0 || i == n - 1 ? 15 : 0));
        }
        return best.word != null && best.score >= 75 && best.score - best.second >= 12 ? best : null;
    }

    private static final class Best {
        final Lexicon lexicon;
        String word;
        int score = -1;
        int second = -1;
        Best(final Lexicon lexicon) { this.lexicon = lexicon; }
        void offer(final String candidate, final int penalty) {
            final int f = lexicon.frequency(candidate);
            if (f < 0) return;
            final int s = f - penalty;
            if (candidate.equals(word)) { score = Math.max(score, s); return; }
            if (s > score) { second = score; score = s; word = candidate; } else if (s > second) second = s;
        }
    }

    private static boolean areNeighbours(final char a, final char b) {
        for (int r = 0; r < ROWS.length; r++) {
            final int x = ROWS[r].indexOf(a);
            if (x < 0) continue;
            for (int q = Math.max(0, r - 1); q <= Math.min(ROWS.length - 1, r + 1); q++) {
                final int y = ROWS[q].indexOf(b);
                if (y >= 0 && Math.abs(x - y) <= 1) return true;
            }
        }
        return false;
    }
}
