package com.reawork.tftpatcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class VehicleHandshakeActivity extends Activity implements VehicleBleClient.Listener {
    private static final int REQUEST_PERMISSIONS = 2001;
    private static final int REQUEST_PICK_DIS_FIRMWARE = 2002;
    private static final int REQUEST_PICK_TFT_FIRMWARE = 2003;
    private static final String FIRMWARE_MZMIX_V1 = "MZMIX2024";
    private static final String FIRMWARE_MZMIX_V2 = "未测试固件";
    private static final String DIS_STOCK_ASSET =
            "DIS_WMDLB25FKA0960_v601_blueEncrypt.bin";
    private static final String DIS_STOCK_SHA256 =
            "7b1fe3e991e46bd17ae0f5bfd817efcaa00b94a4c895b58752c1e3742321e6f5";
    private static final String DIS_SPEED_ASSET =
            "DIS_WMDLB25FKA0960_v601_speed.bin";
    private static final String DIS_SPEED_SHA256 =
            "896707acff852ba2c8902ad6c9b424690130e72b3b2f5094ea0f0b3939b99973";
    private static final String DIS_UNLOCK_VOLTAGE_V1_ASSET =
            "DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v1_blueEncrypt.bin";
    private static final String DIS_UNLOCK_VOLTAGE_V1_SHA256 =
            "aa3f4c55aab061a9b5f76fc685369572c4e5a19d352325501c93997c66763260";
    private static final String DIS_UNLOCK_VOLTAGE_V2_ASSET =
            "DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v2_index33_blueEncrypt.bin";
    private static final String DIS_UNLOCK_VOLTAGE_V2_SHA256 =
            "eefcb3c7a4a13f295e041a79b0ff09ac0cc434e37a0f8db7102446c5ae1c74dc";
    private static final String DIS_STOCK_VOLTAGE_V1_ASSET =
            "DIS_WMDLB25FKA0960_v601_time_voltage_v1_blueEncrypt.bin";
    private static final String DIS_STOCK_VOLTAGE_V1_SHA256 =
            "406b2d3bc67ca73159d2308975d3db827d80671427859fbf133c3147034d803a";
    private static final String DIS_STOCK_VOLTAGE_V2_ASSET =
            "DIS_WMDLB25FKA0960_v601_time_voltage_v2_index33_blueEncrypt.bin";
    private static final String DIS_STOCK_VOLTAGE_V2_SHA256 =
            "9374be930b5c176270a3c2e0001a9fbfe8b1ac5095c890a1db170822beaf23e5";
    private static final int DIS_ENCRYPTED_SIZE = 385024;
    private static final String TFT_CUSTOM_ASSET =
            "TFT_Z019CYX25E8C8297_v341_custom_eye_blueEncrypt.bin";
    private static final String TFT_CUSTOM_SHA256 =
            "7888e9b90254df5e74bfef99e1c44c8ea9a76759ccf09da804af137222bf1929";
    private static final String TFT_STOCK_ASSET =
            "TFT_Z019CYX25E8C8297_v341_blueEncrypt.bin";
    private static final String TFT_STOCK_SHA256 =
            "6610f143cc2c11b0ede7815db923e775f0751aea42653995b7eb063c02583bfa";
    private static final int TFT_ENCRYPTED_SIZE = 1791280;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable finishScanRunnable = this::finishScan;
    private final Map<String, ScanHit> scanHits = new LinkedHashMap<>();

    private BluetoothAdapter adapter;
    private VehicleBleClient client;
    private PairingKeyStore keyStore;
    private Button scanButton;
    private Button unfilteredScanButton;
    private Button pairButton;
    private Button cachedLoginButton;
    private TextInputLayout firmwareSelector;
    private MaterialAutoCompleteTextView firmwareDropdown;
    private PopupWindow firmwarePopup;
    private Button disStockButton;
    private Button disSpeedButton;
    private Button disUnlockVoltageButton;
    private Button disStockVoltageButton;
    private Button tftCustomButton;
    private Button tftStockButton;
    private Button selectDisFirmwareButton;
    private Button writeSelectedDisButton;
    private Button selectTftFirmwareButton;
    private Button writeSelectedTftButton;
    private Button disconnectButton;
    private TextView statusView;
    private TextView reportView;
    private TextView customFirmwareInfo;
    private boolean scanning;
    private boolean pendingUnfilteredScan;
    private boolean activeScanUnfiltered;
    private boolean pairingInProgress;
    private boolean otaInProgress;
    private boolean lightCommandInProgress;
    private int lastHandleLightColor = 0xFFFF40A0;
    private byte[] selectedDisFirmware;
    private byte[] selectedTftFirmware;
    private String selectedDisFirmwareName = "";
    private String selectedTftFirmwareName = "";
    private String selectedDisFirmwareSha256 = "";
    private String selectedTftFirmwareSha256 = "";
    private String selectedFirmware = FIRMWARE_MZMIX_V2;
    private VehicleBleClient.Identity currentIdentity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(5, 6, 9));
        getWindow().setNavigationBarColor(Color.rgb(5, 6, 9));
        BluetoothManager manager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        adapter = manager == null ? null : manager.getAdapter();
        keyStore = new PairingKeyStore(this);
        client = new VehicleBleClient(this, this);
        ScrollView content = createContentView();
        content.setAlpha(0f);
        setContentView(content);
        content.animate()
                .alpha(1f)
                .setDuration(380)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    private ScrollView createContentView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(5, 6, 9));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(28));
        GradientDrawable backdrop = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        Color.rgb(4, 5, 8),
                        Color.rgb(10, 12, 17),
                        Color.rgb(28, 9, 14)
                }
        );
        root.setBackground(backdrop);
        scroll.addView(root);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(16), dp(16), dp(16), dp(16));
        hero.setBackground(createCardBackground(
                Color.rgb(18, 20, 26),
                Color.rgb(48, 49, 59),
                24
        ));
        root.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.app_icon_eye);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(82), dp(82));
        iconParams.rightMargin = dp(16);
        hero.addView(icon, iconParams);

        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        hero.addView(heroText, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        TextView eyebrow = new TextView(this);
        eyebrow.setText("恶世科技");
        eyebrow.setTextColor(Color.rgb(238, 75, 88));
        eyebrow.setTextSize(10);
        eyebrow.setTypeface(Typeface.DEFAULT_BOLD);
        eyebrow.setLetterSpacing(0.18f);
        heroText.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("九号调试");
        title.setTextColor(Color.rgb(245, 247, 250));
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(4), 0, dp(3));
        heroText.addView(title);

        root.addView(createSectionLabel("设备状态"));

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(16), dp(15), dp(16), dp(15));
        statusCard.setBackground(createCardBackground(
                Color.rgb(13, 16, 22),
                Color.rgb(39, 43, 54),
                20
        ));
        root.addView(statusCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout statusLine = new LinearLayout(this);
        statusLine.setOrientation(LinearLayout.HORIZONTAL);
        statusLine.setGravity(Gravity.TOP);
        statusCard.addView(statusLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView statusDot = new TextView(this);
        statusDot.setText("●");
        statusDot.setTextColor(Color.rgb(238, 75, 88));
        statusDot.setTextSize(12);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        dotParams.rightMargin = dp(9);
        statusLine.addView(statusDot, dotParams);

        statusView = new TextView(this);
        statusView.setText("准备连接车辆");
        statusView.setTextColor(Color.rgb(232, 237, 243));
        statusView.setTextSize(15);
        statusView.setTypeface(Typeface.DEFAULT_BOLD);
        statusLine.addView(statusView, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        TextView statusMeta = new TextView(this);
        statusMeta.setText("目标部件：DIS 仪表控制器 + TFT 彩屏");
        statusMeta.setTextColor(Color.rgb(132, 142, 158));
        statusMeta.setTextSize(11);
        statusMeta.setPadding(dp(21), dp(8), 0, 0);
        statusCard.addView(statusMeta);

        root.addView(createSectionLabel("连接与认证"));

        scanButton = createActionButton("扫描附近车辆", false);
        scanButton.setOnClickListener(view -> startScan());
        addAction(root, scanButton, 10);

        unfilteredScanButton = createActionButton("无过滤扫描（显示全部 BLE）", false);
        unfilteredScanButton.setOnClickListener(view -> startUnfilteredScan());
        addAction(root, unfilteredScanButton, 10);

        TextView scanNote = new TextView(this);
        scanNote.setText(
                "无过滤扫描会显示所有 BLE 广播，包括 NBNavi、未知名称和设备服务信息；"
                        + "不会自动连接，请人工选择。"
        );
        scanNote.setTextColor(Color.rgb(122, 132, 148));
        scanNote.setTextSize(11);
        scanNote.setLineSpacing(dp(2), 1f);
        scanNote.setPadding(dp(4), 0, 0, dp(4));
        root.addView(scanNote);

        pairButton = createActionButton("临时配对并完成认证", false);
        pairButton.setEnabled(false);
        pairButton.setOnClickListener(view -> confirmPairing());
        addAction(root, pairButton, 0);

        cachedLoginButton = createActionButton("使用本机缓存密钥认证（免按键）", false);
        cachedLoginButton.setEnabled(false);
        cachedLoginButton.setOnClickListener(view -> executeCachedLogin());
        addAction(root, cachedLoginButton, 10);

        root.addView(createSectionLabel("推荐 DIS 固件"));

        firmwareSelector = createFirmwareDropdown();
        LinearLayout.LayoutParams selectorParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        selectorParams.bottomMargin = dp(10);
        root.addView(firmwareSelector, selectorParams);

        disSpeedButton = createActionButton(
                "MZMIX2024 仅写入速度解锁固件",
                true
        );
        disSpeedButton.setEnabled(false);
        disSpeedButton.setOnClickListener(view -> confirmDisSpeedOta());
        addAction(root, disSpeedButton, 10);

        disUnlockVoltageButton = createActionButton(
                "MZMIX2024 写入显示解锁 + 未测试固件",
                false
        );
        disUnlockVoltageButton.setEnabled(false);
        disUnlockVoltageButton.setOnClickListener(view -> confirmDisVoltageOta(false));
        addAction(root, disUnlockVoltageButton, 10);

        disStockVoltageButton = createActionButton(
                "MZMIX2024 写入原厂 + 未测试固件",
                false
        );
        disStockVoltageButton.setEnabled(false);
        disStockVoltageButton.setOnClickListener(view -> confirmDisVoltageOta(true));
        addAction(root, disStockVoltageButton, 6);

        disStockButton = createActionButton("恢复原厂固件", false);
        disStockButton.setEnabled(false);
        disStockButton.setOnClickListener(view -> confirmDisStockOta());
        addAction(root, disStockButton, 6);

        root.addView(createSectionLabel("推荐 TFT 固件"));

        tftCustomButton = createActionButton("写入自定义动画 TFT 包", true);
        tftCustomButton.setEnabled(false);
        tftCustomButton.setOnClickListener(view -> confirmTftOta(false));
        addAction(root, tftCustomButton, 10);

        tftStockButton = createActionButton("恢复原厂 TFT v341", false);
        tftStockButton.setEnabled(false);
        tftStockButton.setOnClickListener(view -> confirmTftOta(true));
        addAction(root, tftStockButton, 6);

        root.addView(createSectionLabel("自定义固件文件"));

        customFirmwareInfo = new TextView(this);
        customFirmwareInfo.setText("尚未选择固件文件。");
        customFirmwareInfo.setTextColor(Color.rgb(145, 154, 169));
        customFirmwareInfo.setTextSize(12);
        customFirmwareInfo.setLineSpacing(dp(3), 1f);
        customFirmwareInfo.setPadding(dp(4), 0, dp(4), dp(10));
        root.addView(customFirmwareInfo);

        selectDisFirmwareButton = createActionButton("选择 DIS 固件文件", false);
        selectDisFirmwareButton.setEnabled(false);
        selectDisFirmwareButton.setOnClickListener(view -> chooseFirmwareFile(false));
        addAction(root, selectDisFirmwareButton, 10);

        writeSelectedDisButton = createActionButton("写入所选 DIS 固件", true);
        writeSelectedDisButton.setEnabled(false);
        writeSelectedDisButton.setOnClickListener(view -> confirmSelectedFirmwareOta(false));
        addAction(root, writeSelectedDisButton, 10);

        selectTftFirmwareButton = createActionButton("选择 TFT 固件文件", false);
        selectTftFirmwareButton.setEnabled(false);
        selectTftFirmwareButton.setOnClickListener(view -> chooseFirmwareFile(true));
        addAction(root, selectTftFirmwareButton, 10);

        writeSelectedTftButton = createActionButton("写入所选 TFT 固件", true);
        writeSelectedTftButton.setEnabled(false);
        writeSelectedTftButton.setOnClickListener(view -> confirmSelectedFirmwareOta(true));
        addAction(root, writeSelectedTftButton, 10);

        root.addView(createSectionLabel("连接管理"));

        disconnectButton = createActionButton("断开车辆连接", false);
        disconnectButton.setEnabled(false);
        disconnectButton.setOnClickListener(view -> {
            client.disconnect();
            updateConnectionUi(false);
        });
        addAction(root, disconnectButton, 0);

        root.addView(createSectionLabel("运行记录"));
        reportView = new TextView(this);
        reportView.setText("READY");
        reportView.setTextIsSelectable(true);
        reportView.setTextColor(Color.rgb(183, 199, 211));
        reportView.setTextSize(12);
        reportView.setTypeface(Typeface.MONOSPACE);
        reportView.setLineSpacing(dp(3), 1f);
        reportView.setPadding(dp(16), dp(16), dp(16), dp(16));
        reportView.setMinHeight(dp(190));
        reportView.setBackground(createCardBackground(
                Color.rgb(8, 11, 16),
                Color.rgb(38, 46, 58),
                18
        ));
        root.addView(reportView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView footer = new TextView(this);
        footer.setText("九号调试  ·  DASHBOARD SERVICE");
        footer.setTextColor(Color.rgb(91, 99, 114));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.08f);
        footer.setPadding(0, dp(18), 0, 0);
        root.addView(footer);
        return scroll;
    }

    private TextView createSectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.rgb(238, 75, 88));
        label.setTextSize(11);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(0.12f);
        label.setPadding(dp(3), dp(20), 0, dp(9));
        return label;
    }

    private Button createActionButton(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(18), 0, dp(18), 0);
        button.setStateListAnimator(null);
        button.setBackground(createButtonBackground(primary));
        button.setTextColor(new ColorStateList(
                new int[][]{
                        new int[]{-android.R.attr.state_enabled},
                        new int[]{}
                },
                new int[]{
                        primary
                                ? Color.rgb(117, 81, 89)
                                : Color.rgb(83, 91, 105),
                        Color.rgb(245, 247, 250)
                }
        ));
        return button;
    }

    private void addAction(LinearLayout root, Button button, int bottomMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
        );
        params.bottomMargin = dp(bottomMargin);
        root.addView(button, params);
    }

    private GradientDrawable createCardBackground(int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private StateListDrawable createButtonBackground(boolean primary) {
        StateListDrawable states = new StateListDrawable();
        int normalFill = primary ? Color.rgb(216, 54, 70) : Color.rgb(22, 26, 34);
        int pressedFill = primary ? Color.rgb(244, 77, 94) : Color.rgb(34, 40, 52);
        int disabledFill = primary ? Color.rgb(48, 24, 29) : Color.rgb(14, 17, 23);
        int normalStroke = primary ? Color.rgb(245, 93, 108) : Color.rgb(55, 61, 75);

        states.addState(
                new int[]{-android.R.attr.state_enabled},
                createButtonShape(disabledFill, Color.rgb(38, 42, 51))
        );
        states.addState(
                new int[]{android.R.attr.state_pressed},
                createButtonShape(pressedFill, normalStroke)
        );
        states.addState(
                new int[]{android.R.attr.state_focused},
                createButtonShape(pressedFill, Color.rgb(238, 75, 88))
        );
        states.addState(new int[]{}, createButtonShape(normalFill, normalStroke));
        return states;
    }

    private GradientDrawable createButtonShape(int fill, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(16));
        shape.setStroke(dp(1), stroke);
        return shape;
    }

    private TextInputLayout createFirmwareDropdown() {
        TextInputLayout container = new TextInputLayout(this);
        container.setHint("固件型号");
        container.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        container.setBoxBackgroundColor(Color.rgb(17, 20, 27));
        container.setBoxStrokeColorStateList(new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_focused},
                        new int[]{}
                },
                new int[]{
                        Color.rgb(238, 75, 88),
                        Color.rgb(55, 61, 75)
                }
        ));
        container.setBoxStrokeWidth(dp(1));
        container.setBoxStrokeWidthFocused(dp(2));
        container.setBoxCornerRadii(dp(16), dp(16), dp(16), dp(16));
        container.setHintTextColor(new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_focused},
                        new int[]{}
                },
                new int[]{
                        Color.rgb(238, 75, 88),
                        Color.rgb(132, 142, 158)
                }
        ));
        container.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
        container.setEndIconDrawable(R.drawable.ic_dropdown_arrow);
        container.setEndIconTintList(ColorStateList.valueOf(Color.rgb(190, 199, 211)));
        container.setEndIconOnClickListener(view -> showFirmwarePopup());

        MaterialAutoCompleteTextView dropdown = new MaterialAutoCompleteTextView(this);
        dropdown.setInputType(InputType.TYPE_NULL);
        dropdown.setKeyListener(null);
        dropdown.setCursorVisible(false);
        dropdown.setTextColor(Color.rgb(245, 247, 250));
        dropdown.setTextSize(15);
        dropdown.setTypeface(Typeface.DEFAULT_BOLD);
        dropdown.setThreshold(Integer.MAX_VALUE);
        dropdown.setText(FIRMWARE_MZMIX_V2, false);
        dropdown.setOnClickListener(view -> showFirmwarePopup());
        dropdown.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus) {
                dropdown.dismissDropDown();
            }
        });

        container.addView(dropdown, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(56)
        ));
        firmwareDropdown = dropdown;
        return container;
    }

    private void showFirmwarePopup() {
        if (otaInProgress) {
            return;
        }
        if (firmwarePopup != null && firmwarePopup.isShowing()) {
            firmwarePopup.dismiss();
            return;
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(9), dp(10), dp(9), dp(9));
        content.setBackground(createDropdownPopupBackground());

        TextView heading = new TextView(this);
        heading.setText("可用固件");
        heading.setTextColor(Color.rgb(133, 145, 162));
        heading.setTextSize(10);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setLetterSpacing(0.12f);
        heading.setPadding(dp(10), dp(4), dp(10), dp(7));
        content.addView(heading);

        String[] profiles = {FIRMWARE_MZMIX_V1, FIRMWARE_MZMIX_V2};
        for (String profile : profiles) {
            boolean selected = profile.equals(selectedFirmware);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setMinimumHeight(dp(52));
            item.setPadding(dp(14), 0, dp(14), 0);
            item.setBackground(createDropdownItemBackground(selected));

            TextView model = new TextView(this);
            model.setText(profile);
            model.setTextColor(Color.rgb(242, 245, 249));
            model.setTextSize(15);
            model.setTypeface(Typeface.DEFAULT_BOLD);
            item.addView(model, new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));

            TextView check = new TextView(this);
            check.setText("✓");
            check.setTextColor(selected
                    ? Color.rgb(238, 75, 88)
                    : Color.TRANSPARENT);
            check.setTextSize(18);
            check.setTypeface(Typeface.DEFAULT_BOLD);
            item.addView(check);

            item.setOnClickListener(view -> {
                selectedFirmware = profile;
                updateFirmwareSelector();
                if (firmwarePopup != null) {
                    firmwarePopup.dismiss();
                }
            });
            content.addView(item, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(52)
            ));
        }

        PopupWindow popup = new PopupWindow(
                content,
                firmwareSelector.getWidth(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setClippingEnabled(true);
        popup.setElevation(dp(14));
        popup.setAnimationStyle(R.style.DropdownPopupAnimation);
        popup.setOnDismissListener(() -> {
            firmwarePopup = null;
        });

        firmwarePopup = popup;
        popup.showAsDropDown(firmwareSelector, 0, dp(6));
    }

    private GradientDrawable createDropdownPopupBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(17, 20, 27));
        background.setCornerRadius(dp(16));
        background.setStroke(dp(1), Color.rgb(52, 59, 72));
        return background;
    }

    private StateListDrawable createDropdownItemBackground(boolean selected) {
        StateListDrawable states = new StateListDrawable();
        int normalFill = selected
                ? Color.rgb(30, 27, 34)
                : Color.TRANSPARENT;
        int pressedFill = Color.rgb(37, 42, 53);
        int stroke = selected
                ? Color.rgb(116, 54, 65)
                : Color.TRANSPARENT;

        states.addState(
                new int[]{android.R.attr.state_pressed},
                createDropdownItemShape(pressedFill, stroke)
        );
        states.addState(
                new int[]{},
                createDropdownItemShape(normalFill, stroke)
        );
        return states;
    }

    private GradientDrawable createDropdownItemShape(int fill, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(12));
        if (stroke != Color.TRANSPARENT) {
            shape.setStroke(dp(1), stroke);
        }
        return shape;
    }

    private void updateFirmwareSelector() {
        boolean v2 = FIRMWARE_MZMIX_V2.equals(selectedFirmware);
        String profile = v2 ? "未测试固件" : "时间电压 V1";
        if (firmwareSelector != null) {
            firmwareSelector.setEnabled(!otaInProgress);
        }
        if (firmwareDropdown != null) {
            firmwareDropdown.setText(selectedFirmware, false);
            firmwareDropdown.setEnabled(!otaInProgress);
        }
        if (disUnlockVoltageButton != null) {
            disUnlockVoltageButton.setText(
                    "MZMIX2024 写入显示解锁 + " + profile
            );
        }
        if (disStockVoltageButton != null) {
            disStockVoltageButton.setText(
                    "MZMIX2024 写入原厂 + " + profile
            );
        }
        if (reportView != null) {
            reportView.append("\n\nFIRMWARE PROFILE: " + selectedFirmware);
        }
        status("已选择 " + selectedFirmware + " 固件");
    }

    private String stockAssetForSelection() {
        if (isMzMixProfile()) {
            return DIS_STOCK_ASSET;
        }
        throw new IllegalStateException("不支持的固件型号：" + selectedFirmware);
    }

    private String stockSha256ForSelection() {
        if (isMzMixProfile()) {
            return DIS_STOCK_SHA256;
        }
        throw new IllegalStateException("不支持的固件型号：" + selectedFirmware);
    }

    private String voltageAssetForSelection(boolean stock) {
        if (FIRMWARE_MZMIX_V1.equals(selectedFirmware)) {
            return stock
                    ? DIS_STOCK_VOLTAGE_V1_ASSET
                    : DIS_UNLOCK_VOLTAGE_V1_ASSET;
        }
        if (FIRMWARE_MZMIX_V2.equals(selectedFirmware)) {
            return stock
                    ? DIS_STOCK_VOLTAGE_V2_ASSET
                    : DIS_UNLOCK_VOLTAGE_V2_ASSET;
        }
        throw new IllegalStateException("不支持的固件型号：" + selectedFirmware);
    }

    private String voltageSha256ForSelection(boolean stock) {
        if (FIRMWARE_MZMIX_V1.equals(selectedFirmware)) {
            return stock
                    ? DIS_STOCK_VOLTAGE_V1_SHA256
                    : DIS_UNLOCK_VOLTAGE_V1_SHA256;
        }
        if (FIRMWARE_MZMIX_V2.equals(selectedFirmware)) {
            return stock
                    ? DIS_STOCK_VOLTAGE_V2_SHA256
                    : DIS_UNLOCK_VOLTAGE_V2_SHA256;
        }
        throw new IllegalStateException("不支持的固件型号：" + selectedFirmware);
    }

    private boolean isMzMixProfile() {
        return FIRMWARE_MZMIX_V1.equals(selectedFirmware)
                || FIRMWARE_MZMIX_V2.equals(selectedFirmware);
    }

    private void startScan() {
        startScan(false);
    }

    private void startUnfilteredScan() {
        startScan(true);
    }

    private void startScan(boolean unfiltered) {
        pendingUnfilteredScan = false;
        if (adapter == null) {
            status("此设备没有可用的 BluetoothAdapter。");
            return;
        }
        if (!hasPermissions()) {
            pendingUnfilteredScan = unfiltered;
            requestPermissions(requiredPermissions(), REQUEST_PERMISSIONS);
            return;
        }
        if (!adapter.isEnabled()) {
            status("请先开启系统蓝牙。");
            return;
        }
        if (scanning) {
            status("扫描正在进行，请等待本次扫描结束。");
            return;
        }
        activeScanUnfiltered = unfiltered;
        handler.removeCallbacks(finishScanRunnable);
        scanHits.clear();
        scanning = true;
        scanButton.setEnabled(false);
        unfilteredScanButton.setEnabled(false);
        status(unfiltered
                ? "无过滤扫描中：正在收集全部 BLE 广播…"
                : "扫描中，请让车辆仪表保持通电…");
        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();
        try {
            adapter.getBluetoothLeScanner().startScan(null, settings, scanCallback);
        } catch (SecurityException error) {
            scanning = false;
            activeScanUnfiltered = false;
            scanButton.setEnabled(true);
            unfilteredScanButton.setEnabled(true);
            status("BLE 扫描权限被系统拒绝，请检查蓝牙扫描权限。");
            return;
        }
        handler.postDelayed(finishScanRunnable, 8000);
    }

    private void finishScan() {
        if (!scanning) {
            return;
        }
        boolean unfiltered = activeScanUnfiltered;
        handler.removeCallbacks(finishScanRunnable);
        scanning = false;
        activeScanUnfiltered = false;
        scanButton.setEnabled(true);
        unfilteredScanButton.setEnabled(true);
        try {
            adapter.getBluetoothLeScanner().stopScan(scanCallback);
        } catch (Exception ignored) {
        }
        if (scanHits.isEmpty()) {
            status(unfiltered
                    ? "无过滤扫描未发现任何 BLE 广播，请确认距离、蓝牙和定位服务状态。"
                    : "没有扫描到具名 BLE 车辆。请缩短距离后重试。");
            return;
        }
        List<ScanHit> hits = new ArrayList<>(scanHits.values());
        if (!unfiltered) {
            // NBNavi* is a separate navigation endpoint on the same vehicle. It
            // does not expose the vehicle/BFG GATT layout and must not be selected
            // for the handshake test.
            hits.removeIf(hit -> !hit.isVehicleCandidate());
            if (hits.isEmpty()) {
                status("Only NBNavi/unknown BLE devices were found; no connection was sent.");
                return;
            }
        }
        hits.sort(Comparator.comparingInt((ScanHit hit) -> hit.rssi).reversed());
        if (!unfiltered && hits.size() == 1) {
            status("Target vehicle found; connecting...");
            connect(hits.get(0));
            return;
        }
        String[] labels = new String[hits.size()];
        for (int index = 0; index < hits.size(); index++) {
            ScanHit hit = hits.get(index);
            labels[index] = hit.inventoryLabel();
        }
        status(unfiltered
                ? "无过滤扫描完成，请人工选择 BLE 设备（不会自动连接）。"
                : "扫描完成，请选择车辆。");
        new AlertDialog.Builder(this)
                .setTitle(unfiltered ? "选择 BLE 设备（无过滤）" : "选择 Ninebot 车辆")
                .setItems(labels, (dialog, which) -> connect(hits.get(which)))
                .setNegativeButton("取消", null)
                .show();
    }

    private void connect(ScanHit hit) {
        currentIdentity = null;
        selectedAddress = hit.device.getAddress();
        pairButton.setEnabled(false);
        cachedLoginButton.setEnabled(false);
        scanButton.setEnabled(false);
        unfilteredScanButton.setEnabled(false);
        disconnectButton.setEnabled(true);
        status("正在连接 "
                + (hit.advertisedName == null ? "(unnamed)" : hit.advertisedName)
                + "…");
        client.connect(hit.device, hit.advertisedName);
    }

    private void executeCachedLogin() {
        if (currentIdentity == null) {
            status("尚未读取到车辆身份。");
            return;
        }
        if (!currentIdentity.savedKey) {
            status("车辆当前没有保存 BLE 密码，缓存密钥无法认证。");
            return;
        }
        byte[] cachedKey = keyStore.load(clientDeviceAddress());
        if (cachedKey == null || cachedKey.length != 16) {
            status("本机没有该 BLE 地址对应的缓存密钥。");
            return;
        }
        cachedLoginButton.setEnabled(false);
        pairButton.setEnabled(false);
        status("正在使用本机缓存密钥认证，无需车辆按键…");
        client.login(currentIdentity, cachedKey)
                .whenComplete((unused, error) -> runOnUiThread(() -> {
                    if (error == null) {
                        status("本机缓存密钥认证成功，可以继续恢复 TFT。");
                        return;
                    }
                    status("缓存密钥认证失败：" + safeMessage(error));
                    cachedLoginButton.setEnabled(currentIdentity != null);
                    pairButton.setEnabled(currentIdentity != null);
                }));
    }

    private void confirmPairing() {
        if (currentIdentity == null) {
            status("尚未读取到车辆身份。");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("确认临时配对")
                .setMessage(
                        "配对会更新车辆保存的 BLE 密钥。请在 60 秒内按下车辆按键确认。"
                                + " 本机将使用 Android Keystore 加密保存新密钥。"
                )
                .setPositiveButton("开始配对", (dialog, which) -> executePairing())
                .setNegativeButton("取消", null)
                .show();
    }

    private void executePairing() {
        pairingInProgress = true;
        pairButton.setEnabled(false);
        status("正在准备配对…");
        client.pair(currentIdentity).whenComplete((key16, error) -> runOnUiThread(() -> {
            if (error != null) {
                pairingInProgress = false;
                status("配对失败：" + safeMessage(error));
                pairButton.setEnabled(client.isAuthenticated() ? false : currentIdentity != null);
                return;
            }
            try {
                keyStore.save(clientDeviceAddress(), key16);
                reportView.append("\n\nPairing key: saved with Android Keystore");
            } catch (Exception exception) {
                reportView.append("\n\nPairing key save failed: " + safeMessage(exception));
            }
            pairingInProgress = false;
            status("配对及车辆认证成功。");
        }));
    }

    private void chooseFirmwareFile(boolean tft) {
        if (otaInProgress || lightCommandInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(
                    intent,
                    tft ? REQUEST_PICK_TFT_FIRMWARE : REQUEST_PICK_DIS_FIRMWARE
            );
        } catch (Exception error) {
            status("无法打开文件选择器：" + safeMessage(error));
        }
    }

    private void loadFirmwareFile(Uri uri, boolean tft) {
        status(tft ? "正在读取 TFT 固件文件…" : "正在读取 DIS 固件文件…");
        new Thread(() -> {
            try {
                String displayName = firmwareDisplayName(uri);
                byte[] firmware = readUriBytes(uri);
                if (firmware.length == 0) {
                    throw new SecurityException("固件文件为空");
                }
                String sha256 = toHex(
                        MessageDigest.getInstance("SHA-256").digest(firmware)
                );
                if (tft && isRemovedTftFirmware(sha256)) {
                    throw new SecurityException("该开机动画固件已被禁用");
                }
                String recommendation = recommendedFirmwareLabel(sha256, tft);
                runOnUiThread(() -> {
                    if (tft) {
                        selectedTftFirmware = firmware;
                        selectedTftFirmwareName = displayName;
                        selectedTftFirmwareSha256 = sha256;
                    } else {
                        selectedDisFirmware = firmware;
                        selectedDisFirmwareName = displayName;
                        selectedDisFirmwareSha256 = sha256;
                    }
                    updateCustomFirmwareInfo();
                    updateConnectionUi(client.isAuthenticated());
                    status("已选择 " + displayName
                            + (recommendation == null
                            ? "（自定义固件）"
                            : "（推荐：" + recommendation + "）"));
                    reportView.append(
                            "\n\n[CUSTOM FW] target=" + (tft ? "TFT 0x23" : "DIS 0x01")
                                    + "\nname=" + displayName
                                    + "\nsize=" + firmware.length
                                    + "\nsha256=" + sha256
                                    + "\nmatch=" + (recommendation == null
                                    ? "custom"
                                    : recommendation)
                    );
                });
            } catch (Exception error) {
                runOnUiThread(() -> status("固件文件读取失败：" + safeMessage(error)));
            }
        }, "firmware-file-loader").start();
    }

    private void confirmSelectedFirmwareOta(boolean tft) {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        byte[] firmware = tft ? selectedTftFirmware : selectedDisFirmware;
        String name = tft ? selectedTftFirmwareName : selectedDisFirmwareName;
        if (firmware == null) {
            status(tft ? "请先选择 TFT 固件文件。" : "请先选择 DIS 固件文件。");
            return;
        }
        String target = tft ? "TFT 板 0x23" : "DIS 板 0x01";
        new AlertDialog.Builder(this)
                .setTitle("确认写入固件")
                .setMessage(
                        "目标：" + target
                                + "\n文件：" + name
                                + "\n\n写入期间保持车辆上电，不要锁车或断开蓝牙。"
                )
                .setPositiveButton(
                        "继续",
                        (dialog, which) -> showFinalFirmwareConfirmation(
                                target,
                                () -> {
                                    otaInProgress = true;
                                    updateConnectionUi(true);
                                    if (tft) {
                                        startTftOta(firmware, "TFT 固件");
                                    } else {
                                        startDisOta(firmware, "DIS 固件");
                                    }
                                }
                        )
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void updateCustomFirmwareInfo() {
        String dis = selectedDisFirmware == null
                ? "DIS：未选择"
                : "DIS：" + selectedDisFirmwareName
                + "\n" + describeSelectedFirmware(selectedDisFirmwareSha256, false);
        String tft = selectedTftFirmware == null
                ? "TFT：未选择"
                : "TFT：" + selectedTftFirmwareName
                + "\n" + describeSelectedFirmware(selectedTftFirmwareSha256, true);
        customFirmwareInfo.setText(dis + "\n\n" + tft);
    }

    private static String describeSelectedFirmware(String sha256, boolean tft) {
        String label = recommendedFirmwareLabel(sha256, tft);
        return label == null ? "类型：自定义固件" : "类型：推荐固件（" + label + "）";
    }

    private static String recommendedFirmwareLabel(String sha256, boolean tft) {
        if (sha256 == null) {
            return null;
        }
        String value = sha256.toLowerCase(Locale.US);
        if (tft) {
            switch (value) {
                case "6610f143cc2c11b0ede7815db923e775f0751aea42653995b7eb063c02583bfa":
                    return "TFT 原厂 v341";
                case "7888e9b90254df5e74bfef99e1c44c8ea9a76759ccf09da804af137222bf1929":
                    return "TFT 自定义视觉 v341";
                default:
                    return null;
            }
        }
        switch (value) {
            case "7b1fe3e991e46bd17ae0f5bfd817efcaa00b94a4c895b58752c1e3742321e6f5":
                return "DIS 原厂 v601";
            case "896707acff852ba2c8902ad6c9b424690130e72b3b2f5094ea0f0b3939b99973":
                return "DIS 速度解锁固件";
            case "406b2d3bc67ca73159d2308975d3db827d80671427859fbf133c3147034d803a":
                return "DIS 原厂 + 时间电压 V1";
            case "aa3f4c55aab061a9b5f76fc685369572c4e5a19d352325501c93997c66763260":
                return "DIS 显示解锁 + 时间电压 V1";
            case "9374be930b5c176270a3c2e0001a9fbfe8b1ac5095c890a1db170822beaf23e5":
                return "DIS 原厂 + 时间电压 V2";
            case "eefcb3c7a4a13f295e041a79b0ff09ac0cc434e37a0f8db7102446c5ae1c74dc":
                return "DIS 显示解锁 + 时间电压 V2";
            default:
                return null;
        }
    }

    private static boolean isRemovedTftFirmware(String sha256) {
        String value = sha256.toLowerCase(Locale.US);
        return value.equals("118da1b5c89878569c3b4229da0189fb0aa76cfa2024732cd48f87e06ab3772b")
                || value.equals("307c516bbffe4619661948175d943a4b8e32e494b2f229700e60fc4a478266c9")
                || value.equals("f5c44dda8567b282472304ea97029e3a687de30df9f527a8e92e6b085e040389");
    }

    private String firmwareDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (value != null && !value.isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        String fallback = uri.getLastPathSegment();
        return fallback == null ? "firmware.bin" : fallback;
    }

    private byte[] readUriBytes(Uri uri) throws IOException {
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                throw new IOException("无法打开所选文件");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                if (read == 0) {
                    continue;
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private void showFinalFirmwareConfirmation(String target, Runnable writeAction) {
        new AlertDialog.Builder(this)
                .setTitle("二次确认")
                .setMessage(
                        "即将向 " + target + " 写入固件。\n\n"
                                + "再次确认继续写入。"
                )
                .setPositiveButton("确认写入", (dialog, which) -> writeAction.run())
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmDisStockOta() {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        String message = "目标：DIS 板 0x01\n\n"
                + "写入期间保持车辆上电，不要锁车或断开蓝牙。";
        new AlertDialog.Builder(this)
                .setTitle("确认恢复固件")
                .setMessage(message)
                .setPositiveButton(
                        "继续",
                        (dialog, which) -> showFinalFirmwareConfirmation(
                                "DIS 板 0x01",
                                () -> executeDisOta(true, false)
                        )
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmDisSpeedOta() {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        String message = "目标：DIS 板 0x01\n\n"
                + "此固件只解除仪表速度显示上限，"
                + "不包含时间电压、灯条或其他显示修改。\n\n"
                + "写入期间保持车辆上电，不要锁车或断开蓝牙。";
        new AlertDialog.Builder(this)
                .setTitle("确认写入速度解锁固件")
                .setMessage(message)
                .setPositiveButton(
                        "继续",
                        (dialog, which) -> showFinalFirmwareConfirmation(
                                "DIS 板 0x01",
                                () -> loadAndStartDisOta(
                                        DIS_SPEED_ASSET,
                                        DIS_SPEED_SHA256,
                                        "DIS 速度解锁固件"
                                )
                        )
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmDisVoltageOta(boolean stock) {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        String title = stock ? "确认恢复固件" : "确认写入固件";
        String message = "目标：DIS 板 0x01\n\n"
                + "写入期间保持车辆上电，不要锁车或断开蓝牙。";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        "继续",
                        (dialog, which) -> showFinalFirmwareConfirmation(
                                "DIS 板 0x01",
                                () -> executeDisOta(stock, true)
                        )
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void executeDisOta(boolean stock, boolean voltage) {
        otaInProgress = true;
        updateConnectionUi(true);
        String asset;
        String expectedSha256;
        try {
            if (voltage) {
                asset = voltageAssetForSelection(stock);
                expectedSha256 = voltageSha256ForSelection(stock);
            } else {
                asset = stockAssetForSelection();
                expectedSha256 = stockSha256ForSelection();
            }
        } catch (IllegalStateException error) {
            otaInProgress = false;
            updateConnectionUi(client.isAuthenticated());
            status(error.getMessage());
            return;
        }
        String kind = voltage ? "DIS 时间电压固件" : "DIS 原厂固件";
        loadAndStartDisOta(asset, expectedSha256, kind);
    }

    private void loadAndStartDisOta(
            String asset,
            String expectedSha256,
            String kind
    ) {
        otaInProgress = true;
        updateConnectionUi(true);
        status("正在读取并校验内置 DIS " + kind + " 固件…");
        reportView.append("\n\n[DIS OTA] loading " + kind);
        new Thread(() -> {
            try {
                byte[] firmware = readAsset(asset);
                if (firmware.length != DIS_ENCRYPTED_SIZE) {
                    throw new SecurityException("内置 DIS 固件大小不正确");
                }
                String sha256 = toHex(
                        MessageDigest.getInstance("SHA-256").digest(firmware)
                );
                if (!expectedSha256.equalsIgnoreCase(sha256)) {
                    throw new SecurityException("内置 DIS 固件 SHA-256 不匹配");
                }
                runOnUiThread(() -> startDisOta(firmware, kind));
            } catch (Exception error) {
                runOnUiThread(() -> finishDisOtaWithError(error));
            }
        }, "dis-ota-loader").start();
    }

    private void startDisOta(byte[] firmware, String kind) {
        status("DIS OTA：" + kind + "，准备 IAP BEGIN…");
        reportView.append(
                "\n[DIS OTA] firmware verified\n"
                        + "kind=" + kind + "\n"
                        + "profile=" + selectedFirmware + "\n"
                        + "size=" + firmware.length + "\n"
                        + "target=0x01\n"
                        + "trans_mode=1"
        );
        client.startDisOta(firmware, new VehicleBleClient.DisOtaListener() {
            @Override
            public void onStage(String message) {
                runOnUiThread(() -> {
                    status(message);
                    reportView.append("\n[DIS OTA] " + message);
                });
            }

            @Override
            public void onProgress(int percent, int packetIndex, int packetCount) {
                runOnUiThread(() -> status(
                        "DIS OTA " + percent + "%  ("
                                + packetIndex + "/" + packetCount + ")"
                ));
            }
        }).whenComplete((unused, error) -> runOnUiThread(() -> {
            if (error == null) {
                otaInProgress = false;
                updateConnectionUi(client.isAuthenticated());
                status("DIS OTA 完成：IAP CRC 已通过。");
                reportView.append("\n[DIS OTA] completed: " + kind);
            } else {
                finishDisOtaWithError(error);
            }
        }));
    }

    private void finishDisOtaWithError(Throwable error) {
        otaInProgress = false;
        updateConnectionUi(client.isAuthenticated());
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage() == null
                ? cause.getClass().getSimpleName()
                : cause.getMessage();
        status("DIS OTA 失败：" + message);
        reportView.append("\n[DIS OTA] failed: " + message);
    }

    private void showHandleLightColorPicker() {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress || lightCommandInProgress) {
            status("已有固件或灯条操作正在执行。");
            return;
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(4), dp(22), 0);

        TextView help = new TextView(this);
        help.setText("拖动色轮选择颜色，亮度可单独调节；左右灯条会收到同一个颜色。");
        help.setTextColor(Color.rgb(145, 154, 169));
        help.setTextSize(12);
        help.setLineSpacing(dp(2), 1f);
        panel.addView(help);

        TextView preview = new TextView(this);
        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(14);
        preview.setTypeface(Typeface.DEFAULT_BOLD);
        preview.setMinHeight(dp(54));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
        );
        previewParams.topMargin = dp(12);
        panel.addView(preview, previewParams);

        ColorWheelView wheel = new ColorWheelView(this);
        wheel.setColor(lastHandleLightColor, false);
        LinearLayout.LayoutParams wheelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(230)
        );
        wheelParams.topMargin = dp(12);
        panel.addView(wheel, wheelParams);

        float[] initialHsv = new float[3];
        Color.colorToHSV(lastHandleLightColor, initialHsv);

        TextView brightnessLabel = new TextView(this);
        brightnessLabel.setTextColor(Color.rgb(210, 216, 226));
        brightnessLabel.setTextSize(12);
        brightnessLabel.setTypeface(Typeface.DEFAULT_BOLD);
        brightnessLabel.setPadding(0, dp(8), 0, 0);
        panel.addView(brightnessLabel);

        SeekBar brightness = new SeekBar(this);
        brightness.setMax(100);
        brightness.setProgress(Math.round(initialHsv[2] * 100f));
        panel.addView(brightness, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView presetsLabel = new TextView(this);
        presetsLabel.setText("常用颜色");
        presetsLabel.setTextColor(Color.rgb(210, 216, 226));
        presetsLabel.setTextSize(12);
        presetsLabel.setTypeface(Typeface.DEFAULT_BOLD);
        presetsLabel.setPadding(0, dp(8), 0, dp(6));
        panel.addView(presetsLabel);

        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        presetScroll.addView(presetRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        panel.addView(presetScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        final int[] selectedColor = {lastHandleLightColor};
        wheel.setOnColorChangedListener(color -> {
            selectedColor[0] = color;
            updateColorPreview(preview, color);
        });
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                brightnessLabel.setText("亮度 " + progress + "%");
                wheel.setBrightness(progress / 100f, true);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        int[] presetColors = new int[]{
                0xFFFF40A0,
                0xFFFF1744,
                0xFFFF6D00,
                0xFFFFD600,
                0xFF00E676,
                0xFF00E5FF,
                0xFF2979FF,
                0xFFD500F9,
                0xFFFFFFFF
        };
        for (int presetColor : presetColors) {
            TextView swatch = new TextView(this);
            swatch.setContentDescription(
                    String.format(Locale.US, "选择颜色 #%06X", presetColor & 0xFFFFFF)
            );
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(presetColor);
            circle.setStroke(dp(1), Color.rgb(78, 84, 98));
            swatch.setBackground(circle);
            swatch.setOnClickListener(view -> {
                wheel.setColor(presetColor, true);
                float[] hsv = new float[3];
                Color.colorToHSV(presetColor, hsv);
                brightness.setProgress(Math.round(hsv[2] * 100f));
            });
            LinearLayout.LayoutParams swatchParams = new LinearLayout.LayoutParams(
                    dp(40),
                    dp(40)
            );
            swatchParams.setMarginEnd(dp(10));
            presetRow.addView(swatch, swatchParams);
        }

        brightnessLabel.setText("亮度 " + brightness.getProgress() + "%");
        updateColorPreview(preview, selectedColor[0]);

        ScrollView dialogScroll = new ScrollView(this);
        dialogScroll.setFillViewport(true);
        dialogScroll.addView(panel, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        new AlertDialog.Builder(this)
                .setTitle("RGB 灯条调色盘")
                .setView(dialogScroll)
                .setPositiveButton(
                        "发送到两侧灯条",
                        (dialog, which) -> sendHandleLightColor(selectedColor[0])
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void updateColorPreview(TextView preview, int color) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(14));
        background.setStroke(dp(1), Color.rgb(91, 99, 114));
        preview.setBackground(background);
        preview.setTextColor(isLightColor(color)
                ? Color.rgb(20, 22, 28)
                : Color.WHITE);
        preview.setText(String.format(Locale.US, "#%06X", color & 0xFFFFFF));
    }

    private void sendHandleLightColor(int color) {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress || lightCommandInProgress) {
            status("已有固件或灯条操作正在执行。");
            return;
        }

        int red = Color.red(color);
        int green = Color.green(color);
        int blue = Color.blue(color);
        int white = (color & 0xFFFFFF) == 0xFFFFFF ? 255 : 0;
        byte[] lightRgb = new byte[]{
                (byte) red,
                (byte) green,
                (byte) blue,
                (byte) white
        };
        lastHandleLightColor = color;

        lightCommandInProgress = true;
        updateConnectionUi(true);
        String hex = String.format(Locale.US, "#%06X", color & 0xFFFFFF);
        status("正在将两侧 RGB 灯条设为 " + hex + "…");
        reportView.append(
                "\n\n[RGB] handle light = " + hex + "\n"
                        + "[RGB] RGB1 index=142 bytes=" + toHexSpaced(lightRgb) + "\n"
                        + "[RGB] RGB2 index=157 bytes=" + toHexSpaced(lightRgb)
        );
        client.setHandleRgbColors(lightRgb, lightRgb.clone())
                .whenComplete((unused, error) -> runOnUiThread(() -> {
                    lightCommandInProgress = false;
                    updateConnectionUi(client.isAuthenticated());
                    if (error == null) {
                        status(hex + " 灯条指令已发送；请观察仪表两侧 RGB 灯条。");
                        reportView.append("\n[RGB] sent successfully");
                    } else {
                        Throwable cause = error;
                        while (cause.getCause() != null) {
                            cause = cause.getCause();
                        }
                        String message = cause.getMessage() == null
                                ? cause.getClass().getSimpleName()
                                : cause.getMessage();
                        status("RGB 灯条写入失败：" + message);
                        reportView.append("\n[RGB] failed: " + message);
                    }
                }));
    }

    private static boolean isLightColor(int color) {
        double luminance = (
                Color.red(color) * 0.2126
                        + Color.green(color) * 0.7152
                        + Color.blue(color) * 0.0722
        ) / 255.0;
        return luminance > 0.58;
    }

    private static String toHexSpaced(byte[] data) {
        StringBuilder builder = new StringBuilder(data.length * 3);
        for (byte value : data) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(String.format(Locale.US, "%02X", value & 0xFF));
        }
        return builder.toString();
    }

    private void confirmTftOta(boolean stock) {
        if (!client.isAuthenticated()) {
            status("车辆尚未完成 Encryption2 认证。");
            return;
        }
        if (otaInProgress) {
            status("已有固件操作正在执行。");
            return;
        }
        String title = stock ? "确认恢复固件" : "确认写入固件";
        String message = "目标：TFT 板 0x23\n\n"
                + "写入期间保持车辆上电，不要锁车或断开蓝牙。";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        "继续",
                        (dialog, which) -> showFinalFirmwareConfirmation(
                                "TFT 板 0x23",
                                () -> executeTftOta(stock)
                        )
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void executeTftOta(boolean stock) {
        String asset = stock ? TFT_STOCK_ASSET : TFT_CUSTOM_ASSET;
        String expectedSha256 = stock ? TFT_STOCK_SHA256 : TFT_CUSTOM_SHA256;
        String kind = "TFT 固件";
        executeTftOta(asset, expectedSha256, kind, TFT_ENCRYPTED_SIZE);
    }

    private void executeTftOta(
            String asset,
            String expectedSha256,
            String kind,
            int expectedSize
    ) {
        otaInProgress = true;
        updateConnectionUi(true);
        status("正在读取并校验内置 " + kind + " 固件…");
        reportView.append("\n\n[TFT OTA] loading " + kind);
        new Thread(() -> {
            try {
                byte[] firmware = readAsset(asset);
                if (firmware.length != expectedSize) {
                    throw new SecurityException("内置 TFT 固件大小不正确");
                }
                String sha256 = toHex(
                        MessageDigest.getInstance("SHA-256").digest(firmware)
                );
                if (!expectedSha256.equalsIgnoreCase(sha256)) {
                    throw new SecurityException("内置 TFT 固件 SHA-256 不匹配");
                }
                runOnUiThread(() -> startTftOta(firmware, kind));
            } catch (Exception error) {
                runOnUiThread(() -> finishTftOtaWithError(error));
            }
        }, "tft-ota-loader").start();
    }

    private void startTftOta(byte[] firmware, String kind) {
        status("TFT OTA：" + kind + "，准备 IAP BEGIN…");
        reportView.append(
                "\n[TFT OTA] firmware verified\n"
                        + "kind=" + kind + "\n"
                        + "size=" + firmware.length + "\n"
                        + "target=0x23\n"
                        + "trans_mode=5"
        );
        client.startTftOta(firmware, new VehicleBleClient.TftOtaListener() {
            @Override
            public void onStage(String message) {
                runOnUiThread(() -> {
                    status(message);
                    reportView.append("\n[TFT OTA] " + message);
                });
            }

            @Override
            public void onProgress(int percent, int packetIndex, int packetCount) {
                runOnUiThread(() -> status(
                        "TFT OTA " + percent + "%  ("
                                + packetIndex + "/" + packetCount + ")"
                ));
            }
        }).whenComplete((unused, error) -> runOnUiThread(() -> {
            if (error == null) {
                otaInProgress = false;
                updateConnectionUi(client.isAuthenticated());
                status("TFT OTA 完成，IAP RESET 已发送。");
                reportView.append("\n[TFT OTA] completed: " + kind);
            } else {
                finishTftOtaWithError(error);
            }
        }));
    }

    private void finishTftOtaWithError(Throwable error) {
        otaInProgress = false;
        updateConnectionUi(client.isAuthenticated());
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage() == null
                ? cause.getClass().getSimpleName()
                : cause.getMessage();
        status("TFT OTA 失败：" + message);
        reportView.append("\n[TFT OTA] failed: " + message);
    }

    private byte[] readAsset(String name) throws IOException {
        try (InputStream input = getAssets().open(name)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private static String toHex(byte[] data) {
        StringBuilder builder = new StringBuilder(data.length * 2);
        for (byte value : data) {
            builder.append(String.format(Locale.US, "%02x", value & 0xFF));
        }
        return builder.toString();
    }

    private String clientDeviceAddress() {
        return selectedAddress == null ? "unknown-device" : selectedAddress;
    }

    private String selectedAddress;

    @Override
    public void onStatus(String message) {
        runOnUiThread(() -> status(message));
    }

    @Override
    public void onLog(String message) {
        runOnUiThread(() -> reportView.append("\n" + message));
    }

    @Override
    public void onIdentity(VehicleBleClient.Identity identity) {
        runOnUiThread(() -> {
            currentIdentity = identity;
            updateConnectionUi(true);
            reportView.append(
                    "\n\nVehicle identity\n"
                            + "serial=" + client.maskedSerial() + "\n"
                            + "saved_key_on_vehicle=" + identity.savedKey + "\n"
                            + "auth_param_length=" + identity.authParameter.length
            );
            if (pairingInProgress) {
                status("已重新读取车辆身份，继续等待配对确认…");
                return;
            }
            byte[] cachedKey = keyStore.load(clientDeviceAddress());
            boolean canUseCachedKey = identity.savedKey
                    && cachedKey != null
                    && cachedKey.length == 16;
            cachedLoginButton.setEnabled(canUseCachedKey);
            // Do not silently reuse a local key. A stale key from an earlier
            // test can make the vehicle drop the session before the explicit
            // temporary-pairing flow is available.
            if (canUseCachedKey) {
                status("检测到本机缓存密钥；可点击“使用本机缓存密钥认证（免按键）”。");
            } else if (identity.savedKey) {
                status("车辆已有 BLE 密码，但本机没有对应缓存；请尝试临时配对。");
            } else {
                status("车辆尚未保存 BLE 密码；请点击“开始临时配对”。");
            }
            pairButton.setEnabled(true);
        });
    }

    @Override
    public void onAuthenticated() {
        runOnUiThread(() -> {
            pairingInProgress = false;
            pairButton.setEnabled(false);
            cachedLoginButton.setEnabled(false);
            updateConnectionUi(true);
            status("车辆认证成功，可以写入仪表固件。");
            reportView.append(
                    "\n\nAUTHENTICATION: OK\n[DIS OTA / ROLLBACK] READY"
                            + "\n[TFT OTA / ROLLBACK] READY"
            );
        });
    }

    @Override
    public void onDisconnected(String reason) {
        runOnUiThread(() -> {
            otaInProgress = false;
            updateConnectionUi(false);
            status(reason);
        });
    }

    private void updateConnectionUi(boolean connected) {
        boolean canScan = !connected
                && !otaInProgress
                && !lightCommandInProgress
                && !scanning;
        scanButton.setEnabled(canScan);
        unfilteredScanButton.setEnabled(canScan);
        disconnectButton.setEnabled(connected);
        firmwareSelector.setEnabled(!otaInProgress && !lightCommandInProgress);
        firmwareDropdown.setEnabled(!otaInProgress && !lightCommandInProgress);
        disStockButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        disSpeedButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        disUnlockVoltageButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        disStockVoltageButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        tftCustomButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        tftStockButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        selectDisFirmwareButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        writeSelectedDisButton.setEnabled(
                connected
                        && client.isAuthenticated()
                        && selectedDisFirmware != null
                        && !otaInProgress
                        && !lightCommandInProgress
        );
        selectTftFirmwareButton.setEnabled(
                connected && client.isAuthenticated() && !otaInProgress && !lightCommandInProgress
        );
        writeSelectedTftButton.setEnabled(
                connected
                        && client.isAuthenticated()
                        && selectedTftFirmware != null
                        && !otaInProgress
                        && !lightCommandInProgress
        );
        if (!connected) {
            pairingInProgress = false;
            pairButton.setEnabled(false);
            cachedLoginButton.setEnabled(false);
            disStockButton.setEnabled(false);
            disSpeedButton.setEnabled(false);
            disUnlockVoltageButton.setEnabled(false);
            disStockVoltageButton.setEnabled(false);
            tftCustomButton.setEnabled(false);
            tftStockButton.setEnabled(false);
            selectDisFirmwareButton.setEnabled(false);
            writeSelectedDisButton.setEnabled(false);
            selectTftFirmwareButton.setEnabled(false);
            writeSelectedTftButton.setEnabled(false);
            otaInProgress = false;
            lightCommandInProgress = false;
        }
    }

    private void status(String message) {
        statusView.setText(message);
    }

    private boolean hasPermissions() {
        for (String permission : requiredPermissions()) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private static String[] requiredPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            return new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
            };
        }
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode != REQUEST_PICK_DIS_FIRMWARE
                && requestCode != REQUEST_PICK_TFT_FIRMWARE) {
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (Exception ignored) {
        }
        loadFirmwareFile(uri, requestCode == REQUEST_PICK_TFT_FIRMWARE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSIONS) {
            boolean unfiltered = pendingUnfilteredScan;
            pendingUnfilteredScan = false;
            if (hasPermissions()) {
                startScan(unfiltered);
            } else {
                status("蓝牙扫描/连接权限未授予。");
            }
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (scanning && adapter != null) {
            try {
                adapter.getBluetoothLeScanner().stopScan(scanCallback);
            } catch (Exception ignored) {
            }
        }
        client.close();
        super.onDestroy();
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            String name = result.getScanRecord() == null
                    ? null
                    : result.getScanRecord().getDeviceName();
            if (name == null || name.trim().isEmpty()) {
                try {
                    name = device.getName();
                } catch (SecurityException ignored) {
                }
            }
            List<UUID> services = new ArrayList<>();
            List<Integer> manufacturerIds = new ArrayList<>();
            if (result.getScanRecord() != null) {
                if (result.getScanRecord().getServiceUuids() != null) {
                    result.getScanRecord().getServiceUuids().forEach(
                            parcelUuid -> services.add(parcelUuid.getUuid())
                    );
                }
                android.util.SparseArray<byte[]> data =
                        result.getScanRecord().getManufacturerSpecificData();
                for (int index = 0; index < data.size(); index++) {
                    manufacturerIds.add(data.keyAt(index));
                }
            }
            scanHits.put(
                    device.getAddress(),
                    new ScanHit(
                            device,
                            name == null ? null : name.trim(),
                            result.getRssi(),
                            services,
                            manufacturerIds
                    )
            );
        }

        @Override
        public void onBatchScanResults(List<ScanResult> results) {
            for (ScanResult result : results) {
                onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result);
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            runOnUiThread(() -> {
                if (!scanning) {
                    return;
                }
                handler.removeCallbacks(finishScanRunnable);
                scanning = false;
                activeScanUnfiltered = false;
                scanButton.setEnabled(true);
                unfilteredScanButton.setEnabled(true);
                status("BLE 扫描启动失败，错误码：" + errorCode);
            });
        }
    };

    private static String safeMessage(Throwable throwable) {
        Throwable value = throwable;
        while (value.getCause() != null) {
            value = value.getCause();
        }
        return value.getMessage() == null ? value.getClass().getSimpleName() : value.getMessage();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class ScanHit {
        final BluetoothDevice device;
        final String advertisedName;
        final int rssi;
        final List<UUID> services;
        final List<Integer> manufacturerIds;

        ScanHit(
                BluetoothDevice device,
                String advertisedName,
                int rssi,
                List<UUID> services,
                List<Integer> manufacturerIds
        ) {
            this.device = device;
            this.advertisedName = advertisedName;
            this.rssi = rssi;
            this.services = services;
            this.manufacturerIds = manufacturerIds;
        }

        String shortAddress() {
            String address = device.getAddress();
            if (address == null || address.length() < 5) {
                return "****";
            }
            return "****" + address.substring(address.length() - 5);
        }

        String inventoryLabel() {
            StringBuilder builder = new StringBuilder();
            String displayName = advertisedName == null ? "(unnamed)" : advertisedName;
            builder.append(displayName)
                    .append("  ")
                    .append(rssi)
                    .append(" dBm  [")
                    .append(shortAddress())
                    .append("]");
            if (displayName.startsWith("NBNavi")) {
                builder.append(" 仪表导航通道");
            }
            if (!manufacturerIds.isEmpty()) {
                builder.append(" mfg=");
                for (int index = 0; index < Math.min(2, manufacturerIds.size()); index++) {
                    if (index > 0) {
                        builder.append(',');
                    }
                    builder.append(String.format(
                            Locale.US,
                            "0x%04X",
                            manufacturerIds.get(index)
                    ));
                }
            }
            if (!services.isEmpty()) {
                builder.append(" svc=");
                for (int index = 0; index < Math.min(2, services.size()); index++) {
                    if (index > 0) {
                        builder.append(',');
                    }
                    String value = services.get(index).toString();
                    builder.append(value.length() > 18 ? value.substring(0, 18) : value);
                }
            }
            return builder.toString();
        }

        boolean isVehicleCandidate() {
            if (advertisedName == null) {
                return false;
            }
            return advertisedName.matches("^0W[A-Z0-9]{12}$")
                    && !advertisedName.startsWith("NBNavi");
        }
    }
}
