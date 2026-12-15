package javax.microedition.rms;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/** Save games: one file per record store in the user's home folder. */
public class RecordStore {
    private static final File DIR = new File(System.getProperty("user.home"), ".spiderman3pc");

    private final File file;
    private final List<byte[]> records = new ArrayList<>();

    private RecordStore(File file) { this.file = file; }

    public static RecordStore openRecordStore(String name, boolean create) throws Exception {
        File f = new File(DIR, name + ".sav");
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

    private void save() throws IOException {
        DIR.mkdirs();
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.writeInt(records.size());
            for (byte[] r : records) {
                out.writeInt(r.length);
                out.write(r);
            }
        }
    }

    public static String[] listRecordStores() {
        String[] names = DIR.list((d, n) -> n.endsWith(".sav"));
        if (names == null || names.length == 0) return null;
        for (int i = 0; i < names.length; i++) names[i] = names[i].substring(0, names[i].length() - 4);
        return names;
    }

    public static void deleteRecordStore(String name) { new File(DIR, name + ".sav").delete(); }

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
