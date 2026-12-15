package javax.microedition.lcdui;

public abstract class Displayable {
    volatile boolean shown;
    public boolean isShown() { return shown; }
}
