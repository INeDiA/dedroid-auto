package local.leggimessaggi;

import android.app.Notification;
import android.app.Person;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

/** Legge solo le conversazioni delle app di messaggistica; le altre vengono ignorate subito. */
public class Listener extends NotificationListenerService {
    private static Listener live;

    /** Riprende le notifiche ancora presenti, per una app appena scelta. */
    static void reload() { if (live != null) live.takeActive(); }

    @Override public void onListenerDisconnected() { live = null; }

    @Override public void onListenerConnected() {
        Trace.init(this);
        live = this;
        takeActive();
        Trace.add("accesso notifiche attivo, messaggi: " + Messages.all().size());
    }

    private void takeActive() {
        StatusBarNotification[] active = getActiveNotifications();
        if (active != null) for (StatusBarNotification s : active) take(s);
    }

    @Override public void onNotificationPosted(StatusBarNotification s) { take(s); }

    private void take(StatusBarNotification s) {
        String pkg = s.getPackageName();
        if (pkg.equals(getPackageName())) return;
        Notification n = s.getNotification();
        if ((n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT)) != 0) return;
        Bundle e = n.extras;
        /* Solo le conversazioni, il formato usato dalle app di messaggistica. */
        Parcelable[] messages = e.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (messages == null) return;
        Apps.remember(this, pkg);
        if (!Apps.enabled(this, pkg)) return;
        String app = Apps.name(this, pkg);
            String title = str(e.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            String group = e.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION) ? title : "";
            Messages.Msg last = null;
            Person sender = null;
            for (Parcelable p : messages) {
                if (!(p instanceof Bundle)) continue;
                Bundle m = (Bundle) p;
                Person person = m.getParcelable("sender_person", Person.class);
                String from = person != null ? str(person.getName()) : str(m.getCharSequence("sender"));
                String text = str(m.getCharSequence("text"));
                /* Senza mittente è un messaggio scritto da me. */
                if (from.isEmpty() || text.isEmpty()) continue;
                if (m.getLong("time") <= Prefs.clearedAt(this)) continue;
                last = new Messages.Msg(pkg, app, from, group, text, m.getLong("time"));
                sender = person;
                Messages.add(last);
            }
            if (last != null) Photos.remember(this, last, n, sender);
        Trace.add("notifica " + app + ", messaggi in elenco: " + Messages.all().size());
    }

    private static String str(CharSequence c) { return c == null ? "" : c.toString(); }
}
