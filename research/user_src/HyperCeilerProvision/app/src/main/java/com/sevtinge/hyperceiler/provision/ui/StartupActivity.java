package com.sevtinge.hyperceiler.provision.ui;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.ImageView;

import com.sevtinge.hyperceiler.provision.R;
import com.sevtinge.hyperceiler.provision.renderengine.GlowController;
import com.sevtinge.hyperceiler.provision.renderengine.RenderViewLayout;
import com.sevtinge.hyperceiler.provision.util.CrashLog;
import com.sevtinge.hyperceiler.provision.util.ErrorScreen;

/**
 * 开屏页。视图结构直接用上游 res/layout/provision_startup_layout.xml，
 * 逻辑照 StartupFragment：RenderViewLayout 以 0.2 比例挂载一个纯黑 View，
 * GlowController 每 16ms 推进 uTime 并把 RuntimeShader 生成的 RenderEffect 设上去；
 * 获得焦点后设 uCircleYOffset 到字标中心，再跑 Logo / 按钮的入场动画。
 */
public class StartupActivity extends Activity {

    private static final long CLICK_GUARD_MS = 2000L;

    private RenderViewLayout mRenderViewLayout;
    private GlowController mGlowController;

    private View mGlowEffectView;
    private ImageView mLogoImage;
    private ImageView mTextLogoImage;
    private View mLogoImageWrapper;
    private View mNextLayout;
    private View mNext;
    private ImageView mNextArrow;

    private boolean mStarted;
    private boolean mFailed;
    private long mLastClickTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashLog.install(this);
        try {
            setContentView(R.layout.provision_startup_layout);
            setupView();
            applyEdgeToEdge();
            applyBottomInset(findViewById(android.R.id.content));
        } catch (Throwable t) {
            mFailed = true;
            ErrorScreen.show(this, t);
        }
    }

    private void setupView() {
        mLogoImage = findViewById(R.id.logo_image);
        mTextLogoImage = findViewById(R.id.text_logo_image);
        mLogoImageWrapper = findViewById(R.id.logo_image_wrapper);
        mNextLayout = findViewById(R.id.next_layout);
        mNext = findViewById(R.id.next);
        mNextArrow = findViewById(R.id.next_arrow);
        mRenderViewLayout = findViewById(R.id.render_view_layout);

        // IS_SUPPORT_WELCOME_ANIM 分支的 else 路径（不走 MiuiBlur，与 Lite 一致）
        mLogoImage.setImageResource(R.drawable.provision_logo_image_lite);
        mTextLogoImage.setImageResource(R.drawable.provision_text_logo_image_lite);
        mNext.setBackgroundResource(R.drawable.provision_next_lite);
        mNextArrow.setVisibility(View.GONE);

        mGlowEffectView = new View(this);
        mRenderViewLayout.attachView(mGlowEffectView, 0.2f, Color.BLACK);
        mGlowController = new GlowController(mGlowEffectView);

        mLogoImage.setVisibility(View.INVISIBLE);
        mLogoImageWrapper.setVisibility(View.INVISIBLE);
        mNextLayout.setVisibility(View.INVISIBLE);

        View.OnClickListener next = v -> enterGuide();
        mNextLayout.setOnClickListener(next);
        mNext.setOnClickListener(next);
        mNextArrow.setOnClickListener(next);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || mStarted || mFailed || mGlowController == null) {
            return;
        }
        mStarted = true;
        try {
            mGlowController.start(true);
            mGlowController.setCircleYOffsetWithView(mLogoImageWrapper, mRenderViewLayout);
        } catch (Throwable t) {
            // 上游 GlowPainter/RuntimeShader 在该设备上不可用时，退回静态同名色渐变，动画照常播。
            CrashLog.write(this, t);
            mGlowController = null;
            mRenderViewLayout.setBackgroundResource(R.drawable.host_glow_fallback);
        }
        try {
            mLogoImage.setVisibility(View.VISIBLE);
            PageAnim.startPageLogoAnim(mLogoImage);

            mLogoImageWrapper.setVisibility(View.VISIBLE);
            PageAnim.startPageLogoAnim(mLogoImageWrapper);

            mNextLayout.setVisibility(View.VISIBLE);
            PageAnim.startPageBtnAnim(mNextLayout, null);
        } catch (Throwable t) {
            mFailed = true;
            ErrorScreen.show(this, t);
        }
    }

    private void enterGuide() {
        long now = System.currentTimeMillis();
        if (Math.abs(now - mLastClickTime) < CLICK_GUARD_MS) {
            return;
        }
        mLastClickTime = now;
        Intent intent = new Intent(this, GuideActivity.class);
        try {
            int[] loc = new int[2];
            mNext.getLocationInWindow(loc);
            int width = (mNext.getWidth() - mNext.getPaddingLeft() - mNext.getPaddingRight()) / 2;
            ActivityOptions options = ActivityOptions.makeScaleUpAnimation(
                    mNext, loc[0], loc[1], Math.max(1, width), Math.max(1, mNext.getHeight()));
            startActivity(intent, options.toBundle());
            overridePendingTransition(0, 0);
        } catch (Throwable t) {
            startActivity(intent);
        }
        finish();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mGlowController != null) {
            mGlowController.stop();
            mGlowController = null;
            mStarted = true; // 回来后不再重放一次入场动画
        }
    }

    private void applyEdgeToEdge() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 28) {
            window.getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
    }

    private void applyBottomInset(View view) {
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottom = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
            v.setPadding(v.getPaddingLeft(), 0, v.getPaddingRight(), bottom);
            return insets;
        });
    }
}
