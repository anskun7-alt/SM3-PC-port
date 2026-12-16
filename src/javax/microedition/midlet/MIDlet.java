package javax.microedition.midlet;

import java.io.InputStream;
import java.util.jar.Manifest;
import java.net.URL;
import java.util.Enumeration;

public abstract class MIDlet {
    protected MIDlet() {}

    protected abstract void startApp();
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional);

    public final void launch() { startApp(); }
    public final void quit() { destroyApp(true); }

    /** Reads settings from the game's own manifest (version, language, ...). */
    public final String getAppProperty(String key) {
        try {
            ClassLoader from = pc.Home.game != null ? pc.Home.game : getClass().getClassLoader();
            Enumeration<URL> all = from.getResources("META-INF/MANIFEST.MF");
            while (all.hasMoreElements()) {
                try (InputStream in = all.nextElement().openStream()) {
                    String v = new Manifest(in).getMainAttributes().getValue(key);
                    if (v != null) return v;
                }
            }
        } catch (Exception e) {
            pc.Home.log("the game's own settings could not be read", e);
        }
        return null;
    }

    public final void notifyDestroyed() { System.exit(0); }

    /** The "get more games" web link is deliberately ignored. */
    public final boolean platformRequest(String url) { return false; }
}
