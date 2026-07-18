package com.bigsinger.liyuanhang.ui;

import android.view.KeyEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Deterministic row-based navigation, independent from touch-oriented Android focus guesses. */
public final class DpadNavigator {
    private final List<List<View>> rows = new ArrayList<>();
    private final Map<View, Position> positions = new IdentityHashMap<>();

    public void clear() {
        rows.clear();
        positions.clear();
    }

    public void addRow(List<? extends View> views) {
        List<View> active = new ArrayList<>();
        for (View view : views) if (view != null && view.getVisibility() == View.VISIBLE) active.add(view);
        if (active.isEmpty()) return;
        int row = rows.size();
        rows.add(active);
        for (int column = 0; column < active.size(); column++) {
            View view = active.get(column);
            positions.put(view, new Position(row, column));
            view.setOnKeyListener(this::onKey);
        }
    }

    public boolean focusFirst() {
        return !rows.isEmpty() && !rows.get(0).isEmpty() && rows.get(0).get(0).requestFocus();
    }

    private boolean onKey(View current, int keyCode, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        Position position = positions.get(current);
        if (position == null) return false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return moveHorizontal(position, -1);
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return moveHorizontal(position, 1);
            case KeyEvent.KEYCODE_DPAD_UP:
                return moveVertical(current, position, -1);
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return moveVertical(current, position, 1);
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                current.performClick();
                return true;
            default:
                return false;
        }
    }

    private boolean moveHorizontal(Position position, int delta) {
        List<View> row = rows.get(position.row);
        int next = position.column + delta;
        if (next < 0 || next >= row.size()) return true;
        row.get(next).requestFocus();
        return true;
    }

    private boolean moveVertical(View current, Position position, int delta) {
        int targetRow = position.row + delta;
        while (targetRow >= 0 && targetRow < rows.size() && rows.get(targetRow).isEmpty()) targetRow += delta;
        if (targetRow < 0 || targetRow >= rows.size()) return true;
        List<View> candidates = rows.get(targetRow);
        int[] source = center(current);
        View best = candidates.get(0);
        int bestDistance = Integer.MAX_VALUE;
        for (View candidate : candidates) {
            int distance = Math.abs(center(candidate)[0] - source[0]);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        best.requestFocus();
        return true;
    }

    private int[] center(View view) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return new int[]{location[0] + view.getWidth() / 2, location[1] + view.getHeight() / 2};
    }

    private static final class Position {
        final int row;
        final int column;
        Position(int row, int column) { this.row = row; this.column = column; }
    }
}
