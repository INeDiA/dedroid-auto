package local.leggimessaggi;

import java.util.*;
import java.util.regex.Pattern;

/** Pulizia del testo e riconoscimento della lingua (solo Java, senza Android). */
final class Text {
    private static final Pattern LINK = Pattern.compile("(?i)\\b(?:https?://|www\\.)\\S+");
    private static final Pattern EMOJI = Pattern.compile(
            "[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{20E3}\\x{E0000}-\\x{E007F}]");

    static String clean(String s) {
        String out = EMOJI.matcher(LINK.matcher(s).replaceAll("link")).replaceAll(" ")
                .replaceAll("\\s+", " ").trim();
        return out.isEmpty() ? "emoji" : out;
    }

    private static final Set<String> EN = words("the and you is are i to of it that this for with what have be not do can"
            + " we my your was will just on at so but if how when where there they he she hi hello thanks yes");
    private static final Set<String> IT = words("il lo la gli le un una e è che di non per con sono sei ho hai ha ma se"
            + " come quando dove questo quello mi ti ci si anche più già ciao grazie sì allora poi");

    private static Set<String> words(String s) { return new HashSet<>(Arrays.asList(s.split(" "))); }

    /** Inglese solo se le parole inglesi comuni superano quelle italiane. */
    static boolean english(String s) {
        int en = 0, it = 0;
        for (String w : s.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (EN.contains(w)) en++;
            if (IT.contains(w)) it++;
        }
        return en > it;
    }
}
