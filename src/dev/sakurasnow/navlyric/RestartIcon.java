package dev.sakurasnow.navlyric;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** 右上角的环形箭头 */
class RestartIcon extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int color;
  RestartIcon(Context c, int color) { super(c); this.color = color; setContentDescription("重启系统界面"); }
  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), cx = w / 2, cy = getHeight() / 2f, r = w * 0.23f;
    p.setColor(color);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(w * 0.055f);
    p.setStrokeCap(Paint.Cap.ROUND);
    c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), -30, 300, false, p);
    double a = Math.toRadians(270);
    float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r, k = w * 0.1f;
    Path arrow = new Path();
    arrow.moveTo(x + k, y);
    arrow.lineTo(x - k * 0.3f, y - k);
    arrow.lineTo(x - k * 0.3f, y + k);
    arrow.close();
    p.setStyle(Paint.Style.FILL);
    c.drawPath(arrow, p);
  }
}
