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

/** Foto delle conversazioni, prese dalle notifiche e tenute solo in memoria. */
final class Photos {
    private static final int SIZE = 256;
    private static final Map<String, Bitmap> photos = new HashMap<>();

    /** Ricorda la foto della conversazione: quella della notifica oppure, fuori dai gruppi, quella del mittente. */
    static synchronized void remember(Context c, Messages.Msg m, Notification n, Person sender) {
        Bitmap photo = load(c, n.getLargeIcon());
        if (photo == null && m.group.isEmpty() && sender != null) photo = load(c, sender.getIcon());
        if (photo != null) photos.put(m.conversation(), photo);
        prune();
    }

    /** La foto della conversazione oppure, se manca, l'icona dell'app; null se manca anche quella. */
    static synchronized Bitmap of(Context c, Messages.Msg m) {
        Bitmap photo = photos.get(m.conversation());
        if (photo != null) return photo;
        try {
            return draw(c.getPackageManager().getApplicationIcon(m.pkg), SIZE);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    /** Dimentica le foto delle conversazioni che non sono più in elenco. */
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
            Trace.add("foto non leggibile: " + e.getClass().getSimpleName());
            return null;
        }
    }
}
