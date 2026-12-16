package pc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * The folder the game lives in: where SM3.exe, game.jar, options.txt, keys.txt, the
 * textures folder and log.txt are. Found from where this program's own file is.
 */
public final class Home {
    private Home() { }

    /** The PC port's own version (the game inside is 1.0.6). */
    public static final String VERSION = "1.6";

    private static File dir;

    public static synchronized File dir() {
        if (dir == null) {
            String set = System.getProperty("sm3.home");
            File d = set == null ? null : new File(set);
            if (d == null) {
                try {
                    File me = new File(Home.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                    d = me.isFile() ? me.getParentFile() : new File(".");
                    // started by SM3.exe the program files sit in "app", one folder down
                    if (d != null && d.getName().equalsIgnoreCase("app") && d.getParentFile() != null) d = d.getParentFile();
                } catch (Exception | Error e) {
                    d = new File(".");
                }
            }
            dir = d.getAbsoluteFile();
        }
        return dir;
    }

    /** A file beside the game; a java -D setting of the same purpose wins (used by checks). */
    public static File file(String name, String property) {
        String set = property == null ? null : System.getProperty(property);
        return set != null ? new File(set) : new File(dir(), name);
    }

    /** Where save games are kept: Saved Games\SM3 in the user's own folder. */
    public static File saves() {
        String set = System.getProperty("sm3.saves");
        if (set != null) return new File(set);
        return new File(new File(System.getProperty("user.home"), "Saved Games"), "SM3");
    }

    /** Where the game's own files (game.jar) are read from; set when the game is loaded. */
    public static volatile ClassLoader game;

    /** One of the game's own files, such as "/up.png". */
    public static java.io.InputStream gameResource(String name) {
        String n = name.startsWith("/") ? name.substring(1) : name;
        ClassLoader l = game != null ? game : Home.class.getClassLoader();
        return l.getResourceAsStream(n);
    }

    private static boolean logging;

    /** From now on everything the program reports goes to log.txt beside the game. */
    public static synchronized void startLog() {
        if (logging || Boolean.getBoolean("sm3.nolog")) return;
        try {
            File f = file("log.txt", "sm3.log");
            PrintStream out = new PrintStream(new FileOutputStream(f, false), true, "UTF-8");
            out.println("SM3 " + VERSION + "   " + new SimpleDateFormat("dd-MM-yyyy HH:mm").format(new Date())
                    + "   Java " + System.getProperty("java.version") + "   " + System.getProperty("os.name"));
            System.setErr(out);
            System.setOut(out);
            logging = true;
        } catch (Exception e) {
            // no log then
        }
    }

    public static void log(String line) { System.err.println(line); }

    public static void log(String what, Throwable t) {
        System.err.println(what + ": " + t);
        t.printStackTrace();
    }
}
