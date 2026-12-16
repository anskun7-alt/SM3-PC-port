package javax.microedition.lcdui;

import javax.microedition.midlet.MIDlet;

public class Display {
    private static final Display ONE = new Display();

    public static Display getDisplay(MIDlet m) { return ONE; }

    public void setCurrent(Displayable d) {
        d.shown = true;
        Window.current = (Canvas) d;
        ((Canvas) d).showNotify();
    }

    /** The phone's buzz: a controller that can shake does it instead. */
    public boolean vibrate(int millis) {
        if (millis > 0) pc.Input.rumble(millis);
        return true;
    }
}
