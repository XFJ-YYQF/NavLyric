package dev.sakurasnow.navlyric;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;

final class Config {
  static final String[] KEYS = {"enabled", "karaoke", "test", "size", "x", "y", "width", "portrait", "landscape", "recentsPill"};
  static final int[] DEF = {1, 1, 0, 12, 0, 2, 70, 1, 1, 1};
  boolean enabled = true, karaoke = true, test = false;
  int size = 12, x = 0, y = 2, width = 70;
  boolean portrait = true, landscape = true, recentsPill = true;

  static Cursor toCursor(SharedPreferences p) {
    MatrixCursor c = new MatrixCursor(KEYS);
    Object[] row = new Object[KEYS.length];
    for (int i = 0; i < KEYS.length; i++) row[i] = p.getInt(KEYS[i], DEF[i]);
    c.addRow(row);
    return c;
  }
  static Config from(Cursor q) {
    Config c = new Config();
    c.enabled = q.getInt(0) != 0; c.karaoke = q.getInt(1) != 0; c.test = q.getInt(2) != 0;
    c.size = q.getInt(3); c.x = q.getInt(4); c.y = q.getInt(5); c.width = q.getInt(6);
    c.portrait = q.getInt(7) != 0; c.landscape = q.getInt(8) != 0; c.recentsPill = q.getInt(9) != 0;
    return c;
  }
}
