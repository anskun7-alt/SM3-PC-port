import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import javax.microedition.lcdui.Window;
import javax.microedition.midlet.MIDlet;
import pc.GameLoader;
import pc.Home;

/**
 * Starts the game. game.jar is looked for beside the program (and may also be on the classpath).
 *
 * Optional first argument = the picture shape:
 *   (nothing)           as chosen in the game's Settings: wide (this monitor's shape) or original
 *   auto                the shape of this monitor (16:9 monitor = wide game)
 *   original            the phone's own 352 x 416
 *   16:9, 16:10, 21:9, 4:3 ...   that shape
 *   a number            that many game pixels across (352 to 1000)
 */
public class Launcher {
    public static void main(String[] args) {
        Home.startLog();
        try {
            // the start window: which game file to play (not when the game is part of the program itself)
            if (Launcher.class.getClassLoader().getResource("spiderman3MIDlet.class") == null) {
                File game = pc.GameFile.find();
                if (!java.awt.GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("sm3.nostart")) {
                    game = pc.StartWindow.ask(game);
                    if (game == null) System.exit(0);              // closed without playing
                }
                chosen = game;
            }
            // the shape given here wins; without one, the choice made in the game's Settings is used
            int width = Window.widthFor(args.length > 0 ? args[0] : pc.Options.wide ? "auto" : "original");
            Window.setWidth(width);
            MIDlet game = load(width);
            pc.Input.start();
            Window.open(game);
            game.launch();
        } catch (Throwable e) {
            Home.log("the game could not start", e);
            tell(e instanceof NoGame ? e.getMessage()
                    : "SM3 could not start.\n\nWhat went wrong is written in log.txt, in the game's folder:\n" + Home.dir());
            System.exit(1);
        }
    }

    private static final class NoGame extends Exception {
        NoGame(String message) { super(message); }
    }

    private static void tell(String message) {
        try {
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                javax.swing.JOptionPane.showMessageDialog(null, message, "SM3", javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        } catch (Throwable e) {
            // the log has it
        }
    }

    private static File chosen;               // the game file from the start window

    /** Where the game's own files come from: the classpath if the game is on it, else the chosen file, else game.jar beside the program. */
    private static ClassLoader gameFiles() throws Exception {
        ClassLoader mine = Launcher.class.getClassLoader();
        if (mine.getResource("spiderman3MIDlet.class") != null) return mine;
        File f = chosen != null && chosen.isFile() ? chosen : pc.GameFile.find();
        if (f != null) return new URLClassLoader(new URL[] {f.toURI().toURL()}, mine);
        File dir = Home.dir();
        throw new NoGame("The game file was not found.\n\nChoose it in the start window, or put it beside SM3.exe as game.jar, in this folder:\n" + dir);
    }

    /** Loads the game (also used by automated checks). */
    public static MIDlet load(int width) throws Exception {
        ClassLoader files = gameFiles();
        Home.game = files;
        GameLoader loader = new GameLoader(files, width);
        Window.menuEdge = loader::menuEdge;
        return (MIDlet) Class.forName("spiderman3MIDlet", true, loader)
                .getDeclaredConstructor().newInstance();
    }
}
