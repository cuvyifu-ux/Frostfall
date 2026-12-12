package com.sevtinge.hyperceiler.provision.ui;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;

import com.sevtinge.hyperceiler.provision.R;
import com.sevtinge.hyperceiler.provision.util.CrashLog;
import com.sevtinge.hyperceiler.provision.util.ErrorScreen;
import com.sevtinge.hyperceiler.provision.widget.PermissionItemView;

/**
 * 新手引导三页，内容区全部用上游布局：
 *  1. 权限设置 —— provision_permission_layout（四个 PermissionItemView）
 *  2. 基础设置 —— 上游该页由 Preference 动态构建，这里用同一个 PermissionItemView 承载同名文案
 *  3. 设置完毕 —— provision_congratulation_layout（Logo 重入场 + 「开始使用」）
 * 翻页动画沿用上游 anim/enter_home_anim 的位移+淡入量级。
 */
public class GuideActivity extends Activity {

    private android.view.ViewGroup mPageHost;
    private View[] mPages = new View[4];
    private int mIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashLog.install(this);
        try {
            setContentView(R.layout.activity_guide);
            applyBars();
            mPageHost = findViewById(R.id.page_host);
            buildPages();
            showPage(0, false);
        } catch (Throwable t) {
            ErrorScreen.show(this, t);
        }
    }

    private void buildPages() {
        Resources res = getResources();

        View terms = getLayoutInflater().inflate(R.layout.guide_page_terms, mPageHost, false);
        setTitleArea(terms, res.getString(R.string.provision_terms_and_statement_title), null);
        TextView privacy = terms.findViewById(R.id.privacy);
        privacy.setText(enhanceTermsTitle());
        privacy.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        privacy.setLinksClickable(true);
        android.widget.CheckBox agree = terms.findViewById(R.id.checkbox_agree);
        agree.setVisibility(View.VISIBLE);
        agree.setText(R.string.provision_agree_terms);
        // 平台 CheckBox 默认沿用 Material 主题的 tint，这里换成 Miuix 圆形/方块勾选样式并清掉 tint
        agree.setButtonDrawable(R.drawable.miuix_checkbox);
        agree.setButtonTintList(null);
        TextView agreeButton = terms.findViewById(R.id.btn_next);
        agreeButton.setText(R.string.provision_agree_and_next);
        agreeButton.setEnabled(false);
        agree.setOnCheckedChangeListener((buttonView, checked) -> agreeButton.setEnabled(checked));
        agreeButton.setOnClickListener(v -> goNext());

        View permission = getLayoutInflater().inflate(R.layout.guide_page_permission, mPageHost, false);
        setTitleArea(permission, res.getString(R.string.provision_permission_settings_title),
                res.getString(R.string.provision_set_permission_later));
        ((PermissionItemView) permission.findViewById(R.id.network))
                .setItemTitle(R.string.provision_permission_internet);
        ((PermissionItemView) permission.findViewById(R.id.root))
                .setItemTitle(R.string.provision_permission_root);
        ((PermissionItemView) permission.findViewById(R.id.installed_apps))
                .setItemTitle(R.string.provision_permission_installed_apps);
        ((PermissionItemView) permission.findViewById(R.id.lsp))
                .setItemTitle(R.string.provision_permission_lsp);
        permission.findViewById(R.id.btn_next).setOnClickListener(v -> goNext());

        View basic = getLayoutInflater().inflate(R.layout.guide_page_basic, mPageHost, false);
        setTitleArea(basic, res.getString(R.string.provision_basic_settings_title), null);
        ((PermissionItemView) basic.findViewById(R.id.row_icon))
                .setItemTitle(R.string.provision_basic_settings_hide_app_icon);
        ((PermissionItemView) basic.findViewById(R.id.row_scope_sync))
                .setItemTitle(R.string.provision_basic_settings_scope_sync);
        ((PermissionItemView) basic.findViewById(R.id.row_scope))
                .setItemTitle(R.string.provision_basic_settings_icon);
        basic.findViewById(R.id.btn_next).setOnClickListener(v -> goNext());

        View congrats = getLayoutInflater().inflate(R.layout.provision_congratulation_layout, mPageHost, false);
        TextView state = congrats.findViewById(R.id.system_state_text);
        state.setText(R.string.provision_congratulation_label);
        congrats.findViewById(R.id.next).setOnClickListener(v -> finish());

        mPages[0] = terms;
        mPages[1] = permission;
        mPages[2] = basic;
        mPages[3] = congrats;
        for (View page : mPages) {
            page.setVisibility(View.GONE);
            mPageHost.addView(page);
        }
    }

    private void setTitleArea(View page, String title, String subtitle) {
        TextView titleView = page.findViewById(R.id.provision_title);
        titleView.setText(title);
        TextView subView = page.findViewById(R.id.provision_sub_title);
        View subLayout = page.findViewById(R.id.provision_lyt_subtitle);
        if (subtitle == null) {
            subLayout.setVisibility(View.GONE);
            subView.setVisibility(View.GONE);
        } else {
            subLayout.setVisibility(View.VISIBLE);
            subView.setVisibility(View.VISIBLE);
            subView.setText(subtitle);
        }
    }

    private void goNext() {
        if (mIndex < mPages.length - 1) {
            showPage(mIndex + 1, true);
        }
    }

    private void showPage(int index, boolean animate) {
        View in = mPages[index];
        View out = mIndex == index ? null : mPages[mIndex];
        mIndex = index;
        in.setVisibility(View.VISIBLE);
        if (!animate) {
            in.setAlpha(1f);
            in.setTranslationX(0f);
            return;
        }
        int dp24 = dp(24);
        in.setAlpha(0f);
        in.setTranslationX(dp24);
        in.animate().alpha(1f).translationX(0f).setDuration(320).start();
        if (out != null) {
            out.animate().alpha(0f).translationX(-dp24).setDuration(220)
                    .withEndAction(() -> out.setVisibility(View.GONE)).start();
        }
    }

    /** 与上游 TermsAndStatementFragment.enhanceTermsTitle 一致：把 annotation 标记的协议名染成链接色。 */
    private CharSequence enhanceTermsTitle() {
        CharSequence raw = getText(R.string.provision_terms_of_use_label_use_network_china);
        android.text.SpannableString spannable = new android.text.SpannableString(raw);
        android.text.Annotation[] annotations = spannable.getSpans(0, spannable.length(), android.text.Annotation.class);
        int color = getResources().getColor(R.color.provision_button_text_high_color_light, getTheme());
        for (android.text.Annotation annotation : annotations) {
            int start = spannable.getSpanStart(annotation);
            int end = spannable.getSpanEnd(annotation);
            spannable.removeSpan(annotation);
            if (end > start) {
                spannable.setSpan(new android.text.style.ForegroundColorSpan(color), start, end,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return new android.text.SpannableStringBuilder(spannable);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void applyBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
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
        findViewById(android.R.id.content).setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getInsets(WindowInsets.Type.statusBars()).top;
            int bottom = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
            v.setPadding(0, top, 0, bottom);
            return insets;
        });
    }
}
