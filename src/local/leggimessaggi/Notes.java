package local.leggimessaggi;

import android.content.*;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.util.*;

/** WhatsApp voice messages, read only from the folder chosen by the user. */
final class Notes {
    static final String FOLDER = "WhatsApp Voice Notes";
    private static final String AUTHORITY = "com.android.externalstorage.documents";

    /** Folder picker, already open on the right folder. */
    static Intent picker() {
        return new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                DocumentsContract.buildDocumentUri(AUTHORITY, "primary:Android/media/com.whatsapp/WhatsApp/Media/" + FOLDER));
    }

    /** Accepts only the voice message folder, to avoid asking for more access than needed. */
    static boolean accept(Context c, Uri tree) {
        if (!DocumentsContract.getTreeDocumentId(tree).endsWith("/" + FOLDER)) return false;
        c.getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return true;
    }

    static Uri tree(Context c) {
        for (UriPermission p : c.getContentResolver().getPersistedUriPermissions()) if (p.isReadPermission()) return p.getUri();
        return null;
    }

    static void forget(Context c) {
        Uri tree = tree(c);
        if (tree != null) c.getContentResolver().releasePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    private static final class Entry { String id, name; boolean folder; long time; }

    private static List<Entry> list(Context c, Uri tree, String parent) {
        List<Entry> out = new ArrayList<>();
        try (Cursor q = c.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent),
                new String[] {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
                        Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED}, null, null, null)) {
            while (q != null && q.moveToNext()) {
                Entry e = new Entry();
                e.id = q.getString(0); e.name = q.getString(1);
                e.folder = Document.MIME_TYPE_DIR.equals(q.getString(2)); e.time = q.getLong(3);
                out.add(e);
            }
        }
        return out;
    }

    /** The voice message file, or null if it is not one or cannot be identified with certainty. */
    static Uri find(Context c, Messages.Msg m) {
        int seconds = m.pkg.startsWith("com.whatsapp") ? Match.seconds(m.text) : Match.NOT_VOICE;
        if (seconds == Match.NOT_VOICE) return null;
        Uri tree = tree(c);
        if (tree == null) return null;
        try {
            /* One subfolder per week: the last two are enough. */
            List<Entry> weeks = list(c, tree, DocumentsContract.getTreeDocumentId(tree));
            weeks.removeIf(e -> !e.folder || !e.name.matches("\\d{6}"));
            weeks.sort((a, b) -> b.name.compareTo(a.name));
            List<Uri> files = new ArrayList<>();
            List<Integer> lengths = new ArrayList<>();
            for (Entry week : weeks.subList(0, Math.min(2, weeks.size()))) {
                for (Entry e : list(c, tree, week.id)) {
                    if (e.folder || !e.name.endsWith(".opus") || !Match.near(m.time, e.time, seconds)) continue;
                    Uri file = DocumentsContract.buildDocumentUriUsingTree(tree, e.id);
                    int length = length(c, file);
                    if (length < 0) continue;
                    files.add(file);
                    lengths.add(length);
                }
            }
            int i = Match.only(seconds, lengths);
            Trace.add("voice message of " + seconds + " s, nearby files: " + files.size() + (i < 0 ? ", not identified" : ", found"));
            return i < 0 ? null : files.get(i);
        } catch (Exception e) {
            Trace.add("voice message search failed: " + e.getClass().getSimpleName());
            return null;
        }
    }

    private static int length(Context c, Uri file) {
        try (MediaMetadataRetriever r = new MediaMetadataRetriever()) {
            r.setDataSource(c, file);
            return Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        } catch (Exception e) {
            return -1;
        }
    }
}
