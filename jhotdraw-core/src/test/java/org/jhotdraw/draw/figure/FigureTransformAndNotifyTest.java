package org.jhotdraw.draw.figure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import org.jhotdraw.draw.event.FigureEvent;
import org.jhotdraw.draw.event.FigureListenerAdapter;
import org.junit.jupiter.api.Test;

/** Unit tests for the new {@link Figure#transformAndNotify(AffineTransform)} method. */
public class FigureTransformAndNotifyTest {

  private static final double EPS = 1e-9;

  private static class ChangeCounter extends FigureListenerAdapter {
    int changed;
    int invalidated;

    @Override
    public void figureChanged(FigureEvent e) {
      changed++;
    }

    @Override
    public void areaInvalidated(FigureEvent e) {
      invalidated++;
    }
  }

  @Test
  public void movesLeafFigure() {
    RectangleFigure rect = new RectangleFigure(10, 20, 30, 40);

    rect.transformAndNotify(AffineTransform.getTranslateInstance(5, -5));

    Rectangle2D.Double b = rect.getBounds();
    assertEquals(15, b.x, EPS);
    assertEquals(15, b.y, EPS);
    assertEquals(30, b.width, EPS);
    assertEquals(40, b.height, EPS);
  }

  @Test
  public void firesInvalidateBeforeAndChangeAfterExactlyOnce() {
    RectangleFigure rect = new RectangleFigure(0, 0, 10, 10);
    ChangeCounter counter = new ChangeCounter();
    rect.addFigureListener(counter);

    rect.transformAndNotify(AffineTransform.getTranslateInstance(1, 1));

    assertEquals(1, counter.invalidated, "willChange() must be called once");
    assertEquals(1, counter.changed, "changed() must be called once");
    assertEquals(0, rect.getChangingDepth(), "willChange/changed must stay balanced");
  }

  @Test
  public void movesEveryChildOfAGroup() {
    RectangleFigure rect = new RectangleFigure(0, 0, 10, 10);
    EllipseFigure ellipse = new EllipseFigure(20, 20, 10, 10);
    GroupFigure group = new GroupFigure();
    group.add(rect);
    group.add(ellipse);

    group.transformAndNotify(AffineTransform.getTranslateInstance(100, 0));

    assertEquals(100, rect.getBounds().x, EPS);
    assertEquals(120, ellipse.getBounds().x, EPS);
    assertEquals(100, group.getBounds().x, EPS);
    assertEquals(0, group.getChangingDepth());
    assertEquals(0, rect.getChangingDepth());
    assertEquals(0, ellipse.getChangingDepth());
  }

  @Test
  public void worksInsideAnOuterWillChangeBlock() {
    RectangleFigure rect = new RectangleFigure(0, 0, 10, 10);
    ChangeCounter counter = new ChangeCounter();
    rect.addFigureListener(counter);

    rect.willChange();
    rect.transformAndNotify(AffineTransform.getTranslateInstance(1, 0));
    assertEquals(0, counter.changed, "no event while an outer change is still open");
    rect.changed();

    assertEquals(1, counter.changed);
    assertEquals(0, rect.getChangingDepth());
  }

  @Test
  public void changedWithoutWillChangeStillThrows() {
    // guards the protocol that transformAndNotify now encapsulates
    assertThrows(IllegalStateException.class, () -> new RectangleFigure().changed());
  }
}
