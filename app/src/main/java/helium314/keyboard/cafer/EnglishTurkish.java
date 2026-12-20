// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Ingilizce kelimenin en bilinen Turkce karsiligi. Cekimli kelimede ("went", "cities") kok kelimeninki. Saf Java, telefonsuz denenir. */
public final class EnglishTurkish {
    private final Map<String, String> words;

    public EnglishTurkish(final Map<String, String> words) { this.words = words; }

    /** Satir basina "kelime TAB karsilik". */
    public static EnglishTurkish read(final InputStream in) throws IOException {
        final Map<String, String> map = new HashMap<>(40000);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                final int tab = line.indexOf('\t');
                if (tab > 0 && line.charAt(0) != '#') map.put(line.substring(0, tab), line.substring(tab + 1));
            }
        }
        return new EnglishTurkish(map);
    }

    /** Karsilik yoksa null. Cumle basi disinda buyuk harfle baslayan kelime ozel ad sayilir: cagiran vermez. */
    public String find(final String typed) {
        if (typed == null || typed.length() < 2) return null;
        final String word = typed.toLowerCase(Locale.ENGLISH);
        final String direct = words.get(word);
        if (direct != null) return direct.isEmpty() ? null : direct;
        final String irregular = IRREGULAR.get(word);
        if (irregular != null) return known(irregular);
        for (final String lemma : lemmas(word)) {
            final String turkish = known(lemma);
            if (turkish != null) return turkish;
        }
        return null;
    }

    private String known(final String word) {
        final String turkish = words.get(word);
        return turkish == null || turkish.isEmpty() ? null : turkish;
    }

    /** Olasi kokler, en guvenilirden baslayarak: "stopped" stop, "making" make, "cities" city. */
    static List<String> lemmas(final String w) {
        final List<String> out = new ArrayList<>();
        final int n = w.length();
        if (w.endsWith("'s")) out.add(w.substring(0, n - 2));
        else if (w.endsWith("ies") && n > 4) out.add(w.substring(0, n - 3) + "y");
        else if (w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") && !w.endsWith("is") && n > 3) {
            out.add(w.substring(0, n - 1));
            if (w.endsWith("es")) out.add(w.substring(0, n - 2));
        } else if (w.endsWith("ied") && n > 4) out.add(w.substring(0, n - 3) + "y");
        else if (w.endsWith("ed") && n > 4) stem(w.substring(0, n - 2), out);
        else if (w.endsWith("ing") && n > 5) stem(w.substring(0, n - 3), out);
        return out;
    }

    private static void stem(final String s, final List<String> out) {
        final int n = s.length();
        final boolean doubled = n > 2 && s.charAt(n - 1) == s.charAt(n - 2) && "bdgmnprtl".indexOf(s.charAt(n - 1)) >= 0;
        final boolean shortVowel = n > 2 && !isVowel(s.charAt(n - 1)) && isVowel(s.charAt(n - 2)) && !isVowel(s.charAt(n - 3));
        if (doubled) { out.add(s); out.add(s.substring(0, n - 1)); } // "called" call, "stopped" stop
        else if (shortVowel) { out.add(s + "e"); out.add(s); } // "making" make, "opened" open
        else { out.add(s); out.add(s + "e"); } // "worked" work, "changed" change
    }

    private static boolean isVowel(final char c) { return "aeiou".indexOf(c) >= 0; }

    private static final Map<String, String> IRREGULAR = new HashMap<>();
    static {
        final String all = "be:am are is was were been;have:has had;do:does did done;go:went gone goes;say:said;make:made;"
            + "get:got gotten;know:knew known;think:thought;take:took taken;see:saw seen;come:came;give:gave given;find:found;"
            + "tell:told;feel:felt;become:became;leave:left;bring:brought;begin:began begun;keep:kept;hold:held;write:wrote written;"
            + "stand:stood;hear:heard;mean:meant;meet:met;run:ran;pay:paid;sit:sat;speak:spoke spoken;lead:led;grow:grew grown;"
            + "lose:lost;fall:fell fallen;send:sent;build:built;understand:understood;draw:drew drawn;break:broke broken;spend:spent;"
            + "drive:drove driven;buy:bought;wear:wore worn;choose:chose chosen;eat:ate eaten;drink:drank drunk;sleep:slept;"
            + "teach:taught;catch:caught;fight:fought;seek:sought;sell:sold;win:won;forget:forgot forgotten;forgive:forgave forgiven;"
            + "fly:flew flown;throw:threw thrown;show:shown;sing:sang sung;swim:swam swum;ride:rode ridden;rise:rose risen;shake:shook shaken;"
            + "steal:stole stolen;wake:woke woken;hide:hid hidden;bite:bit bitten;blow:blew blown;freeze:froze frozen;lend:lent;"
            + "lie:lay lain lying;die:dying;tie:tying;shoot:shot;shine:shone;stick:stuck;strike:struck;swear:swore sworn;tear:tore torn;bend:bent;"
            + "deal:dealt;dig:dug;feed:fed;hang:hung;sweep:swept;weep:wept;"
            + "child:children;man:men;woman:women;person:people;foot:feet;tooth:teeth;mouse:mice;goose:geese;wife:wives;life:lives;"
            + "knife:knives;leaf:leaves;wolf:wolves;shelf:shelves;half:halves;thief:thieves;good:better best;bad:worse worst;"
            + "cannot:can't;will:won't;using:use;be:being";
        for (final String group : all.split(";")) {
            final String[] parts = group.split(":");
            for (final String form : parts[1].split(" ")) IRREGULAR.put(form, parts[0]);
        }
    }
}
