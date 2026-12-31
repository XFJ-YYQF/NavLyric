package dev.sakurasnow.navlyric;
import android.content.*;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.PixelFormat;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.*;
import com.hchen.superlyricapi.*;
import java.util.List;

/** 运行在 SystemUI 主线程 */
final class LyricController implements Runnable {
  static final Uri URI = Uri.parse("content://dev.sakurasnow.navlyric.config");
  private static LyricController instance;
  private final Handler main = new Handler(Looper.getMainLooper());
  private final Context ctx;
  private final LyricView view;
  private final WindowManager wm;
  private final WindowManager.LayoutParams lp;
  private View handle;
  private volatile boolean showing;
  private boolean configLoaded, added;
  private long lastSlow;
  private String lastError;
  private ISuperLyricManager service;
  private SuperLyricLine line;
  private String publisher;
  private PlaybackState playback;
  private Config cfg = new Config();
  private boolean recents, recentsFound, launcherSeen;
  private int received;
  private String reason = "初始化中";
  private final Handler reporter;

  static void attach(View h) {
    try {
      if (instance == null) instance = new LyricController(h.getContext().getApplicationContext());
      instance.handle = h;
      MainHook.log("handle attached: " + h);
      instance.main.removeCallbacks(instance);
      instance.main.post(instance);
    } catch (Throwable t) { MainHook.log("attach: " + Log.getStackTraceString(t)); }
  }

  /** onAttachedToWindow 漏掉时由 onDraw 兜底 */
  static void ensure(View h) {
    if (instance == null || instance.handle != h) attach(h);
  }

  static boolean replaces(View v) {
    return instance != null && instance.showing && instance.handle == v;
  }

  private LyricController(Context c) {
    ctx = c;
    HandlerThread t = new HandlerThread("NavLyricReport");
    t.start();
    reporter = new Handler(t.getLooper());
    BroadcastReceiver r = new BroadcastReceiver() {
      public void onReceive(Context x, Intent i) {
        launcherSeen = true;
        recents = i.getBooleanExtra("visible", false);
        recentsFound = i.getBooleanExtra("found", false);
        main.removeCallbacks(LyricController.this);
        main.post(LyricController.this);
      }
    };
    try {
      Context.class.getMethod("registerReceiver", BroadcastReceiver.class, IntentFilter.class, int.class)
        .invoke(c, r, new IntentFilter(RecentsWatcher.STATE), 2 /* RECEIVER_EXPORTED */);
    } catch (Throwable e) { MainHook.log("recents receiver: " + e); }
    view = new LyricView(c);
    wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
    lp = new WindowManager.LayoutParams(-2, -2, 2024 /* NAVIGATION_BAR_PANEL */,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
      | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
      | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
    lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    lp.setTitle("NavLyric");
    try { lp.getClass().getMethod("setFitInsetsTypes", int.class).invoke(lp, 0); } catch (Throwable ignored) {}
  }

  private ContentObserver observer;

  private void loadConfig() {
    try {
      Cursor q = ctx.getContentResolver().query(URI, null, null, null, null);
      if (q == null) { lastError = "config query returned null"; return; }
      try {
        if (q.moveToFirst()) { cfg = Config.from(q); configLoaded = true; }
      } finally { q.close(); }
      if (configLoaded && observer == null) {
        ContentObserver o = new ContentObserver(main) {
          public void onChange(boolean self, Uri uri) {
            if (uri != null && "ping".equals(uri.getLastPathSegment())) report();
            else loadConfig();
          }
        };
        ctx.getContentResolver().registerContentObserver(URI, true, o);
        observer = o;
      }
      layout();
    } catch (Throwable t) { lastError = "config: " + t; }
  }

  private void layout() {
    float d = ctx.getResources().getDisplayMetrics().density;
    view.configure(cfg);
    lp.x = (int) (cfg.x * d);
    lp.y = (int) (cfg.y * d);
    if (added) { wm.updateViewLayout(view, lp); view.requestLayout(); }
  }

  private final ISuperLyricReceiver.Stub receiver = new ISuperLyricReceiver.Stub() {
    public void onLyric(final String pkg, final SuperLyricData data) {
      main.post(new Runnable() { public void run() {
        if (data != null && data.getLyric() != null) { publisher = pkg; line = data.getLyric(); received++; }
      }});
    }
    public void onStop(String pkg, SuperLyricData data) {
      main.post(new Runnable() { public void run() { line = null; } });
    }
  };

  private void connect() {
    try {
      if (service != null && service.asBinder().isBinderAlive()) return;
      IBinder b = (IBinder) Class.forName("android.os.ServiceManager")
        .getMethod("getService", String.class).invoke(null, "super_lyric");
      if (b == null) return;
      service = ISuperLyricManager.Stub.asInterface(b);
      service.registerReceiver(receiver);
      SuperLyricData last = service.getLatestLyric();
      if (last != null && last.getLyric() != null) line = last.getLyric();
    } catch (Throwable t) { service = null; Log.w("NavLyric", "connect: " + t); }
  }

  private void updatePlayback() {
    try {
      MediaSessionManager m = (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
      List<MediaController> list = m.getActiveSessions(null);
      PlaybackState found = null;
      for (MediaController c : list) {
        PlaybackState s = c.getPlaybackState();
        if (s == null || s.getState() != PlaybackState.STATE_PLAYING) continue;
        boolean match = c.getPackageName().equals(publisher);
        if (found == null || match) found = s;
        if (match) break;
      }
      playback = found;
    } catch (Throwable t) { playback = null; Log.w("NavLyric", "media: " + t); }
  }

  public void run() {
    long delay = 500;
    try {
      long now = SystemClock.elapsedRealtime();
      if (now - lastSlow >= 500) {
        lastSlow = now;
        if (!configLoaded) loadConfig();
        connect();
        updatePlayback();
      }
      boolean awake = ((PowerManager) ctx.getSystemService(Context.POWER_SERVICE)).isInteractive();
      boolean wanted = awake && cfg.enabled && (cfg.test || (playback != null && line != null));
      boolean land = handle.getResources().getConfiguration().orientation == 2;
      boolean orientationOk = land ? cfg.landscape : cfg.portrait;
      boolean inRecents = recents && cfg.recentsPill;
      boolean visible = wanted && orientationOk && !inRecents && handle.isAttachedToWindow() && handle.getWindowVisibility() == View.VISIBLE
        && handle.isShown() && handle.getAlpha() > 0.01f;
      reason = visible ? "歌词显示中"
        : !cfg.enabled ? "替换开关已关闭"
        : !awake ? "屏幕已熄灭"
        : !orientationOk ? (land ? "横屏显示已关闭" : "竖屏显示已关闭")
        : inRecents ? "最近任务中，已切回小白条"
        : !wanted ? (playback == null ? "没有正在播放的媒体" : "正在播放，但还没收到歌词")
        : "系统当前隐藏了小白条";
      if (visible) {
        if (!added) { wm.addView(view, lp); added = true; layout(); }
        int color = (Integer) handle.getClass().getMethod("getHandleColor").invoke(handle);
        view.setAlpha(handle.getAlpha());
        view.setVisibility(View.VISIBLE);
        if (cfg.test) view.show("这是一句用来测试反色和位置的歌词", color, (now % 4000) / 4000f);
        else view.show(line.getText(), color, progress(now));
      } else if (added) view.setVisibility(View.GONE);
      if (showing != visible) { showing = visible; handle.invalidate(); }
      delay = visible ? 16 : (wanted ? 50 : (awake ? 500 : 1500));
    } catch (Throwable t) {
      MainHook.log("tick: " + Log.getStackTraceString(t));
      showing = false;
      if (added) view.setVisibility(View.GONE);
      handle.invalidate();
      delay = 3000;
    }
    main.postDelayed(this, delay);
  }

  private void report() {
    final Bundle b = new Bundle();
    b.putBoolean("handle", handle != null && handle.isAttachedToWindow());
    b.putBoolean("config", configLoaded);
    b.putBoolean("service", service != null && service.asBinder().isBinderAlive());
    b.putInt("received", received);
    b.putString("publisher", publisher);
    b.putString("line", line == null ? null : line.getText());
    b.putBoolean("playing", playback != null);
    b.putString("reason", reason);
    b.putBoolean("launcher", launcherSeen);
    b.putBoolean("recentsFound", recentsFound);
    ctx.sendBroadcast(new Intent(RecentsWatcher.ASK).setPackage("com.miui.home"));
    reporter.post(new Runnable() { public void run() {
      try { ctx.getContentResolver().call(URI, "status", null, b); }
      catch (Throwable e) { MainHook.log("report: " + e); }
    }});
  }

  /** 当前行的演唱进度，无时间轴时返回 1 */
  private float progress(long now) {
    long start = line.getStartTime(), end = line.getEndTime();
    if (playback == null || end <= start) return 1f;
    long pos = playback.getPosition() + (long) ((now - playback.getLastPositionUpdateTime()) * playback.getPlaybackSpeed());
    SuperLyricWord[] words = line.getWords();
    if (words != null && words.length > 0) {
      int total = 0; float done = 0;
      for (SuperLyricWord w : words) {
        int n = w.getWord().length();
        total += n;
        long a = w.getStartTime(), b = w.getEndTime();
        done += n * (b > a ? clamp((pos - a) / (float) (b - a)) : (pos >= a ? 1 : 0));
      }
      if (total > 0) return done / total;
    }
    return clamp((pos - start) / (float) (end - start));
  }
  private static float clamp(float f) { return f < 0 ? 0 : f > 1 ? 1 : f; }
}
