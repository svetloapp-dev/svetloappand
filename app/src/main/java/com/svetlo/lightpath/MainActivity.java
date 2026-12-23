package com.svetlo.lightpath;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int INK = 0xffeff7ee;
    private static final int MUTED = 0xffa1b9aa;
    private static final int MINT = 0xffbff7bd;
    private static final int GOLD = 0xfff5dba5;
    private static final int PANEL = 0xff172822;
    private static final int EDGE = 0xff2c4337;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final TextView[] levelButtons = new TextView[LightPuzzle.LEVELS.length];
    private SharedPreferences progress;
    private int levelIndex;
    private LightPuzzle puzzle;
    private TextView levelTitle;
    private TextView moves;
    private TextView best;
    private TextView hint;
    private TextView action;
    private LightBoard board;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        progress = getSharedPreferences("light_path", MODE_PRIVATE);
        levelIndex = state == null ? progress.getInt("level", 0) : state.getInt("level");
        levelIndex = Math.max(0, Math.min(levelIndex, LightPuzzle.LEVELS.length - 1));
        puzzle = new LightPuzzle(LightPuzzle.LEVELS[levelIndex],
                state == null ? null : state.getIntArray("cells"),
                state == null ? 0 : state.getInt("moves"));
        buildScreen();
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt("level", levelIndex);
        state.putIntArray("cells", puzzle.cells);
        state.putInt("moves", puzzle.moves);
        super.onSaveInstanceState(state);
    }

    private void buildScreen() {
        ScrollView screen = new ScrollView(this);
        screen.setFillViewport(true);
        screen.setVerticalScrollBarEnabled(false);
        screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff1c332b, 0xff101918, 0xff101918}));

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        screen.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout content = column();
        content.setPadding(dp(20), dp(15), dp(20), dp(22));
        screen.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        screen.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            int inset = Math.max(dp(20), (r - l - dp(540)) / 2);
            if (content.getPaddingLeft() != inset) {
                content.setPadding(inset, dp(15), inset, dp(22));
            }
        });
        setContentView(screen);

        LinearLayout header = row();
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        icon.setBackground(shape(PANEL, 13, EDGE));
        icon.setClipToOutline(true);
        header.addView(icon, new LinearLayout.LayoutParams(dp(43), dp(43)));
        TextView wordmark = label("SVETLO", 15, INK, true);
        wordmark.setLetterSpacing(0.19f);
        LinearLayout.LayoutParams wordmarkParams = new LinearLayout.LayoutParams(0, WRAP, 1);
        wordmarkParams.leftMargin = dp(11);
        header.addView(wordmark, wordmarkParams);
        header.addView(button("关于", MUTED, PANEL, EDGE, this::showAbout),
                new LinearLayout.LayoutParams(dp(70), dp(48)));
        content.addView(header);

        TextView title = label("点亮光径", 39, INK, true);
        add(content, title, 19);
        add(content, label("转动光路，把起点的光送到灯塔。", 15, MUTED, false), 5);

        LinearLayout levels = row();
        for (int index = 0; index < levelButtons.length; index++) {
            final int target = index;
            TextView button = button(String.format(Locale.ROOT, "%02d", index + 1),
                    MUTED, PANEL, EDGE, () -> {
                        if (target != levelIndex) {
                            openLevel(target);
                        }
                    });
            levelButtons[index] = button;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1);
            if (index > 0) {
                params.leftMargin = dp(7);
            }
            levels.addView(button, params);
        }
        add(content, levels, 18);

        LinearLayout card = column();
        card.setPadding(dp(13), dp(12), dp(13), dp(13));
        card.setBackground(shape(PANEL, 23, EDGE));
        add(content, card, 12);

        LinearLayout metrics = row();
        levelTitle = label("", 17, INK, true);
        metrics.addView(levelTitle, new LinearLayout.LayoutParams(0, WRAP, 1));
        moves = label("", 12, MINT, true);
        best = label("", 12, MUTED, false);
        metrics.addView(moves);
        LinearLayout.LayoutParams bestParams = new LinearLayout.LayoutParams(WRAP, WRAP);
        bestParams.leftMargin = dp(12);
        metrics.addView(best, bestParams);
        card.addView(metrics);

        board = new LightBoard();
        add(card, board, 12);

        hint = label("", 13, MUTED, false);
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(card, hint, 10);

        action = button("", MUTED, PANEL, EDGE, () -> {
            int next = puzzle.solved ? (levelIndex + 1) % LightPuzzle.LEVELS.length : levelIndex;
            openLevel(next);
        });
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(MATCH, dp(50));
        actionParams.topMargin = dp(12);
        content.addView(action, actionParams);
    }

    private void openLevel(int index) {
        levelIndex = index;
        puzzle = new LightPuzzle(LightPuzzle.LEVELS[index], null, 0);
        progress.edit().putInt("level", index).apply();
        render();
    }

    private void turnTile(int index, View view) {
        if (!puzzle.canTurn(index)) {
            return;
        }
        puzzle.turn(index);
        view.performHapticFeedback(puzzle.solved
                ? HapticFeedbackConstants.LONG_PRESS : HapticFeedbackConstants.KEYBOARD_TAP);
        int record = progress.getInt(bestKey(levelIndex), 0);
        if (puzzle.solved && (record == 0 || puzzle.moves < record)) {
            progress.edit().putInt(bestKey(levelIndex), puzzle.moves).apply();
        }
        render();
    }

    private void render() {
        for (int index = 0; index < levelButtons.length; index++) {
            boolean selected = levelIndex == index;
            boolean complete = progress.getInt(bestKey(index), 0) > 0;
            TextView button = levelButtons[index];
            button.setText(String.format(Locale.ROOT, "%02d%s", index + 1, complete ? "  ✓" : ""));
            button.setTextColor(selected ? 0xff172822 : MUTED);
            button.setBackground(touchShape(selected ? MINT : PANEL, 14, selected ? 0 : EDGE));
            button.setSelected(selected);
            button.setContentDescription("第 " + (index + 1) + " 关，"
                    + LightPuzzle.LEVELS[index].title + (complete ? "，已点亮" : ""));
        }

        levelTitle.setText(puzzle.level.title);
        moves.setText(puzzle.moves + " 步");
        int record = progress.getInt(bestKey(levelIndex), 0);
        best.setText(record == 0 ? "最佳 —" : "最佳 " + record);
        hint.setText(puzzle.solved ? "灯塔已点亮！" : "点按有光路的方块，顺时针旋转 90°。");
        hint.setTextColor(puzzle.solved ? MINT : MUTED);
        action.setText(puzzle.solved
                ? (levelIndex == LightPuzzle.LEVELS.length - 1 ? "回到第一关  →" : "下一关  →")
                : "↻  重置本关");
        action.setTextColor(puzzle.solved ? 0xff172822 : MUTED);
        action.setBackground(touchShape(puzzle.solved ? MINT : PANEL, 14, puzzle.solved ? 0 : EDGE));
        board.refresh();
    }

    private static String bestKey(int index) {
        return "best_" + index;
    }

    private void showAbout() {
        LinearLayout body = column();
        body.setPadding(dp(24), dp(6), dp(24), dp(4));
        add(body, label("连接光源与灯塔，用更少的步数点亮四条小径。最佳步数会保存在设备上。",
                15, INK, false), 0);

        try (InputStream asset = getAssets().open("googleplay.png")) {
            ImageView store = new ImageView(this);
            store.setImageBitmap(BitmapFactory.decodeStream(asset));
            store.setScaleType(ImageView.ScaleType.FIT_CENTER);
            store.setContentDescription("Google Play");
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, dp(110));
            params.topMargin = dp(16);
            body.addView(store, params);
        } catch (IOException error) {
            add(body, label("Google Play", 14, MUTED, false), 16);
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.app_name)
                .setView(body)
                .setPositiveButton("关闭", null)
                .show();
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return view;
    }

    private TextView button(String text, int color, int fill, int stroke, Runnable click) {
        Button view = new Button(this);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER);
        view.setAllCaps(false);
        view.setMinWidth(0);
        view.setMinimumWidth(0);
        view.setPadding(dp(6), 0, dp(6), 0);
        view.setBackground(touchShape(fill, 14, stroke));
        view.setOnClickListener(v -> click.run());
        return view;
    }

    private void add(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        params.topMargin = dp(margin);
        parent.addView(child, params);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setCornerRadius(dp(radius));
        if (stroke != 0) {
            background.setStroke(dp(1), stroke);
        }
        return background;
    }

    private RippleDrawable touchShape(int fill, int radius, int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(0x3798a99a),
                shape(fill, radius, stroke), null);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class LightBoard extends ViewGroup {
        private final int gap = dp(5);
        private int cellSize;

        LightBoard() {
            super(MainActivity.this);
            for (int index = 0; index < LightPuzzle.CELL_COUNT; index++) {
                addView(new Tile(index), new LayoutParams(WRAP, WRAP));
            }
        }

        void refresh() {
            for (int index = 0; index < getChildCount(); index++) {
                ((Tile) getChildAt(index)).refresh();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            cellSize = Math.max(0, (width - gap * (LightPuzzle.SIZE - 1)) / LightPuzzle.SIZE);
            int childSize = MeasureSpec.makeMeasureSpec(cellSize, MeasureSpec.EXACTLY);
            for (int i = 0; i < getChildCount(); i++) {
                getChildAt(i).measure(childSize, childSize);
            }
            setMeasuredDimension(width, cellSize * LightPuzzle.SIZE + gap * (LightPuzzle.SIZE - 1));
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int boardWidth = cellSize * LightPuzzle.SIZE + gap * (LightPuzzle.SIZE - 1);
            int inset = (right - left - boardWidth) / 2;
            for (int index = 0; index < getChildCount(); index++) {
                int x = inset + index % LightPuzzle.SIZE * (cellSize + gap);
                int y = index / LightPuzzle.SIZE * (cellSize + gap);
                getChildAt(index).layout(x, y, x + cellSize, y + cellSize);
            }
        }
    }

    private final class Tile extends View {
        private static final int TRACK = 0xff6a8878;
        private final int index;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF bounds = new RectF();

        Tile(int index) {
            super(MainActivity.this);
            this.index = index;
            setOnClickListener(v -> turnTile(index, v));
            setForeground(new RippleDrawable(ColorStateList.valueOf(0x4888ba99),
                    null, shape(0xffffffff, 9, 0)));
        }

        void refresh() {
            boolean actionable = puzzle.canTurn(index);
            setClickable(actionable);
            setFocusable(actionable);
            int links = puzzle.cells[index];
            setImportantForAccessibility(links == 0 ? IMPORTANT_FOR_ACCESSIBILITY_NO
                    : IMPORTANT_FOR_ACCESSIBILITY_YES);
            String position = "第 " + (index / LightPuzzle.SIZE + 1) + " 行第 "
                    + (index % LightPuzzle.SIZE + 1) + " 列";
            String type = index == puzzle.level.source ? "光源"
                    : index == puzzle.level.destination ? "灯塔" : "光路";
            String directions = "";
            String[] labels = {"上", "右", "下", "左"};
            for (int direction = 0; direction < labels.length; direction++) {
                if ((links & (1 << direction)) != 0) {
                    directions += (directions.isEmpty() ? "" : "和") + labels[direction];
                }
            }
            setContentDescription(position + "，" + type + "朝" + directions
                    + (puzzle.lit[index] ? "，已点亮" : ""));
            invalidate();
        }

        @Override
        public CharSequence getAccessibilityClassName() {
            return isClickable() ? Button.class.getName() : super.getAccessibilityClassName();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float side = getWidth();
            float mid = side / 2;
            float radius = dp(9);
            int links = puzzle.cells[index];
            boolean lit = puzzle.lit[index];
            boolean source = index == puzzle.level.source;
            boolean destination = index == puzzle.level.destination;
            int color = destination ? GOLD : lit ? MINT : TRACK;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(lit ? 0xff315445 : links == 0 ? 0xff1b2c25 : 0xff233a30);
            bounds.set(0, 0, side, side);
            canvas.drawRoundRect(bounds, radius, radius, paint);
            if (links == 0) {
                paint.setColor(0xff345045);
                canvas.drawCircle(mid, mid, dp(1.6f), paint);
                return;
            }

            float[] x = {mid, side, mid, 0};
            float[] y = {0, mid, side, mid};
            int first = Integer.numberOfTrailingZeros(links);
            int last = 31 - Integer.numberOfLeadingZeros(links);
            path.reset();
            path.moveTo(x[first], y[first]);
            path.quadTo(mid, mid, source || destination ? mid : x[last],
                    source || destination ? mid : y[last]);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            if (lit) {
                paint.setColor(0xff5b8f70);
                paint.setStrokeWidth(dp(9));
                canvas.drawPath(path, paint);
            }
            paint.setColor(color);
            paint.setStrokeWidth(dp(lit ? 3.5f : 3));
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            if (source) {
                canvas.drawCircle(mid, mid, dp(7), paint);
            } else if (destination) {
                path.reset();
                path.moveTo(mid, mid - dp(9));
                path.lineTo(mid + dp(8), mid);
                path.lineTo(mid, mid + dp(9));
                path.lineTo(mid - dp(8), mid);
                path.close();
                if (!lit) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(2));
                }
                canvas.drawPath(path, paint);
            }
        }
    }
}
