package javax.microedition.media;

public interface Player {
    void realize();
    void prefetch();
    void start();
    void stop();
    void close();
    int getState();
    void setLoopCount(int count);
    long setMediaTime(long microseconds);
}
