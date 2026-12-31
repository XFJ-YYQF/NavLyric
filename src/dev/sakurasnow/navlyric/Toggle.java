package dev.sakurasnow.navlyric;
import android.content.Context;
import android.graphics.*;
import android.view.View;

class Toggle extends View {
  boolean on;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int off;
  Toggle(Context c, boolean on, int off) { super(c); this.on = on; this.off = off; }
  @Override protected void onDraw(Canvas c) {
    float h = getHeight(), w = getWidth();
    p.setColor(on ? 0xff3482ff : off);
    c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
    p.setColor(Color.WHITE);
    c.drawCircle(on ? w - h / 2 : h / 2, h / 2, h / 2 - h * 0.14f, p);
  }
}
