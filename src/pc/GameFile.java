package pc;

import java.io.File;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The game itself: the phone game's .jar file (Spider-Man 3, 352 x 416, version 1.0.6). The PC
 * version does not contain the game; it plays the file the player has. It is looked for beside
 * the program (game.jar), or is the file picked in the start window, remembered in options.txt.
 */
public final class GameFile {
    private GameFile() { }

    /** The file to play, or null when none is known yet. */
    public static File find() {
        String set = Options.gameFile;
        if (!set.isEmpty()) {
            File f = new File(set);
            if (problem(f) == null) return f;
        }
        File dir = Home.dir();
        for (File f : new File[] {new File(dir, "game.jar"), new File(new File(dir, "app"), "game.jar"), new File("game.jar")}) {
            if (problem(f) == null) return f.getAbsoluteFile();
        }
        // any other .jar beside the program that is the game (the file keeps the name it came with)
        File[] list = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".jar") || n.toLowerCase().endsWith(".jar.zip"));
        if (list != null) for (File f : list) if (problem(f) == null) return f.getAbsoluteFile();
        return null;
    }

    /** null when the file is the game; else what is wrong with it, in plain words. */
    public static String problem(File f) {
        if (f == null || !f.isFile()) return "That file is not there any more.";
        try (ZipFile z = new ZipFile(f)) {
            if (z.getEntry("spiderman3MIDlet.class") != null) return null;
            boolean jarInside = z.stream().anyMatch(e -> e.getName().toLowerCase().endsWith(".jar"));
            return jarInside ? "This is a zip with the game inside. Unpack it first, then choose the .jar file."
                    : "This is not the Spider-Man 3 phone game (.jar).";
        } catch (Exception e) {
            return "This is not the Spider-Man 3 phone game (.jar).";
        }
    }

    /** true when the file is exactly the version the PC version was made for (352 x 416, 1.0.6). */
    public static boolean usualVersion(File f) {
        try (ZipFile z = new ZipFile(f)) {
            ZipEntry c = z.getEntry("c.class"), e = z.getEntry("e.class");
            return c != null && e != null && c.getSize() == 25076 && e.getSize() == 146166;
        } catch (Exception e) {
            return false;
        }
    }

    /** The game's own icon, or null. */
    public static java.awt.image.BufferedImage icon(File f) {
        if (f == null) return null;
        try (ZipFile z = new ZipFile(f)) {
            ZipEntry e = z.getEntry("icon.png");
            return e == null ? null : javax.imageio.ImageIO.read(z.getInputStream(e));
        } catch (Exception e) {
            return null;
        }
    }

    /** Remembers the player's choice ("" for the game.jar beside the program). */
    public static void remember(File f) {
        File beside = new File(Home.dir(), "game.jar");
        String keep = f == null || f.getAbsoluteFile().equals(beside.getAbsoluteFile()) ? "" : f.getAbsolutePath();
        if (!keep.equals(Options.gameFile)) {
            Options.gameFile = keep;
            Options.save();
        }
    }
}