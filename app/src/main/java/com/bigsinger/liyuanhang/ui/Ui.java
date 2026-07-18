package com.bigsinger.liyuanhang.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bigsinger.liyuanhang.R;
import com.bigsinger.liyuanhang.model.Album;

public final class Ui {
    private Ui() { }

    public static int dp(Context context, int value) {
        // Layout values are authored on the original 1920px TV artboard. TV density
        // varies wildly between vendors, so pixel-width scaling is more predictable
        // than phone-style dp scaling and preserves the supplied interface proportions.
        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        return Math.max(1, Math.round(value * (screenWidth / 1920f)));
    }

    public static TextView text(Context context, String value, int artboardTextSize) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        // Layout dimensions are scaled from a 1920px artboard. Scaling text with
        // system SP would mix two coordinate systems and clips glyphs on TVs whose
        // logical density differs from their panel resolution.
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(context, artboardTextSize));
        view.setIncludeFontPadding(true);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setSingleLine(true);
        view.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return view;
    }

    public static TextView button(Context context, String value, int artboardTextSize) {
        TextView view = text(context, value, artboardTextSize);
        view.setGravity(Gravity.CENTER);
        view.setFocusable(true);
        view.setClickable(true);
        view.setBackgroundResource(R.drawable.focus_tab);
        view.setPadding(dp(context, 22), dp(context, 10), dp(context, 22), dp(context, 10));
        return view;
    }

    public static FocusFrame albumCard(Context context, Album album, int width, int imageHeight, boolean portrait) {
        FocusFrame card = new FocusFrame(context);
        card.setTag(album);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(Color.rgb(12, 31, 70));
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(R.drawable.placeholder);
        content.addView(image, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, imageHeight)));
        TextView name = text(context, album.name, 20);
        name.setPadding(dp(context, 10), dp(context, 6), dp(context, 10), 0);
        content.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 40)));
        String meta = sectName(album.sect) + (album.total > 1 ? "  ·  全" + album.total + "集" : "");
        TextView info = text(context, meta, 14);
        info.setTextColor(Color.rgb(186, 201, 224));
        info.setPadding(dp(context, 10), 0, dp(context, 10), dp(context, 6));
        content.addView(info, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 30)));
        card.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ImageLoader.get().load(portrait ? album.portraitImage : album.image, image);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(context, width), dp(context, imageHeight + 70));
        params.setMargins(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 14));
        card.setLayoutParams(params);
        return card;
    }

    public static TextView sectionTitle(Context context, String title) {
        TextView view = text(context, "▶  " + title, 28);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setPadding(dp(context, 18), dp(context, 20), 0, dp(context, 4));
        return view;
    }

    public static GradientDrawable colorCard(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(20);
        return drawable;
    }

    public static String sectName(String code) {
        if (code == null) return "戏曲";
        switch (code) {
            case "yuju": return "豫剧";
            case "zaobang": return "枣梆";
            case "hmx": return "黄梅戏";
            case "yueju": return "越剧";
            case "jingju": return "京剧";
            case "pingju": return "评剧";
            case "quju": return "曲剧";
            case "hbbz": return "河北梆子";
            case "xiju": return "锡剧";
            case "chaoju": return "潮剧";
            default: return "戏曲";
        }
    }
}
