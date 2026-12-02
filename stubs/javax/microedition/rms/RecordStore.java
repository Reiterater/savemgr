package javax.microedition.rms;
public class RecordStore {
    public static String[] listRecordStores() { return null; }
    public static void deleteRecordStore(String n) throws RecordStoreException {}
    public static RecordStore openRecordStore(String n, boolean c) throws RecordStoreException { return null; }
    public void closeRecordStore() throws RecordStoreException {}
    public int getNextRecordID() throws RecordStoreException { return 0; }
    public byte[] getRecord(int id) throws RecordStoreException { return null; }
    public int addRecord(byte[] d, int o, int l) throws RecordStoreException { return 0; }
    public void deleteRecord(int id) throws RecordStoreException {}
}
