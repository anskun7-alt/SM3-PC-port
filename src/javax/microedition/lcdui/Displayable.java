package javax.microedition.lcdui;

public abstract class Displayable {
    /** False while the game's window is behind another one: the game then pauses itself. */
    volatile boolean shown;
    public boolean isShown() { return shown; }
}
