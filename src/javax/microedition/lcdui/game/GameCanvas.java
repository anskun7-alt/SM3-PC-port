package javax.microedition.lcdui.game;

import javax.microedition.lcdui.*;

public abstract class GameCanvas extends Canvas {
    protected GameCanvas(boolean suppressKeyEvents) {}

    protected Graphics getGraphics() { return Window.newGraphics(); }

    public void flushGraphics() { Window.present(); }
}
