package com.kdt.mcgui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import androidx.core.content.res.ResourcesCompat;
import git.artdeell.mojo.R;

public class MineButton extends androidx.appcompat.widget.AppCompatButton {
    public MineButton(Context ctx) {
        this(ctx, null);
    }

    public MineButton(Context ctx, AttributeSet attrs) {
        super(ctx, attrs);
        init();
    }

    public void init() {
        setTypeface(ResourcesCompat.getFont(getContext(), R.font.noto_sans_bold));
        setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimensionPixelSize(R.dimen._13ssp));
        setTextColor(Color.WHITE);
        float d = getResources().getDisplayMetrics().density;
        float radius = 16f * d;

        GradientDrawable normal = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#F97316"), Color.parseColor("#EF4444")}
        );
        normal.setCornerRadius(radius);
        normal.setStroke(Math.round(1.5f * d), Color.parseColor("#F59E0B"));

        GradientDrawable pressed = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#EA580C"), Color.parseColor("#DC2626")}
        );
        pressed.setCornerRadius(radius);
        pressed.setStroke(Math.round(1.5f * d), Color.parseColor("#FBBF24"));

        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.parseColor("#2A1F24"));
        disabled.setCornerRadius(radius);
        disabled.setStroke(Math.round(1f * d), Color.parseColor("#47282A"));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[]{}, normal);
        setBackground(states);
    }
}
