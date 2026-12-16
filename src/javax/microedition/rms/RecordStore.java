package javax.microedition.rms;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Save games: one file per record store, in "Saved Games\SM3" in the user's own folder.
 * (Earlier versions kept them in folders of other names; those are copied over once and left in place.)
 */
public class RecordStore {
    private static File dir;

    private static synchronized File dir() {
        if (dir == null) {
            File d = pc.Home.saves();
            try {
                File old = new File(new File(System.getProperty("user.home"), "Saved Games"), "Spider-Man 3");
                if (!old.isDirectory()) old = new File(System.getProperty("user.home"), ".spiderman3pc");
                String[] there = d.list((f, n) -> n.endsWith(".sav"));
                File[] before = old.listFiles((f, n) -> n.endsWith(".sav"));
                if (System.getProperty("sm3.saves") == null && (there == null || there.length == 0) && before != null && before.length > 0) {
                    d.mkdirs();
                    for (File f : before) Files.copy(f.toPath(), new File(d, f.getName()).toPath(), StandardCopyOption.COPY_ATTRIBUTES);
                    pc.Home.log("save games: copied from " + old + " to " + d);
                }
            } catch (IOException | RuntimeException e) {
                pc.Home.log("save games: the earlier ones could not be copied", e);
            }
            dir = d;
        }
        return dir;
    }

    private final File file;
    private final List<byte[]> records = new ArrayList<>();

    private RecordStore(File file) { this.file = file; }

    public static RecordStore openRecordStore(String name, boolean create) throws Exception {
        File f = new File(dir(), name + ".sav");
        RecordStore store = new RecordStore(f);
        if (f.exists()) {
            try (DataInputStream in = new DataInputStream(new FileInputStream(f))) {
                for (int i = in.readInt(); i > 0; i--) {
                    byte[] r = new byte[in.readInt()];
                    in.readFully(r);
                    store.records.add(r);
                }
            }
        } else if (create) {
            store.save();
        } else {
            throw new Exception("no record store " + name);
        }
        return store;
    }

    /** Written to a second file first, so a save cut short (power off) never spoils the one there. */
    private void save() throws IOException {
        dir().mkdirs();
        File part = new File(file.getPath() + ".part");
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(part))) {
            out.writeInt(records.size());
            for (byte[] r : records) {
                out.writeInt(r.length);
                out.write(r);
            }
        }
        try {
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static String[] listRecordStores() {
        String[] names = dir().list((d, n) -> n.endsWith(".sav"));
        if (names == null || names.length == 0) return null;
        for (int i = 0; i < names.length; i++) names[i] = names[i].substring(0, names[i].length() - 4);
        return names;
    }

    public static void deleteRecordStore(String name) { new File(dir(), name + ".sav").delete(); }

    public int addRecord(byte[] data, int off, int len) throws IOException {
        records.add(java.util.Arrays.copyOfRange(data, off, off + len));
        save();
        return records.size();
    }

    public int getNumRecords() { return records.size(); }
    public int getRecordSize(int id) { return records.get(id - 1).length; }

    public int getRecord(int id, byte[] buffer, int off) {
        byte[] r = records.get(id - 1);
        System.arraycopy(r, 0, buffer, off, r.length);
        return r.length;
    }

    public void closeRecordStore() {}
}
