import javax.microedition.midlet.MIDlet;

/** Starts the game. game.jar must be on the classpath. */
public class Launcher {
    public static void main(String[] args) throws Exception {
        MIDlet game = (MIDlet) Class.forName("spiderman3MIDlet")
                .getDeclaredConstructor().newInstance();
        javax.microedition.lcdui.Window.open(game);
        game.launch();
    }
}
