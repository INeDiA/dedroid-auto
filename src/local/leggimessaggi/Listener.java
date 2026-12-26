package local.leggimessaggi;

import android.app.Notification;
import android.app.Person;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.Process;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

/** Reads only conversations from messaging apps; other notifications are ignored at once. */
public class Listener extends NotificationListenerService {
    private static Listener live;

    /** Picks up the notifications still showing, for an app that has just been chosen. */
    static void reload() { if (live != null) live.takeActive(); }

    @Override public void onListenerDisconnected() { live = null; }

    @Override public void onListenerConnected() {
        Trace.init(this);
        live = this;
        takeActive();
        Trace.add("notification access on, messages: " + Messages.all().size());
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
        /* Only conversations, the format used by messaging apps. */
        Parcelable[] messages = e.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (messages == null) return;
        Apps.remember(this, pkg, !s.getUser().equals(Process.myUserHandle()));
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
                /* Without a sender, it is a message written by the user. */
                if (from.isEmpty() || text.isEmpty()) continue;
                if (m.getLong("time") <= Prefs.clearedAt(this)) continue;
                last = new Messages.Msg(pkg, app, from, group, text, m.getLong("time"));
                sender = person;
                Messages.add(last);
            }
            if (last != null) Photos.remember(this, last, n, sender);
        Trace.add("notification " + app + ", messages in list: " + Messages.all().size());
    }

    private static String str(CharSequence c) { return c == null ? "" : c.toString(); }
}
