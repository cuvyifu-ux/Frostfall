package com.sevtinge.hyperceiler.provision.ui;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

/**
 * 上游 AnimHelper 的入场动画时序（用的 Folme，本工程不引入 fan.miux）。
 * 参数逐项照抄 library/provision/.../utils/AnimHelper.java：
 *
 * logo：scale 0.5 → 0.95（sinOut 440ms）→ 1.0（cubicOut 700ms）；alpha 0 → 1，延迟 60ms
 * button：alpha 0、scale 0.9 → 1（cubicOut 450ms），延迟 1340ms
 */
public final class PageAnim {

    private static final Interpolator SIN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(float t) {
            return (float) Math.sin(t * Math.PI / 2.0);
        }
    };

    private static final Interpolator CUBIC_OUT = new PathInterpolator(0.215f, 0.61f, 0.355f, 1f);

    private PageAnim() {
    }

    public static void startPageLogoAnim(View view) {
        if (view == null) {
            return;
        }
        view.setScaleX(0.5f);
        view.setScaleY(0.5f);
        view.setAlpha(0f);

        Animator mid = scale(view, 0.5f, 0.95f, 440L, SIN_OUT);
        Animator end = scale(view, 0.95f, 1f, 700L, CUBIC_OUT);
        AnimatorSet set = new AnimatorSet();
        set.play(end).after(mid);
        set.start();

        ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f);
        alpha.setDuration(700L);
        alpha.setStartDelay(60L);
        alpha.setInterpolator(CUBIC_OUT);
        alpha.start();
    }

    public static void startPageBtnAnim(View view, Animator.AnimatorListener listener) {
        if (view == null) {
            return;
        }
        view.setAlpha(0f);
        view.setScaleX(0.9f);
        view.setScaleY(0.9f);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(view, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(view, "scaleX", 0.9f, 1f),
                ObjectAnimator.ofFloat(view, "scaleY", 0.9f, 1f));
        set.setDuration(450L);
        set.setStartDelay(1340L);
        set.setInterpolator(CUBIC_OUT);
        if (listener != null) {
            set.addListener(listener);
        }
        set.start();
    }

    private static Animator scale(View view, float from, float to, long duration, Interpolator interpolator) {
        ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(
                view,
                android.animation.PropertyValuesHolder.ofFloat("scaleX", from, to),
                android.animation.PropertyValuesHolder.ofFloat("scaleY", from, to));
        animator.setDuration(duration);
        animator.setInterpolator(interpolator);
        return animator;
    }
}
