package dev.sakurasnow.navlyric;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public class LyricView extends View {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private Config cfg = new Config();
  private String text = "";
  private int color = Color.WHITE;
  private float progress;
  private long changed;

  public LyricView(Context c) { super(c); }
  private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

  void configure(Config c) {
    cfg = c;
    paint.setTextSize(c.size * getResources().getDisplayMetrics().scaledDensity);
    paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    invalidate();
  }

  void show(String t, int c, float p) {
    if (!t.equals(text)) { text = t; changed = android.os.SystemClock.uptimeMillis(); }
    else if (c == color && p == progress && android.os.SystemClock.uptimeMillis() - changed > 250) return;
    color = c; progress = p;
    invalidate();
  }

  @Override protected void onMeasure(int w, int h) {
    int width = (int) (getResources().getDisplayMetrics().widthPixels * cfg.width / 100f);
    Paint.FontMetrics f = paint.getFontMetrics();
    setMeasuredDimension(width, (int) (f.descent - f.ascent + dp(6)));
  }

  @Override protected void onDraw(Canvas c) {
    float tw = paint.measureText(text), w = getWidth();
    float x = tw <= w ? (w - tw) / 2 : -Math.max(0, Math.min(tw - w, tw * progress - w / 2));
    float in = Math.min(1f, (android.os.SystemClock.uptimeMillis() - changed) / 220f);
    if (in < 1f) postInvalidateOnAnimation();
    float ease = 1 - (1 - in) * (1 - in);
    Paint.FontMetrics f = paint.getFontMetrics();
    float y = dp(3) - f.ascent + (1 - ease) * dp(6);
    int rgb = color & 0x00ffffff;
    paint.setColor(rgb | ((int) ((cfg.karaoke ? 110 : 235) * ease) << 24));
    c.drawText(text, x, y, paint);
    if (cfg.karaoke) {
      c.save();
      c.clipRect(x, 0, x + tw * progress, getHeight());
      paint.setColor(rgb | ((int) (245 * ease) << 24));
      c.drawText(text, x, y, paint);
      c.restore();
    }
  }
}
