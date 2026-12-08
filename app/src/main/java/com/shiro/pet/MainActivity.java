package com.shiro.pet;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Window;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {
    private Button btnTogglePet, btnOverlayPerm, btnNotifPerm;
    private TextView tvSizeLabel, tvCityCurrent;
    private Button btnTheme, btnSound, btnMask, btnCrown;
    private EditText etSpecialCare, etCity;
    private CheckBox cbWeChat, cbQQ, cbMail;
    private Switch swAutoStart;

    private static final String[][] REGULAR_FORTUNES = {
            {"巧克比大吉", "吃巧克比", "加班熬夜", "今天运气像刚拆开的新盒巧克比，说不定还能抽出闪卡哦~"},
            {"动感上上签", "准点下班", "内耗纠结", "动感光波哔哔哔！今天遇到的麻烦都会自动退散~"},
            {"摸鱼大吉", "偷懒发呆", "绷得太紧", "小新温馨提示：适当摸鱼 5 分钟，干活效率翻两倍嘿嘿~"},
            {"小白棉云吉", "喝杯奶茶", "忘记喝水", "像小白一样软绵绵地过今天吧，所有好事都会主动滚到你身边！"},
            {"康达姆中吉", "听喜欢的歌", "委屈自己", "今天哪怕什么都不干，只要开开心心就已经满分啦~"},
            {"睡午觉吉", "伸大懒腰", "久坐不动", "站起来晃一晃吧！连小白都知道趴久了要翻个身呢~"},
            {"好运加倍签", "吃小零食", "错过晚饭", "今天适合吃点好吃的，烦恼交给明天的动感超人处理！"},
            {"春日部特吉", "早点休息", "胡思乱想", "大象~大象~你的鼻子怎么那么长~笑一下，今天就会很顺哦！"},
            {"松弛小吉", "散步吹风", "和自己较劲", "慢慢来也没关系，小新和小白一直蹲在屏幕陪着你呢~"},
            {"元气满满签", "夸夸自己", "否定自己", "你今天已经超级棒啦，小白给你疯狂摇尾巴点赞！🐾"}
    };

    private final List<JSONObject> privateTips = new ArrayList<>();
    private final Random rng = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadPrivateTips();
        buildUi();
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 101);
        }
    }

    private void loadPrivateTips() {
        privateTips.clear();
        try {
            JSONArray arr = new JSONArray(PetOverlayService.decryptPrivateTips(this));
            for (int i = 0; i < arr.length(); i++) {
                privateTips.add(arr.getJSONObject(i));
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (Settings.canDrawOverlays(this) && PetPrefs.isOverlayWanted(this) && !PetOverlayService.isRunning()) {
            startPetService();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable cardBg(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setStroke(dp(2), strokeColor);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#FFFDF4"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(180));
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(54), dp(54));
        iconLp.rightMargin = dp(12);
        header.addView(icon, iconLp);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText("小新 & 小白 手机桌宠");
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(Color.parseColor("#231F20"));
        TextView tvSub = new TextView(this);
        tvSub.setText("全部设置都在这里调节，顶层人物更清爽防误触~");
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSub.setTextColor(Color.parseColor("#7C6F64"));
        titles.addView(tvTitle);
        titles.addView(tvSub);
        header.addView(titles);
        root.addView(header);

        // Primary Toggle + Reset Position Row
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        topLp.topMargin = dp(16);

        btnTogglePet = new Button(this);
        btnTogglePet.setAllCaps(false);
        btnTogglePet.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        btnTogglePet.setTypeface(null, Typeface.BOLD);
        btnTogglePet.setTextColor(Color.parseColor("#231F20"));
        btnTogglePet.setBackground(cardBg(Color.parseColor("#FFDA6B"), Color.parseColor("#231F20"), 14));
        btnTogglePet.setOnClickListener(v -> {
            if (PetOverlayService.isRunning()) {
                PetPrefs.setOverlayWanted(this, false);
                stopService(new Intent(this, PetOverlayService.class));
                Toast.makeText(this, "小新和小白先休息啦~", Toast.LENGTH_SHORT).show();
            } else {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, "请先授予「悬浮窗权限」哦~", Toast.LENGTH_SHORT).show();
                    openOverlayPerm();
                    return;
                }
                PetPrefs.setOverlayWanted(this, true);
                startPetService();
                Toast.makeText(this, "小新和小白已经显化到屏幕顶层啦~", Toast.LENGTH_SHORT).show();
            }
            root.postDelayed(this::refreshStatus, 250);
        });
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        tLp.rightMargin = dp(8);
        topRow.addView(btnTogglePet, tLp);

        Button btnResetPos = new Button(this);
        btnResetPos.setText("📍归位");
        btnResetPos.setAllCaps(false);
        btnResetPos.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btnResetPos.setTypeface(null, Typeface.BOLD);
        btnResetPos.setTextColor(Color.parseColor("#231F20"));
        btnResetPos.setBackground(cardBg(Color.WHITE, Color.parseColor("#231F20"), 14));
        btnResetPos.setOnClickListener(v -> {
            PetOverlayService.resetPositionLive();
            Toast.makeText(this, "已回到右下角~", Toast.LENGTH_SHORT).show();
        });
        topRow.addView(btnResetPos, new LinearLayout.LayoutParams(dp(84), LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(topRow, topLp);

        // Card 1: Size 0-100 Slider + Appearance Controls
        LinearLayout lookCard = makeCard(root, "🎨 外观与大小（实时生效）");
        int initSize = PetPrefs.getSizePercent(this);
        tvSizeLabel = new TextView(this);
        tvSizeLabel.setText("📏 桌宠大小：" + initSize + " / 100");
        tvSizeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSizeLabel.setTypeface(null, Typeface.BOLD);
        tvSizeLabel.setTextColor(Color.parseColor("#3A312C"));
        lookCard.addView(tvSizeLabel);

        SeekBar sizeBar = new SeekBar(this);
        sizeBar.setMax(100);
        sizeBar.setProgress(initSize);
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvSizeLabel.setText("📏 桌宠大小：" + progress + " / 100");
                if (fromUser) {
                    PetOverlayService.updateSizePreviewOnly(progress);
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                PetOverlayService.beginLiveSizePreview(seekBar.getProgress());
            }
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int p = seekBar.getProgress();
                PetPrefs.setSizePercent(MainActivity.this, p);
                PetOverlayService.commitSizeLive(p);
            }
        });
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = dp(4);
        sbLp.bottomMargin = dp(10);
        lookCard.addView(sizeBar, sbLp);

        LinearLayout rowLook1 = makeBtnRow(lookCard);
        btnTheme = makeGridBtn(rowLook1, "", v -> {
            String next = "crayon".equals(PetPrefs.getTheme(this)) ? "tv" : "crayon";
            PetPrefs.setTheme(this, next);
            PetOverlayService.dispatchCommand("theme", next);
            refreshStatus();
        }, true);
        btnSound = makeGridBtn(rowLook1, "", v -> {
            boolean next = !PetPrefs.isSoundEnabled(this);
            PetPrefs.setSoundEnabled(this, next);
            PetOverlayService.dispatchCommand("sound", next ? "1" : "0");
            refreshStatus();
        }, false);

        LinearLayout rowLook2 = makeBtnRow(lookCard);
        btnMask = makeGridBtn(rowLook2, "", v -> {
            boolean next = !PetPrefs.isMaskOn(this);
            PetPrefs.setMaskOn(this, next);
            PetOverlayService.dispatchCommand("mask", next ? "1" : "0");
            refreshStatus();
        }, true);
        btnCrown = makeGridBtn(rowLook2, "", v -> {
            boolean next = !PetPrefs.isCrownOn(this);
            PetPrefs.setCrownOn(this, next);
            PetOverlayService.dispatchCommand("crown", next ? "1" : "0");
            refreshStatus();
        }, false);

        // Card 2: Interactive Actions & Daily Fortune Slip
        LinearLayout playCard = makeCard(root, "🎮 互动与每日抽签");
        LinearLayout rowPlay1 = makeBtnRow(playCard);
        makeGridBtn(rowPlay1, "🍪 喂小新巧克比", v -> {
            PetOverlayService.dispatchCommand("feed_shin", "");
            Toast.makeText(this, "已递给小新巧克比~", Toast.LENGTH_SHORT).show();
        }, true);
        makeGridBtn(rowPlay1, "🦴 喂小白小骨头", v -> {
            PetOverlayService.dispatchCommand("feed_shiro", "");
            Toast.makeText(this, "已递给小白小骨头~", Toast.LENGTH_SHORT).show();
        }, false);

        LinearLayout rowPlay2 = makeBtnRow(playCard);
        Button btnFortune = makeGridBtn(rowPlay2, "🎋 今日抽签", v -> showFortuneDialog(), true);
        btnFortune.setBackground(cardBg(Color.parseColor("#FFF0F5"), Color.parseColor("#C94A6A"), 10));
        makeGridBtn(rowPlay2, "💧 喝水提醒 30分", v -> {
            PetOverlayService.dispatchCommand("water", "");
            Toast.makeText(this, "已切换 30 分钟喝水提醒~", Toast.LENGTH_SHORT).show();
        }, false);

        // Card 3: Weather City Picker
        LinearLayout weatherCard = makeCard(root, "🌤️ 天气与地区设置");
        tvCityCurrent = new TextView(this);
        tvCityCurrent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvCityCurrent.setTextColor(Color.parseColor("#3D5A80"));
        tvCityCurrent.setPadding(0, 0, 0, dp(8));
        weatherCard.addView(tvCityCurrent);

        LinearLayout cityInputRow = new LinearLayout(this);
        cityInputRow.setOrientation(LinearLayout.HORIZONTAL);
        etCity = new EditText(this);
        etCity.setHint("输入城市名（如 上海 / 宁波 / 东京）");
        etCity.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        etCity.setPadding(dp(10), dp(7), dp(10), dp(7));
        etCity.setBackground(cardBg(Color.WHITE, Color.parseColor("#231F20"), 10));
        LinearLayout.LayoutParams ecLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ecLp.rightMargin = dp(6);
        cityInputRow.addView(etCity, ecLp);

        Button btnSetCity = new Button(this);
        btnSetCity.setText("切换");
        btnSetCity.setAllCaps(false);
        btnSetCity.setTextColor(Color.parseColor("#231F20"));
        btnSetCity.setBackground(cardBg(Color.parseColor("#FFDA6B"), Color.parseColor("#231F20"), 10));
        btnSetCity.setOnClickListener(v -> applyCity(etCity.getText().toString()));
        cityInputRow.addView(btnSetCity, new LinearLayout.LayoutParams(dp(64), dp(38)));
        weatherCard.addView(cityInputRow);

        LinearLayout quickCities = makeBtnRow(weatherCard);
        makeSmallChip(quickCities, "🌐 自动识别", v -> applyCity("auto"));
        makeSmallChip(quickCities, "北京", v -> applyCity("北京"));
        makeSmallChip(quickCities, "上海", v -> applyCity("上海"));
        makeSmallChip(quickCities, "深圳", v -> applyCity("深圳"));

        // Card 4: WeChat / QQ / Mail Alerts & Special Care
        LinearLayout msgCard = makeCard(root, "💬 微信 / QQ / 邮箱提醒 & 特别关心");
        LinearLayout checks = new LinearLayout(this);
        checks.setOrientation(LinearLayout.HORIZONTAL);
        cbWeChat = makeCheck("💬 微信", PetPrefs.isWeChatEnabled(this), v -> PetPrefs.setWeChatEnabled(this, cbWeChat.isChecked()));
        cbQQ = makeCheck("🐧 QQ", PetPrefs.isQQEnabled(this), v -> PetPrefs.setQQEnabled(this, cbQQ.isChecked()));
        cbMail = makeCheck("📧 邮箱", PetPrefs.isMailEnabled(this), v -> PetPrefs.setMailEnabled(this, cbMail.isChecked()));
        checks.addView(cbWeChat);
        checks.addView(cbQQ);
        checks.addView(cbMail);
        msgCard.addView(checks);

        TextView tvSc = new TextView(this);
        tvSc.setText("💖 特别关心昵称（选填，多个用逗号隔开；收到消息冒粉色爱心）：");
        tvSc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSc.setTextColor(Color.parseColor("#554E49"));
        tvSc.setPadding(0, dp(6), 0, dp(6));
        msgCard.addView(tvSc);

        LinearLayout scRow = new LinearLayout(this);
        scRow.setOrientation(LinearLayout.HORIZONTAL);
        etSpecialCare = new EditText(this);
        etSpecialCare.setHint("输入微信/QQ备注名…");
        etSpecialCare.setText(PetPrefs.getSpecialCareNames(this));
        etSpecialCare.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        etSpecialCare.setPadding(dp(10), dp(7), dp(10), dp(7));
        etSpecialCare.setBackground(cardBg(Color.WHITE, Color.parseColor("#231F20"), 10));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        etLp.rightMargin = dp(6);
        scRow.addView(etSpecialCare, etLp);

        Button btnSaveSc = new Button(this);
        btnSaveSc.setText("保存");
        btnSaveSc.setAllCaps(false);
        btnSaveSc.setTextColor(Color.parseColor("#231F20"));
        btnSaveSc.setBackground(cardBg(Color.parseColor("#FFD1DC"), Color.parseColor("#C94A6A"), 10));
        btnSaveSc.setOnClickListener(v -> {
            PetPrefs.setSpecialCareNames(this, etSpecialCare.getText().toString());
            Toast.makeText(this, "特别关心设置已保存 💖", Toast.LENGTH_SHORT).show();
        });
        scRow.addView(btnSaveSc, new LinearLayout.LayoutParams(dp(64), dp(38)));
        msgCard.addView(scRow);

        LinearLayout testRow = makeBtnRow(msgCard);
        makeGridBtn(testRow, "测试微信提醒", v -> PetOverlayService.dispatchMessageEvent("wechat", ""), true);
        Button btnTestSc = makeGridBtn(testRow, "测试特别关心 💖", v -> PetOverlayService.dispatchMessageEvent("special_care", "特别关心"), false);
        btnTestSc.setBackground(cardBg(Color.parseColor("#FFF0F5"), Color.parseColor("#C94A6A"), 10));

        // Card 5: Permissions & Boot
        LinearLayout permCard = makeCard(root, "⚙️ 权限与开机自启");
        btnOverlayPerm = makeActionRow(permCard, "🪟 悬浮窗权限（显示在顶层）", v -> openOverlayPerm());
        btnNotifPerm = makeActionRow(permCard, "🔔 通知监听权限（消息提醒）", v -> openNotifPerm());

        swAutoStart = new Switch(this);
        swAutoStart.setText("🚀 开机自动显化桌宠");
        swAutoStart.setChecked(PetPrefs.isAutoStart(this));
        swAutoStart.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        swAutoStart.setTextColor(Color.parseColor("#231F20"));
        swAutoStart.setPadding(0, dp(10), 0, 0);
        swAutoStart.setOnCheckedChangeListener((b, checked) -> PetPrefs.setAutoStart(this, checked));
        permCard.addView(swAutoStart);

        setContentView(scroll);
    }

    private void applyCity(String raw) {
        if (!PetOverlayService.isRunning()) {
            Toast.makeText(this, "请先显化桌宠后再切换天气哦~", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "正在切换天气…", Toast.LENGTH_SHORT).show();
        PetOverlayService.requestWeatherCity(
                raw,
                () -> {
                    refreshStatus();
                    Toast.makeText(this, "天气地区已更新 ✨", Toast.LENGTH_SHORT).show();
                },
                err -> Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
        );
    }

    private void showFortuneDialog() {
        boolean useSweet = !privateTips.isEmpty() && rng.nextFloat() < 0.30f;
        String kindLabel, grade, yi, ji, text;
        if (useSweet) {
            JSONObject obj = privateTips.get(rng.nextInt(privateTips.size()));
            kindLabel = "💌 隐藏小纸条";
            grade = obj.optString("grade", "心动彩蛋签");
            yi = obj.optString("yi", "");
            ji = obj.optString("ji", "");
            text = obj.optString("text", "");
            PetOverlayService.dispatchMessageEvent("special_care", "");
        } else {
            String[] item = REGULAR_FORTUNES[rng.nextInt(REGULAR_FORTUNES.length)];
            kindLabel = "🎋 今日运势";
            grade = item[0];
            yi = item[1];
            ji = item[2];
            text = item[3];
        }

        int cardFill = useSweet ? Color.parseColor("#FFF5F8") : Color.parseColor("#FFFDF4");
        int borderCol = useSweet ? Color.parseColor("#C94A6A") : Color.parseColor("#231F20");
        int badgeFill = useSweet ? Color.parseColor("#FFD1DC") : Color.parseColor("#FFE066");
        int badgeTextCol = useSweet ? Color.parseColor("#A62B4D") : Color.parseColor("#231F20");
        int yijiBg = useSweet ? Color.parseColor("#FFE5EE") : Color.parseColor("#FFF3CC");
        int yiCol = useSweet ? Color.parseColor("#C94A6A") : Color.parseColor("#2F7D4B");
        int kindCol = useSweet ? Color.parseColor("#C94A6A") : Color.parseColor("#7C6F64");

        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(cardBg(cardFill, borderCol, 16));

        // Top row: kind + grade pill + close X
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvKind = new TextView(this);
        tvKind.setText(kindLabel);
        tvKind.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvKind.setTypeface(null, Typeface.BOLD);
        tvKind.setTextColor(kindCol);
        top.addView(tvKind);

        TextView tvGrade = new TextView(this);
        tvGrade.setText(grade);
        tvGrade.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvGrade.setTypeface(null, Typeface.BOLD);
        tvGrade.setTextColor(badgeTextCol);
        tvGrade.setPadding(dp(9), dp(2), dp(9), dp(2));
        tvGrade.setBackground(cardBg(badgeFill, borderCol, 20));
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gLp.leftMargin = dp(8);
        top.addView(tvGrade, gLp);

        View spacer = new View(this);
        top.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView tvClose = new TextView(this);
        tvClose.setText("✕");
        tvClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvClose.setTypeface(null, Typeface.BOLD);
        tvClose.setTextColor(Color.parseColor("#8B7E74"));
        tvClose.setPadding(dp(6), 0, dp(2), 0);
        tvClose.setOnClickListener(v -> dlg.dismiss());
        top.addView(tvClose);
        card.addView(top);

        // Divider line
        View div = new View(this);
        div.setBackgroundColor(useSweet ? Color.parseColor("#F3C1CF") : Color.parseColor("#E3DAC8"));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        dLp.topMargin = dp(10);
        dLp.bottomMargin = dp(10);
        card.addView(div, dLp);

        // 宜 / 忌 box
        LinearLayout yiji = new LinearLayout(this);
        yiji.setOrientation(LinearLayout.HORIZONTAL);
        yiji.setPadding(dp(12), dp(7), dp(12), dp(7));
        GradientDrawable yijiBgDraw = new GradientDrawable();
        yijiBgDraw.setColor(yijiBg);
        yijiBgDraw.setCornerRadius(dp(10));
        yiji.setBackground(yijiBgDraw);

        TextView tvYi = new TextView(this);
        tvYi.setText("宜：" + yi);
        tvYi.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvYi.setTypeface(null, Typeface.BOLD);
        tvYi.setTextColor(yiCol);
        yiji.addView(tvYi, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvJi = new TextView(this);
        tvJi.setText("忌：" + ji);
        tvJi.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvJi.setTypeface(null, Typeface.BOLD);
        tvJi.setTextColor(Color.parseColor("#C44545"));
        yiji.addView(tvJi, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(yiji);

        // Main quote text
        TextView tvText = new TextView(this);
        tvText.setText(text);
        tvText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvText.setLineSpacing(dp(4), 1f);
        tvText.setTextColor(Color.parseColor("#3A312C"));
        tvText.setPadding(dp(2), dp(12), dp(2), dp(14));
        card.addView(tvText);

        // Action buttons row
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        Button btnAgain = new Button(this);
        btnAgain.setText("🔄 再抽一张");
        btnAgain.setAllCaps(false);
        btnAgain.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnAgain.setTypeface(null, Typeface.BOLD);
        btnAgain.setTextColor(badgeTextCol);
        btnAgain.setBackground(cardBg(badgeFill, borderCol, 11));
        btnAgain.setOnClickListener(v -> {
            dlg.dismiss();
            showFortuneDialog();
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        b1Lp.rightMargin = dp(8);
        btns.addView(btnAgain, b1Lp);

        Button btnOk = new Button(this);
        btnOk.setText("收起");
        btnOk.setAllCaps(false);
        btnOk.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnOk.setTypeface(null, Typeface.BOLD);
        btnOk.setTextColor(Color.parseColor("#231F20"));
        btnOk.setBackground(cardBg(Color.WHITE, Color.parseColor("#231F20"), 11));
        btnOk.setOnClickListener(v -> dlg.dismiss());
        btns.addView(btnOk, new LinearLayout.LayoutParams(0, dp(38), 1f));

        card.addView(btns);
        dlg.setContentView(card);
        dlg.show();
        if (dlg.getWindow() != null) {
            int sw = getResources().getDisplayMetrics().widthPixels;
            int targetW = Math.min(dp(258), Math.round(sw * 0.78f));
            dlg.getWindow().setLayout(targetW, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private LinearLayout makeCard(LinearLayout parent, String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(14));
        card.setBackground(cardBg(Color.WHITE, Color.parseColor("#231F20"), 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        parent.addView(card, lp);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#231F20"));
        tv.setPadding(0, 0, 0, dp(8));
        card.addView(tv);
        return card;
    }

    private LinearLayout makeBtnRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        parent.addView(row, lp);
        return row;
    }

    private Button makeGridBtn(LinearLayout row, String text, View.OnClickListener click, boolean hasRightGap) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        btn.setPadding(dp(4), 0, dp(4), 0);
        btn.setSingleLine(true);
        btn.setTextColor(Color.parseColor("#231F20"));
        btn.setBackground(cardBg(Color.parseColor("#FFFDF7"), Color.parseColor("#231F20"), 10));
        btn.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        if (hasRightGap) lp.rightMargin = dp(8);
        row.addView(btn, lp);
        return btn;
    }

    private void makeSmallChip(LinearLayout row, String text, View.OnClickListener click) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        btn.setTextColor(Color.parseColor("#231F20"));
        btn.setPadding(dp(4), 0, dp(4), 0);
        btn.setBackground(cardBg(Color.parseColor("#FFF8DC"), Color.parseColor("#231F20"), 8));
        btn.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(32), 1f);
        lp.rightMargin = dp(5);
        row.addView(btn, lp);
    }

    private Button makeActionRow(LinearLayout card, String label, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(6);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTextColor(Color.parseColor("#3A312C"));
        row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button btn = new Button(this);
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btn.setOnClickListener(click);
        row.addView(btn, new LinearLayout.LayoutParams(dp(80), dp(34)));
        card.addView(row, rlp);
        return btn;
    }

    private CheckBox makeCheck(String text, boolean checked, View.OnClickListener click) {
        CheckBox cb = new CheckBox(this);
        cb.setText(text);
        cb.setChecked(checked);
        cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        cb.setTextColor(Color.parseColor("#231F20"));
        cb.setOnClickListener(click);
        cb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return cb;
    }

    private void openOverlayPerm() {
        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
        startActivity(i);
    }

    private void openNotifPerm() {
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    private boolean isNotifListenerEnabled() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) return false;
        ComponentName cn = new ComponentName(this, PetNotificationService.class);
        return flat.contains(cn.flattenToString()) || flat.contains(getPackageName());
    }

    private void startPetService() {
        Intent svc = new Intent(this, PetOverlayService.class);
        ContextCompat.startForegroundService(this, svc);
    }

    private void refreshStatus() {
        boolean running = PetOverlayService.isRunning();
        btnTogglePet.setText(running ? "😴 收起顶层桌宠" : "✨ 显化到屏幕顶层");

        btnTheme.setText("crayon".equals(PetPrefs.getTheme(this)) ? "🎨 蜡笔绘本风" : "🎨 原版番剧风");
        btnSound.setText(PetPrefs.isSoundEnabled(this) ? "🔊 音效：开" : "🔇 音效：关");
        btnMask.setText(PetPrefs.isMaskOn(this) ? "⚡ 动感面具：开" : "⚡ 动感面具：关");
        btnCrown.setText(PetPrefs.isCrownOn(this) ? "👑 小白皇冠：开" : "👑 小白皇冠：关");

        String savedCity = PetPrefs.getWeatherCityName(this);
        tvCityCurrent.setText("当前地区：" + (savedCity.isEmpty() ? "🌐 自动识别当前位置" : ("📍 " + savedCity)));

        boolean hasOverlay = Settings.canDrawOverlays(this);
        btnOverlayPerm.setText(hasOverlay ? "✓ 已开启" : "去授权");
        btnOverlayPerm.setBackground(cardBg(
                Color.parseColor(hasOverlay ? "#D8F5E0" : "#FFF0B8"),
                Color.parseColor("#231F20"), 9));

        boolean hasNotif = isNotifListenerEnabled();
        btnNotifPerm.setText(hasNotif ? "✓ 已开启" : "去授权");
        btnNotifPerm.setBackground(cardBg(
                Color.parseColor(hasNotif ? "#D8F5E0" : "#FFF0B8"),
                Color.parseColor("#231F20"), 9));
    }
}
