package dev.sakurasnow.navlyric;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.view.*;
import de.robv.android.xposed.*;
import java.lang.ref.WeakReference;

/** 运行在桌面进程：查找最近任务视图，把可见性告诉 SystemUI */
final class RecentsWatcher implements Runnable {
  static final String STATE = "dev.sakurasnow.navlyric.RECENTS";
  static final String ASK = "dev.sakurasnow.navlyric.ASK_RECENTS";
  private static RecentsWatcher instance;
  private final Handler main = new Handler(Looper.getMainLooper());
  private Context ctx;
  private WeakReference<View> root = new WeakReference<View>(null), recents = new WeakReference<View>(null);
  private boolean visible;

  static void hook() {
    XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
      protected void afterHookedMethod(MethodHookParam m) {
        Activity a = (Activity) m.thisObject;
        if (instance == null) instance = new RecentsWatcher(a.getApplicationContext());
        instance.watch(a.getWindow().getDecorView());
      }
    });
    XposedHelpers.findAndHookMethod(Activity.class, "onStop", new XC_MethodHook() {
      protected void afterHookedMethod(MethodHookParam m) {
        Activity a = (Activity) m.thisObject;
        if (instance != null && instance.root.get() == a.getWindow().getDecorView()) instance.stop();
      }
    });
  }

  private RecentsWatcher(Context c) {
    ctx = c;
    BroadcastReceiver r = new BroadcastReceiver() {
      public void onReceive(Context x, Intent i) { send(); }
    };
    try {
      Context.class.getMethod("registerReceiver", BroadcastReceiver.class, IntentFilter.class, int.class)
        .invoke(c, r, new IntentFilter(ASK), 2 /* RECEIVER_EXPORTED */);
    } catch (Throwable t) { MainHook.log("launcher receiver: " + t); }
  }

  private void watch(View decor) {
    root = new WeakReference<View>(decor);
    main.removeCallbacks(this);
    main.post(this);
  }
  private void stop() {
    main.removeCallbacks(this);
    if (visible) { visible = false; send(); }
  }
  public void run() {
    View r = recents.get();
    if (r == null || !r.isAttachedToWindow()) {
      r = find(root.get());
      if (r != null) { recents = new WeakReference<View>(r); MainHook.log("recents view: " + r.getClass().getName()); send(); }
    }
    boolean now = r != null && r.isShown() && r.getWindowVisibility() == View.VISIBLE && alpha(r) > 0.05f;
    if (now != visible) { visible = now; send(); }
    main.postDelayed(this, 150);
  }
  private static float alpha(View v) {
    float a = 1;
    while (v != null) {
      a *= v.getAlpha();
      v = v.getParent() instanceof View ? (View) v.getParent() : null;
    }
    return a;
  }
  private static View find(View v) {
    if (v == null) return null;
    String n = v.getClass().getSimpleName();
    if (n.contains("RecentsContainer") || n.equals("RecentsView")) return v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        View f = find(g.getChildAt(i));
        if (f != null) return f;
      }
    }
    return null;
  }
  private void send() {
    ctx.sendBroadcast(new Intent(STATE).setPackage("com.android.systemui")
      .putExtra("visible", visible).putExtra("found", recents.get() != null));
  }
}
