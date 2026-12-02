package javax.microedition.lcdui;
public abstract class Canvas {
    public static final int UP = 1, DOWN = 6, FIRE = 8;
    public int getGameAction(int k) { return 0; }
    public void repaint() {}
    public int getWidth() { return 0; }
    public int getHeight() { return 0; }
}
