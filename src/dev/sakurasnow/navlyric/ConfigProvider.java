package dev.sakurasnow.navlyric;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

public class ConfigProvider extends ContentProvider {
  public boolean onCreate() { return true; }
  public Cursor query(Uri u, String[] a, String b, String[] c, String d) {
    return Config.toCursor(getContext().getSharedPreferences("config", 0));
  }
  /** SystemUI 回传的运行状态 */
  static volatile Bundle status;
  static volatile long statusAt;
  @Override public Bundle call(String method, String arg, Bundle extras) {
    if ("status".equals(method) && "com.android.systemui".equals(getCallingPackage())) {
      status = extras;
      statusAt = android.os.SystemClock.elapsedRealtime();
    }
    return null;
  }
  public String getType(Uri u) { return null; }
  public Uri insert(Uri u, ContentValues v) { return null; }
  public int delete(Uri u, String s, String[] a) { return 0; }
  public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
