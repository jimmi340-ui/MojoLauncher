package com.kdt.mcgui;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.*;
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
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#22C55E"), Color.parseColor("#16A34A")}
        );
        normal.setCornerRadius(radius);
        normal.setStroke(Math.round(1.5f * d), Color.parseColor("#86EFAC"));

        GradientDrawable pressed = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#16A34A"), Color.parseColor("#15803D")}
        );
        pressed.setCornerRadius(radius);
        pressed.setStroke(Math.round(1.5f * d), Color.parseColor("#4ADE80"));

        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.parseColor("#2F3A46"));
        disabled.setCornerRadius(radius);
        disabled.setStroke(Math.round(1f * d), Color.parseColor("#475569"));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[]{}, normal);

        setBackground(states);
    }
}
