package javax.microedition.lcdui;

public abstract class Canvas extends Displayable {
    protected void keyPressed(int code) {}
    protected void keyReleased(int code) {}
    protected void keyRepeated(int code) {}
    protected void showNotify() {}
    protected void hideNotify() {}
    public void setFullScreenMode(boolean on) {}
}
