package org.jhotdraw.draw.figure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.List;
import org.jhotdraw.draw.event.FigureEvent;
import org.jhotdraw.draw.event.FigureListenerAdapter;
import org.jhotdraw.draw.event.TransformEdit;
import org.junit.jupiter.api.Test;

/**
 * Characterization tests for TransformEdit. Written BEFORE the refactoring and run again after
 * it: they pin down the observable behaviour (position, change events, balanced
 * willChange/changed calls) that the refactoring must preserve.
 */
public class TransformEditTest {

  private static final double EPS = 1e-9;

  /** Counts figureChanged events fired by a figure. */
  private static class ChangeCounter extends FigureListenerAdapter {
    int count;

    @Override
    public void figureChanged(FigureEvent e) {
      count++;
    }
  }

  private static AffineTransform translate(double dx, double dy) {
    return AffineTransform.getTranslateInstance(dx, dy);
  }

  private static void assertBounds(Figure f, double x, double y, double w, double h) {
    Rectangle2D.Double b = f.getBounds();
    assertEquals(x, b.x, EPS);
    assertEquals(y, b.y, EPS);
    assertEquals(w, b.width, EPS);
    assertEquals(h, b.height, EPS);
  }

  @Test
  public void redoMovesLeafFigureAndFiresOneChange() {
    RectangleFigure rect = new RectangleFigure(10, 20, 30, 40);
    ChangeCounter counter = new ChangeCounter();
    rect.addFigureListener(counter);
    TransformEdit edit = new TransformEdit(rect, translate(5, 7));

    edit.undo(); // an edit is created after the move happened, so undo first
    edit.redo();

    assertBounds(rect, 10, 20, 30, 40);
    assertEquals(2, counter.count, "undo and redo each fire exactly one change event");
    assertEquals(0, rect.getChangingDepth(), "willChange/changed must stay balanced");
  }

  @Test
  public void undoMovesLeafFigureBackByInverseTransform() {
    RectangleFigure rect = new RectangleFigure(10, 20, 30, 40);
    TransformEdit edit = new TransformEdit(rect, translate(5, 7));

    edit.undo();

    assertBounds(rect, 5, 13, 30, 40);
    assertEquals(0, rect.getChangingDepth());
  }

  @Test
  public void undoMovesGroupAndAllItsChildren() {
    RectangleFigure rect = new RectangleFigure(0, 0, 10, 10);
    EllipseFigure ellipse = new EllipseFigure(20, 20, 10, 10);
    GroupFigure group = new GroupFigure();
    group.add(rect);
    group.add(ellipse);
    ChangeCounter groupCounter = new ChangeCounter();
    group.addFigureListener(groupCounter);
    TransformEdit edit = new TransformEdit(group, translate(-3, 4));

    edit.undo();

    assertBounds(rect, 3, -4, 10, 10);
    assertBounds(ellipse, 23, 16, 10, 10);
    assertBounds(group, 3, -4, 30, 30);
    assertEquals(1, groupCounter.count);
    assertEquals(0, group.getChangingDepth());
    assertEquals(0, rect.getChangingDepth());
    assertEquals(0, ellipse.getChangingDepth());
  }

  @Test
  public void undoThenRedoOnSeveralFiguresRestoresAllPositions() {
    RectangleFigure a = new RectangleFigure(0, 0, 10, 10);
    RectangleFigure b = new RectangleFigure(50, 50, 5, 5);
    TransformEdit edit = new TransformEdit(List.of(a, b), translate(10, 0));

    edit.undo();
    assertBounds(a, -10, 0, 10, 10);
    assertBounds(b, 40, 50, 5, 5);

    edit.redo();
    assertBounds(a, 0, 0, 10, 10);
    assertBounds(b, 50, 50, 5, 5);
  }
}
