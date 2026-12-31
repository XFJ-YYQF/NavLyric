package dev.sakurasnow.navlyric;
import android.graphics.Canvas;
import android.util.Log;
import android.view.View;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
  static final String HANDLE = "com.android.systemui.navigationbar.gestural.NavigationHandle";
  static void log(String s) {
    Log.i("NavLyric", s);
    XposedBridge.log("NavLyric: " + s);
  }
  public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) throws Throwable {
    if (p.packageName.equals("dev.sakurasnow.navlyric")) {
      XposedHelpers.findAndHookMethod(XposedHelpers.findClass("dev.sakurasnow.navlyric.MainActivity", p.classLoader), "isActive",
        new XC_MethodHook() { protected void afterHookedMethod(MethodHookParam m) { m.setResult(true); } });
      return;
    }
    if (p.packageName.equals("com.miui.home")) {
      try { RecentsWatcher.hook(); log("launcher hooked"); }
      catch (Throwable t) { log("launcher hook failed: " + Log.getStackTraceString(t)); }
      return;
    }
    if (!p.packageName.equals("com.android.systemui")) return;
    log("loaded into " + p.packageName + " v1.0");
    try {
      final Class<?> c = XposedHelpers.findClass(HANDLE, p.classLoader);
      XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", new XC_MethodHook() {
        protected void afterHookedMethod(MethodHookParam m) {
          if (m.thisObject.getClass() == c) LyricController.attach((View) m.thisObject);
        }
      });
      XposedHelpers.findAndHookMethod(c, "onDraw", Canvas.class, new XC_MethodHook() {
        protected void beforeHookedMethod(MethodHookParam m) {
          if (m.thisObject.getClass() == c) LyricController.ensure((View) m.thisObject);
          if (LyricController.replaces((View) m.thisObject)) m.setResult(null);
        }
      });
      log("hooks installed");
    } catch (Throwable t) { log("hook failed: " + Log.getStackTraceString(t)); }
  }
}
