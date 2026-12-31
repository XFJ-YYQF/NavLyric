package dev.sakurasnow.navlyric;
import android.content.Context;
import android.graphics.*;
import android.view.*;

/** miuix 风格的粗滑条 */
class Slider extends View {
  interface Listener { void changed(int v); }
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int min, max, track;
  private int value;
  private final Listener l;
  private float downX, downY;
  Slider(Context c, int min, int max, int value, int track, Listener l) {
    super(c); this.min = min; this.max = max; this.value = value; this.track = track; this.l = l;
  }
  @Override protected void onDraw(Canvas c) {
    float h = getHeight(), w = getWidth();
    p.setColor(track);
    c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
    float end = h + (w - h) * (value - min) / (max - min);
    p.setColor(0xff3482ff);
    c.drawRoundRect(new RectF(0, 0, end, h), h / 2, h / 2, p);
    p.setColor(Color.WHITE);
    c.drawCircle(end - h / 2, h / 2, h * 0.28f, p);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); return true; }
    float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
    if (e.getAction() == MotionEvent.ACTION_MOVE && dx > dy) getParent().requestDisallowInterceptTouchEvent(true);
    else if (e.getAction() != MotionEvent.ACTION_UP) return true;
    float f = (e.getX() - getHeight() / 2f) / (getWidth() - getHeight());
    int v = Math.round(min + Math.max(0, Math.min(1, f)) * (max - min));
    if (v != value) { value = v; invalidate(); l.changed(v); }
    return true;
  }
}
