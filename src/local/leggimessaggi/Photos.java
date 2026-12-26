package local.leggimessaggi;

import android.app.Notification;
import android.app.Person;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import java.util.*;

/** Conversation photos, taken from notifications and kept only in memory. */
final class Photos {
    private static final int SIZE = 256;
    private static final Map<String, Bitmap> photos = new HashMap<>();

    /** Remembers the conversation photo: the one in the notification or, outside groups, the sender's. */
    static synchronized void remember(Context c, Messages.Msg m, Notification n, Person sender) {
        Bitmap photo = load(c, n.getLargeIcon());
        if (photo == null && m.group.isEmpty() && sender != null) photo = load(c, sender.getIcon());
        if (photo != null) photos.put(m.conversation(), photo);
        prune();
    }

    /** The conversation photo or, if missing, the app icon; null if that is missing too. */
    static synchronized Bitmap of(Context c, Messages.Msg m) {
        Bitmap photo = photos.get(m.conversation());
        if (photo != null) return photo;
        try {
            return draw(c.getPackageManager().getApplicationIcon(m.pkg), SIZE);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    /** Forgets the photos of conversations that are no longer in the list. */
    static synchronized void prune() { photos.keySet().retainAll(Messages.conversations().keySet()); }

    static Bitmap draw(Drawable d, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, size, size);
        d.draw(new Canvas(out));
        return out;
    }

    private static Bitmap load(Context c, Icon icon) {
        if (icon == null) return null;
        try {
            Drawable d = icon.loadDrawable(c);
            return d == null ? null : draw(d, SIZE);
        } catch (RuntimeException e) {
            Trace.add("photo not readable: " + e.getClass().getSimpleName());
            return null;
        }
    }
}
