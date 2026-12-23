package local.leggimessaggi;

import java.util.*;

/** Ultimi messaggi ricevuti, tenuti solo in memoria. */
final class Messages {
    static final class Msg {
        final String id, pkg, app, from, group, text;
        final long time;

        /** Chiave della conversazione: il gruppo, oppure il mittente. */
        String conversation() {
            return Integer.toHexString(Objects.hash(pkg, group.isEmpty() ? from : group, group.isEmpty()));
        }
        Msg(String pkg, String app, String from, String group, String text, long time) {
            this.pkg = pkg; this.app = app; this.from = from; this.group = group; this.text = text; this.time = time;
            id = Integer.toHexString(Objects.hash(app, from, group, text, time));
        }
    }

    private static final int MAX = 20;
    private static final List<Msg> list = new ArrayList<>();
    private static Runnable onChange;

    static synchronized void add(Msg m) {
        for (Msg o : list) if (o.id.equals(m.id)) return;
        list.add(m);
        list.sort((a, b) -> Long.compare(b.time, a.time));
        while (list.size() > MAX) list.remove(list.size() - 1);
        if (onChange != null) onChange.run();
    }

    static synchronized void remove(String pkg) {
        if (list.removeIf(m -> m.pkg.equals(pkg)) && onChange != null) onChange.run();
    }

    static synchronized List<Msg> all() { return new ArrayList<>(list); }

    /** Messaggi raggruppati per conversazione, dalla più recente; dentro, in ordine di arrivo. */
    static synchronized Map<String, List<Msg>> conversations() {
        Map<String, List<Msg>> out = new LinkedHashMap<>();
        for (Msg m : list) out.computeIfAbsent(m.conversation(), k -> new ArrayList<>()).add(0, m);
        return out;
    }

    static synchronized void clear() {
        list.clear();
        changed();
    }

    static synchronized void changed() {
        if (onChange != null) onChange.run();
    }

    static synchronized void onChange(Runnable r) { onChange = r; }
}
