package dev.sakurasnow.navlyric;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
  private SharedPreferences sp;
  private boolean dark;
  private int fg, sub, card, bg, track;
  private LyricView preview;
  private LinearLayout root;

  static boolean isActive() { return Boolean.parseBoolean("false"); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    sp = getSharedPreferences("config", 0);
    dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    bg = dark ? 0xff000000 : 0xfff7f7f7; card = dark ? 0xff242424 : 0xffffffff;
    fg = dark ? 0xfff2f2f2 : 0xff111111; sub = 0xff8c8c93; track = dark ? 0xff404040 : 0xffe8e8e8;
    getWindow().setStatusBarColor(bg);
    getWindow().setNavigationBarColor(bg);
    if (!dark) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(bg);
    scroll.setFitsSystemWindows(true);
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(12), dp(40), dp(12), dp(32));
    scroll.addView(root);
    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    TextView title = text("小白条歌词", 32, fg);
    title.setPadding(dp(16), 0, 0, dp(4));
    bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    RestartIcon restart = new RestartIcon(this, fg);
    restart.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { confirmRestart(); } });
    bar.addView(restart, dp(48), dp(48));
    root.addView(bar);
    TextView state = text(isActive() ? "模块已启用" : "模块未启用，请在 LSPosed 中勾选后重新打开", 14, isActive() ? sub : 0xffe5484d);
    state.setPadding(dp(16), 0, dp(16), dp(8));
    root.addView(state);

    section("运行状态");
    LinearLayout sg = group();
    sHook = stateRow(sg, "系统界面 Hook");
    sLauncher = stateRow(sg, "桌面 Hook（最近任务）");
    sService = stateRow(sg, "SuperLyric 接口");
    sLyric = stateRow(sg, "歌词获取");
    sShow = stateRow(sg, "当前显示");

    section("预览");
    LinearLayout pc = group();
    preview = new LyricView(this);
    pc.setGravity(Gravity.CENTER_HORIZONTAL);
    pc.setPadding(0, dp(18), 0, dp(10));
    pc.addView(preview, -2, -2);
    refresh();

    section("显示");
    LinearLayout g = group();
    toggle(g, "替换小白条", "播放音乐时显示歌词", "enabled", 0);
    toggle(g, "逐字高亮", "按演唱进度填充颜色", "karaoke", 1);
    toggle(g, "测试模式", "不放歌也显示示例歌词", "test", 2);

    toggle(g, "竖屏显示", "竖屏时用歌词替换小白条", "portrait", 7);
    toggle(g, "横屏显示", "横屏时用歌词替换小白条", "landscape", 8);
    toggle(g, "最近任务用小白条", "打开最近任务时切回小白条", "recentsPill", 9);

    section("位置与大小");
    g = group();
    slider(g, "字体大小", "size", 3, 8, 22, "sp");
    slider(g, "水平偏移", "x", 4, -100, 100, "dp");
    slider(g, "距底部高度", "y", 5, -10, 60, "dp");
    slider(g, "最大宽度", "width", 6, 30, 95, "%");

    TextView about = text("关于 夜桜侵雪", 14, 0xff3482ff);
    about.setGravity(Gravity.CENTER);
    about.setPadding(0, dp(24), 0, dp(12));
    about.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://sakurasnow.cn"))); }
      catch (ActivityNotFoundException e) { toast("没有可打开链接的应用"); }
    }});
    root.addView(about, -1, -2);
    setContentView(scroll);
  }

  private TextView sHook, sLauncher, sService, sLyric, sShow;
  private final Handler ui = new Handler();
  private final Runnable poll = new Runnable() { public void run() {
    getContentResolver().notifyChange(Uri.withAppendedPath(LyricController.URI, "ping"), null);
    render();
    ui.postDelayed(this, 1000);
  }};
  @Override protected void onResume() { super.onResume(); ui.post(poll); }
  @Override protected void onPause() { super.onPause(); ui.removeCallbacks(poll); }

  private void render() {
    Bundle b = ConfigProvider.status;
    if (b == null || SystemClock.elapsedRealtime() - ConfigProvider.statusAt > 4000) {
      set(sHook, false, "未响应。检查 LSPosed 作用域，并重启系统界面");
      set(sLauncher, false, "未知"); set(sService, false, "未知");
      set(sLyric, false, "未知"); set(sShow, false, "未知");
      return;
    }
    boolean handle = b.getBoolean("handle");
    set(sHook, handle, handle ? "成功，已找到小白条" : "已注入，但没有找到小白条");
    if (!b.getBoolean("launcher")) set(sLauncher, false, "未响应。勾选“系统桌面”后重启桌面");
    else if (!b.getBoolean("recentsFound")) set(sLauncher, false, "已注入，尚未找到最近任务视图（先打开一次最近任务）");
    else set(sLauncher, true, "成功");
    boolean service = b.getBoolean("service");
    set(sService, service, service ? "已连接" : "未连接。检查 SuperLyric 模块是否启用");
    String line = b.getString("line");
    if (line != null) set(sLyric, true, b.getString("publisher") + "\n" + line);
    else set(sLyric, false, b.getInt("received") > 0 ? "歌词已停止" : "还没收到歌词");
    String reason = b.getString("reason");
    set(sShow, "歌词显示中".equals(reason), reason);
  }
  private void set(TextView t, boolean ok, String s) {
    t.setText(s);
    t.setTextColor(ok ? 0xff2fae60 : sub);
  }
  private TextView stateRow(LinearLayout g, String name) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.VERTICAL);
    row.setPadding(dp(16), dp(10), dp(16), dp(10));
    row.addView(text(name, 16, fg));
    TextView v = text("检测中", 13, sub);
    row.addView(v);
    g.addView(row);
    return v;
  }

  private void confirmRestart() {
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(24), dp(24), dp(24), dp(20));
    GradientDrawable d = new GradientDrawable();
    d.setColor(card); d.setCornerRadius(dp(28));
    box.setBackground(d);
    TextView t = text("重启系统界面", 20, fg);
    t.setGravity(Gravity.CENTER);
    box.addView(t, -1, -2);
    TextView m = text("是否重启系统界面？屏幕会短暂闪烁。", 15, sub);
    m.setGravity(Gravity.CENTER);
    m.setPadding(0, dp(12), 0, dp(20));
    box.addView(m, -1, -2);
    LinearLayout row = new LinearLayout(this);
    row.addView(button("取消", track, fg, new View.OnClickListener() { public void onClick(View v) {
      dialog.dismiss();
    }}), new LinearLayout.LayoutParams(0, dp(48), 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
    lp.leftMargin = dp(12);
    row.addView(button("重启", 0xff3482ff, 0xffffffff, new View.OnClickListener() { public void onClick(View v) {
      dialog.dismiss();
      restartSystemUi();
    }}), lp);
    box.addView(row);
    dialog.setContentView(box);
    dialog.show();
    Window w = dialog.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setGravity(Gravity.BOTTOM);
    w.setLayout(getResources().getDisplayMetrics().widthPixels - dp(24), -2);
    WindowManager.LayoutParams a = w.getAttributes();
    a.y = dp(16);
    w.setAttributes(a);
  }
  private TextView button(String s, int fill, int color, View.OnClickListener l) {
    TextView b = text(s, 16, color);
    b.setGravity(Gravity.CENTER);
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill); d.setCornerRadius(dp(16));
    b.setBackground(d);
    b.setOnClickListener(l);
    return b;
  }
  private void restartSystemUi() {
    new Thread(new Runnable() { public void run() {
      boolean ok;
      try { ok = Runtime.getRuntime().exec(new String[]{"su", "-c", "pkill -f com.android.systemui"}).waitFor() == 0; }
      catch (Exception e) { ok = false; }
      if (!ok) runOnUiThread(new Runnable() { public void run() { toast("重启失败，请检查 Root 授权"); } });
    }}).start();
  }
  private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

  private void refresh() {
    android.database.Cursor q = Config.toCursor(sp);
    q.moveToFirst();
    preview.configure(Config.from(q));
    preview.requestLayout();
    preview.show("让歌词停在小白条的位置", fg, 0.55f);
    preview.setTranslationX(dp(sp.getInt("x", 0)));
  }
  private void save(String k, int v) {
    sp.edit().putInt(k, v).commit();
    getContentResolver().notifyChange(LyricController.URI, null);
    refresh();
  }
  private void toggle(LinearLayout g, String name, String desc, final String key, int i) {
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(dp(16), dp(14), dp(16), dp(14));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    t.addView(text(name, 17, fg));
    t.addView(text(desc, 14, sub));
    row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    final Toggle s = new Toggle(this, sp.getInt(key, Config.DEF[i]) != 0, track);
    row.addView(s, dp(50), dp(28));
    row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      s.on = !s.on; s.invalidate(); save(key, s.on ? 1 : 0);
    }});
    g.addView(row);
  }
  private void slider(LinearLayout g, String name, final String key, int i, int min, int max, final String unit) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(16), dp(14), dp(16), dp(14));
    LinearLayout head = new LinearLayout(this);
    head.addView(text(name, 17, fg), new LinearLayout.LayoutParams(0, -2, 1));
    int cur = sp.getInt(key, Config.DEF[i]);
    final TextView val = text(cur + " " + unit, 14, sub);
    head.addView(val);
    box.addView(head);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(26));
    p.topMargin = dp(10);
    box.addView(new Slider(this, min, max, cur, track, new Slider.Listener() {
      public void changed(int v) { val.setText(v + " " + unit); save(key, v); }
    }), p);
    g.addView(box);
  }
  private void section(String s) {
    TextView t = text(s, 13, sub);
    t.setPadding(dp(16), dp(18), 0, dp(8));
    root.addView(t);
  }
  private LinearLayout group() {
    LinearLayout g = new LinearLayout(this);
    g.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable d = new GradientDrawable();
    d.setColor(card); d.setCornerRadius(dp(16));
    g.setBackground(d);
    root.addView(g, -1, -2);
    return g;
  }
  private TextView text(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s); t.setTextSize(size); t.setTextColor(color);
    return t;
  }
  private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
