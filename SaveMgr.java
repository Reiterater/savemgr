import javax.microedition.lcdui.*;
import javax.microedition.rms.*;
import java.io.*;
import java.util.*;

public class SaveMgr {
    static final int CALL = -10;
    static final int HOLD_MS = 700;
    static boolean open;
    static boolean callHeld;
    static int sel;
    static String msg = "";
    static Timer timer;
    static Canvas cv;
    static Graphics pg;
    static int pw, ph;

    static final String[] ITEMS = {
        "Save 1", "Load 1", "Save 2", "Load 2", "Close" };

    static final String[] STORES = {
        "SDBPLAYER", "SDBWORLD", "SDFPLAYER", "SDFWORLD" };

    // вызывается в начале paint игры
    public static void pre(Graphics g, Canvas c) {
        pg = g; cv = c; pw = c.getWidth(); ph = c.getHeight();
    }

    // вызывается в конце paint игры
    public static void post() {
        if (pg != null) paint(pg, pw, ph);
    }

    // true = событие поглощено
    public static boolean key(Canvas c, int k, boolean down) {
        cv = c;
        if (!open) {
            if (k == CALL) {
                if (down) {
                    callHeld = true;
                    cancel();
                    timer = new Timer();
                    timer.schedule(new TimerTask() {
                        public void run() {
                            if (!callHeld) return;
                            open = true; sel = 0; msg = "";
                            cv.repaint();
                        }
                    }, HOLD_MS);
                } else {
                    callHeld = false;
                    cancel();
                }
            }
            return false;
        }
        if (!down) {
            // отпускание клавиши вызова после открытия меню отдаём игре,
            // чтобы у неё не осталось "зажатой" клавиши
            if (k == CALL && callHeld) { callHeld = false; return false; }
            return true;
        }
        int ga = c.getGameAction(k);
        if (ga == Canvas.UP || k == -1) sel = (sel + ITEMS.length - 1) % ITEMS.length;
        else if (ga == Canvas.DOWN || k == -2) sel = (sel + 1) % ITEMS.length;
        else if (ga == Canvas.FIRE || k == -5) act();
        else if (k == CALL || k == -7 || k == -6) open = false;
        c.repaint();
        return true;
    }

    static void cancel() {
        if (timer != null) { timer.cancel(); timer = null; }
    }

    static void act() {
        try {
            if (sel == 4) { open = false; return; }
            int slot = sel / 2 + 1;
            if (sel % 2 == 0) { write(slot, snapshot()); msg = "Saved " + slot; }
            else { restore(read(slot)); msg = "Loaded " + slot; }
        } catch (Throwable e) { msg = "Error: " + e; }
    }

    public static void paint(Graphics g, int w, int h) {
        if (!open) return;
        g.setClip(0, 0, w, h);
        g.setColor(0x000000);
        g.fillRect(10, 10, w - 20, ITEMS.length * 16 + 30);
        for (int i = 0; i < ITEMS.length; i++) {
            g.setColor(i == sel ? 0xFFFF00 : 0xFFFFFF);
            g.drawString(ITEMS[i], 16, 16 + i * 16, Graphics.TOP | Graphics.LEFT);
        }
        g.setColor(0x00FF00);
        g.drawString(msg, 16, 16 + ITEMS.length * 16, Graphics.TOP | Graphics.LEFT);
    }

    // ---- слоты ----
    static void write(int slot, byte[] d) throws Exception {
        String n = "sm_slot" + slot;
        try { RecordStore.deleteRecordStore(n); } catch (Exception e) {}
        RecordStore rs = RecordStore.openRecordStore(n, true);
        rs.addRecord(d, 0, d.length);
        rs.closeRecordStore();
    }

    static byte[] read(int slot) throws Exception {
        RecordStore rs = RecordStore.openRecordStore("sm_slot" + slot, false);
        byte[] d = rs.getRecord(1);
        rs.closeRecordStore();
        return d;
    }

    // ---- снимок RMS игры ----
    static boolean exists(String n) {
        String[] all = RecordStore.listRecordStores();
        for (int i = 0; all != null && i < all.length; i++)
            if (all[i].equals(n)) return true;
        return false;
    }

    static byte[] snapshot() throws Exception {
        Vector names = new Vector();
        for (int i = 0; i < STORES.length; i++)
            if (exists(STORES[i])) names.addElement(STORES[i]);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(bo);
        o.writeInt(names.size());
        for (int i = 0; i < names.size(); i++) {
            String n = (String) names.elementAt(i);
            RecordStore rs = RecordStore.openRecordStore(n, false);
            int next = rs.getNextRecordID();
            o.writeUTF(n);
            o.writeInt(next);
            for (int id = 1; id < next; id++) {
                try {
                    byte[] d = rs.getRecord(id);
                    o.writeInt(d.length); o.write(d);
                } catch (InvalidRecordIDException e) { o.writeInt(-1); }
            }
            rs.closeRecordStore();
        }
        return bo.toByteArray();
    }

    static void restore(byte[] b) throws Exception {
        for (int i = 0; i < STORES.length; i++) {
            try { RecordStore.deleteRecordStore(STORES[i]); }
            catch (RecordStoreNotFoundException e) {}
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
        int cnt = in.readInt();
        while (cnt-- > 0) {
            String n = in.readUTF();
            int next = in.readInt();
            RecordStore rs = RecordStore.openRecordStore(n, true);
            for (int id = 1; id < next; id++) {
                int len = in.readInt();
                if (len < 0) {
                    int x = rs.addRecord(new byte[1], 0, 1);
                    rs.deleteRecord(x);
                } else {
                    byte[] d = new byte[len];
                    in.readFully(d);
                    rs.addRecord(d, 0, len);
                }
            }
            rs.closeRecordStore();
        }
    }
}
