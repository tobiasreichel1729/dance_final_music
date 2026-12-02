package de.dancefinalmusic;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import de.dancefinalmusic.databinding.ActivityMainBinding;
import de.dancefinalmusic.util.SettingsManager;
import de.dancefinalmusic.util.ThemeHelper;
import de.dancefinalmusic.util.Translations;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements SingleDancePlayer.StateListener {

    private static final int DURATION_MIN = 10;
    private static final int DURATION_MAX = 300;
    private static final int DURATION_STEP = 5;
    private static final int PAUSE_MIN = 0;
    private static final int PAUSE_MAX = 60;
    private static final int ROUNDS_MIN = 1;
    private static final int ROUNDS_MAX = 10;
    private static final int HEAPS_MIN = 1;
    private static final int HEAPS_MAX = SettingsManager.MAX_HEAPS;
    private static final int BURST_PAUSE_MIN = 0;
    private static final int BURST_PAUSE_MAX = 60;
    private static final int TEMPO_MIN = 50;
    private static final int TEMPO_MAX = 150;
    private static final int TEMPO_STEP = 5;

    private static final long HOLD_INITIAL_DELAY_MS = 400;
    private static final long HOLD_MIN_DELAY_MS = 40;
    private static final String STATE_HEAP_EXPANDED = "heapExpanded";
    private static final String STATE_ROUNDS_EXPANDED = "roundsExpanded";

    private ActivityMainBinding binding;
    private SettingsManager settings;
    private String lang = "de";
    private boolean heapExpanded = false;
    private boolean roundsExpanded = false;
    private final Handler holdHandler = new Handler(Looper.getMainLooper());
    private long holdDelayMs = HOLD_INITIAL_DELAY_MS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState != null) {
            heapExpanded = savedInstanceState.getBoolean(STATE_HEAP_EXPANDED, false);
            roundsExpanded = savedInstanceState.getBoolean(STATE_ROUNDS_EXPANDED, false);
        }

        settings = SettingsManager.getInstance(this);
        lang = settings.getLanguage();
        applyThemeAndColors();
        setupListeners();
        updateValues();
        de.dancefinalmusic.util.FolderGuard.promptOnFirstRun(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HEAP_EXPANDED, heapExpanded);
        outState.putBoolean(STATE_ROUNDS_EXPANDED, roundsExpanded);
    }

    @Override
    protected void onResume() {
        super.onResume();
        lang = settings.getLanguage();
        applyThemeAndColors();
        updateValues();
        SingleDancePlayer.getInstance().addListener(this);
        rebuildSingleDanceList();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SingleDancePlayer.getInstance().removeListener(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        SingleDancePlayer.getInstance().stop();
    }

    @Override
    public void onPlaybackStateChanged() {
        runOnUiThread(this::rebuildSingleDanceList);
    }

    private void applyThemeAndColors() {
        String theme = ThemeHelper.getEffectiveTheme(this, settings.getTheme());
        int accentIndex = settings.getAccentColorIndex();
        String lang = settings.getLanguage();

        ThemeHelper.applyTheme(this, theme, accentIndex);
        int accent = ThemeHelper.getAccentColor(accentIndex);
        int bg = ThemeHelper.getBackgroundColor(theme);
        int surface = ThemeHelper.getSurfaceColor(theme);
        int onBg = ThemeHelper.getOnBackgroundColor(theme);
        int onSurface = ThemeHelper.getOnSurfaceColor(theme);
        int onSurfaceVariant = ThemeHelper.getOnSurfaceVariantColor(theme);

        binding.getRoot().setBackgroundColor(bg);
        binding.appTitle.setTextColor(onBg);
        binding.settingsBtn.setImageTintList(ColorStateList.valueOf(onBg));
        binding.settingsBtn.setBackground(ThemeHelper.createCircleBackground(theme));

        binding.danceStyleCard.setBackgroundColor(surface);
        binding.selectDancesCard.setBackgroundColor(surface);
        binding.singleDanceCard.setBackgroundColor(surface);
        binding.musicTimingCard.setBackgroundColor(surface);
        binding.heapSettingsCard.setBackgroundColor(surface);
        binding.burstSettingsCard.setBackgroundColor(surface);

        binding.styleHeader.setTextColor(accent);
        binding.selectDancesLabel.setTextColor(accent);
        binding.selectDancesSublabel.setTextColor(onSurfaceVariant);
        binding.singleDanceTitle.setTextColor(accent);
        binding.musicTimingLabel.setTextColor(accent);
        binding.heapSettingsLabel.setTextColor(accent);
        binding.burstSettingsLabel.setTextColor(accent);
        binding.heapSettingsHint.setTextColor(onSurfaceVariant);
        binding.heapSettingsSummary.setTextColor(onSurfaceVariant);
        binding.burstSettingsSummary.setTextColor(onSurfaceVariant);
        binding.heapDancesSublabel.setTextColor(onSurfaceVariant);
        binding.heapArrow.setTextColor(accent);
        binding.burstArrow.setTextColor(accent);

        binding.durationLabel.setTextColor(onSurface);
        binding.pauseLabel.setTextColor(onSurface);
        binding.tempoLabel.setTextColor(onSurface);
        binding.heapsLabel.setTextColor(onSurface);
        binding.roundsLabel.setTextColor(onSurface);
        binding.burstPauseLabel.setTextColor(onSurface);
        binding.durationValue.setTextColor(onBg);
        binding.pauseValue.setTextColor(onBg);
        binding.tempoValue.setTextColor(onBg);
        binding.heapsValue.setTextColor(onBg);
        binding.roundsValue.setTextColor(onBg);
        binding.burstPauseValue.setTextColor(onBg);

        updateStyleButtons(accent, theme);
        styleStepperButton(binding.durationMinusBtn, accent);
        styleStepperButton(binding.durationPlusBtn, accent);
        styleStepperButton(binding.pauseMinusBtn, accent);
        styleStepperButton(binding.pausePlusBtn, accent);
        styleStepperButton(binding.tempoMinusBtn, accent);
        styleStepperButton(binding.tempoPlusBtn, accent);
        styleStepperButton(binding.heapsMinusBtn, accent);
        styleStepperButton(binding.heapsPlusBtn, accent);
        styleStepperButton(binding.roundsMinusBtn, accent);
        styleStepperButton(binding.roundsPlusBtn, accent);
        styleStepperButton(binding.burstPauseMinusBtn, accent);
        styleStepperButton(binding.burstPausePlusBtn, accent);

        binding.startButton.setBackgroundColor(accent);
        binding.startButtonText.setTextColor(Color.WHITE);

        updateLabels(lang);
    }

    private void updateStyleButtons(int accent, String theme) {
        applyToggleButton(binding.standardBtn, "standard".equals(settings.getDanceStyle()), accent, theme);
        applyToggleButton(binding.lateinBtn, "latein".equals(settings.getDanceStyle()), accent, theme);
    }

    private void applyToggleButton(Button btn, boolean active, int accent, String theme) {
        if (btn == null) return;
        btn.setBackgroundTintList(null);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(dpToPx(10));
        if (active) {
            drawable.setColor(accent);
            btn.setTextColor(Color.WHITE);
        } else {
            drawable.setColor(ThemeHelper.getButtonBgColor(theme));
            drawable.setStroke(dpToPx(1), ThemeHelper.getButtonBorderColor(theme));
            btn.setTextColor(ThemeHelper.getOnSurfaceColor(theme));
        }
        btn.setBackground(drawable);
    }

    private void styleStepperButton(Button btn, int accent) {
        if (btn == null) return;
        btn.setBackgroundTintList(null);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(dpToPx(10));
        drawable.setColor(accent);
        btn.setBackground(drawable);
        btn.setTextColor(Color.WHITE);
    }

    private void updateLabels(String lang) {
        binding.styleHeader.setText(Translations.getDanceStyle(lang));
        binding.standardBtn.setText(Translations.getStandardLabel(lang));
        binding.lateinBtn.setText(Translations.getLateinLabel(lang));
        binding.selectDancesLabel.setText(Translations.getSelectDances(lang));
        binding.selectDancesSublabel.setText(getSelectedDancesSublabel(lang));
        binding.singleDanceTitle.setText(Translations.getSingleDanceTitle(lang));
        binding.musicTimingLabel.setText(Translations.getMusicTiming(lang));
        binding.durationLabel.setText(Translations.getMusicDuration(lang));
        binding.pauseLabel.setText(Translations.getMusicPause(lang));
        binding.tempoLabel.setText(Translations.getTempo(lang));
        binding.heapSettingsLabel.setText(Translations.getHeaps(lang));
        binding.heapSettingsHint.setText(Translations.getHeapsHint(lang));
        binding.heapsLabel.setText(Translations.getHeapCountLabel(lang));
        binding.burstSettingsLabel.setText(Translations.getBurstSettings(lang));
        binding.roundsLabel.setText(Translations.getRoundsCountLabel(lang));
        binding.burstPauseLabel.setText(Translations.getBurstPause(lang));
        binding.startButtonText.setText(Translations.getStart(lang));
        updateHeapOptions();
    }

    private void updateValues() {
        binding.durationValue.setText(settings.getMusicDuration() + "s");
        binding.pauseValue.setText(settings.getMusicPause() + "s");
        binding.tempoValue.setText(Math.round(settings.getTempo() * 100) + "%");
        binding.heapsValue.setText(String.valueOf(settings.getHeapCount()));
        binding.roundsValue.setText(String.valueOf(settings.getBurstCount()));
        binding.burstPauseValue.setText(settings.getBurstPause() + "s");
        updateHeapOptions();
        updateSectionStates();
    }

    private String getSelectedDancesSublabel(String lang) {
        List<String> dances = settings.getSelectedDancesList();
        if (dances.isEmpty()) {
            return Translations.getSelectDancesHint(lang);
        }
        List<String> display = new ArrayList<>();
        for (String dance : dances) {
            display.add(Translations.getDanceName(lang, dance));
        }
        return String.join(", ", display);
    }

    private void setupListeners() {
        binding.settingsBtn.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        binding.selectDancesCard.setOnClickListener(v ->
                startActivity(new Intent(this, DanceSelectActivity.class)));

        binding.heapHeader.setOnClickListener(v -> {
            heapExpanded = !heapExpanded;
            updateSectionStates();
        });
        binding.burstHeader.setOnClickListener(v -> {
            roundsExpanded = !roundsExpanded;
            updateSectionStates();
        });

        binding.standardBtn.setOnClickListener(v -> setDanceStyle("standard"));
        binding.lateinBtn.setOnClickListener(v -> setDanceStyle("latein"));

        setupHoldToRepeat(binding.durationMinusBtn, () -> changeDuration(-DURATION_STEP));
        setupHoldToRepeat(binding.durationPlusBtn, () -> changeDuration(DURATION_STEP));
        setupHoldToRepeat(binding.pauseMinusBtn, () -> changePause(-1));
        setupHoldToRepeat(binding.pausePlusBtn, () -> changePause(1));
        setupHoldToRepeat(binding.tempoMinusBtn, () -> changeTempo(-TEMPO_STEP));
        setupHoldToRepeat(binding.tempoPlusBtn, () -> changeTempo(TEMPO_STEP));
        setupHoldToRepeat(binding.heapsMinusBtn, () -> changeHeapCount(-1));
        setupHoldToRepeat(binding.heapsPlusBtn, () -> changeHeapCount(1));
        setupHoldToRepeat(binding.roundsMinusBtn, () -> changeRounds(-1));
        setupHoldToRepeat(binding.roundsPlusBtn, () -> changeRounds(1));
        setupHoldToRepeat(binding.burstPauseMinusBtn, () -> changeBurstPause(-1));
        setupHoldToRepeat(binding.burstPausePlusBtn, () -> changeBurstPause(1));

        binding.durationValue.setOnClickListener(v ->
                startInlineEdit(binding.durationValue, settings.getMusicDuration(),
                        DURATION_MIN, DURATION_MAX, DURATION_STEP, value -> {
                            settings.setMusicDuration(value);
                            updateValues();
                        }));
        binding.pauseValue.setOnClickListener(v ->
                startInlineEdit(binding.pauseValue, settings.getMusicPause(),
                        PAUSE_MIN, PAUSE_MAX, 1, value -> {
                            settings.setMusicPause(value);
                            updateValues();
                        }));
        binding.heapsValue.setOnClickListener(v ->
                startInlineEdit(binding.heapsValue, settings.getHeapCount(),
                        HEAPS_MIN, HEAPS_MAX, 1, value -> {
                            settings.setHeapCount(value);
                            updateValues();
                        }));
        binding.roundsValue.setOnClickListener(v ->
                startInlineEdit(binding.roundsValue, settings.getBurstCount(),
                        ROUNDS_MIN, ROUNDS_MAX, 1, value -> {
                            settings.setBurstCount(value);
                            updateValues();
                        }));
        binding.burstPauseValue.setOnClickListener(v ->
                startInlineEdit(binding.burstPauseValue, settings.getBurstPause(),
                        BURST_PAUSE_MIN, BURST_PAUSE_MAX, 1, value -> {
                            settings.setBurstPause(value);
                            updateValues();
                        }));
        binding.tempoValue.setOnClickListener(v ->
                startInlineEdit(binding.tempoValue, Math.round(settings.getTempo() * 100),
                        TEMPO_MIN, TEMPO_MAX, TEMPO_STEP, value -> {
                            settings.setTempo(value / 100f);
                            SingleDancePlayer.getInstance().updateTempo();
                            updateValues();
                        }));

        binding.sameMusicHeapsBtn.setOnClickListener(v -> {
            settings.setSameMusicInHeaps(!settings.isSameMusicInHeaps());
            updateHeapOptions();
        });
        binding.sameHeapsAllDancesBtn.setOnClickListener(v -> {
            boolean enable = !settings.isSameHeapsForAllDances();
            settings.setSameHeapsForAllDances(enable);
            updateHeapOptions();
            if (!enable) {
                showHeapCountsDialog();
            }
        });
        binding.heapDancesSublabel.setOnClickListener(v -> showHeapCountsDialog());

        binding.startButton.setOnClickListener(v -> {
            SingleDancePlayer.getInstance().stop();
            List<String> dances = settings.getSelectedDancesList();
            if (dances.isEmpty()) {
                startActivity(new Intent(this, DanceSelectActivity.class));
            } else {
                if (!de.dancefinalmusic.util.FolderGuard.ensureFolders(this, dances)) {
                    return;
                }
                startActivity(new Intent(this, DanceTimerActivity.class));
            }
        });
    }

    private void rebuildSingleDanceList() {
        LinearLayout list = binding.singleDanceList;
        list.removeAllViews();

        String theme = ThemeHelper.getEffectiveTheme(this, settings.getTheme());
        int accent = ThemeHelper.getAccentColor(settings.getAccentColorIndex());
        String style = settings.getDanceStyle();
        String playingDance = SingleDancePlayer.getInstance().getPlayingDance();

        for (String dance : settings.getAvailableDances(style)) {
            boolean isPlaying = dance.equals(playingDance) && SingleDancePlayer.getInstance().isPlaying();
            Button btn = new Button(this);
            btn.setText(Translations.getDanceName(settings.getLanguage(), dance));
            btn.setTextSize(11);
            btn.setAllCaps(false);
            btn.setPadding(dpToPx(2), 0, dpToPx(2), 0);
            btn.setMinWidth(0);
            btn.setMinHeight(0);
            applyToggleButton(btn, isPlaying, accent, theme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    dpToPx(44), 1f);
            lp.setMargins(dpToPx(1), 0, dpToPx(1), 0);
            btn.setOnClickListener(v -> {
                SingleDancePlayer player = SingleDancePlayer.getInstance();
                if (dance.equals(player.getPlayingDance())) {
                    startActivity(new Intent(this, PlayerActivity.class));
                } else {
                    if (!de.dancefinalmusic.util.FolderGuard.ensureFolder(this, style, dance)) {
                        return;
                    }
                    player.start(this, style, dance);
                    startActivity(new Intent(this, PlayerActivity.class));
                }
            });
            list.addView(btn, lp);
        }
    }

    private void changeTempo(int delta) {
        int percent = clamp(Math.round(settings.getTempo() * 100) + delta, TEMPO_MIN, TEMPO_MAX);
        settings.setTempo(percent / 100f);
        SingleDancePlayer.getInstance().updateTempo();
        updateValues();
    }

    private void setDanceStyle(String style) {
        if (style.equals(settings.getDanceStyle())) return;
        settings.setDanceStyle(style);
        applyThemeAndColors();
        rebuildSingleDanceList();
    }

    private void setupHoldToRepeat(Button btn, Runnable action) {
        Runnable repeat = new Runnable() {
            @Override
            public void run() {
                action.run();
                holdDelayMs = Math.max(HOLD_MIN_DELAY_MS, (long) (holdDelayMs * 0.85));
                holdHandler.postDelayed(this, holdDelayMs);
            }
        };

        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    holdHandler.removeCallbacksAndMessages(null);
                    holdDelayMs = HOLD_INITIAL_DELAY_MS;
                    action.run();
                    holdHandler.postDelayed(repeat, holdDelayMs);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    holdHandler.removeCallbacksAndMessages(null);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void changeDuration(int delta) {
        int value = clamp(settings.getMusicDuration() + delta, DURATION_MIN, DURATION_MAX);
        settings.setMusicDuration(value);
        updateValues();
    }

    private void changePause(int delta) {
        int value = clamp(settings.getMusicPause() + delta, PAUSE_MIN, PAUSE_MAX);
        settings.setMusicPause(value);
        updateValues();
    }

    private void changeRounds(int delta) {
        int value = clamp(settings.getBurstCount() + delta, ROUNDS_MIN, ROUNDS_MAX);
        settings.setBurstCount(value);
        updateValues();
    }

    private void changeBurstPause(int delta) {
        int value = clamp(settings.getBurstPause() + delta, BURST_PAUSE_MIN, BURST_PAUSE_MAX);
        settings.setBurstPause(value);
        updateValues();
    }

    private void changeHeapCount(int delta) {
        int value = clamp(settings.getHeapCount() + delta, HEAPS_MIN, HEAPS_MAX);
        settings.setHeapCount(value);
        updateValues();
    }

    private void updateHeapOptions() {
        String theme = ThemeHelper.getEffectiveTheme(this, settings.getTheme());
        int accent = ThemeHelper.getAccentColor(settings.getAccentColorIndex());
        boolean sameMusic = settings.isSameMusicInHeaps();
        boolean uniform = settings.isSameHeapsForAllDances();

        binding.sameMusicHeapsBtn.setText(Translations.getToggleState(lang,
                Translations.getSameMusicInHeaps(lang), sameMusic));
        binding.sameHeapsAllDancesBtn.setText(Translations.getToggleState(lang,
                Translations.getSameHeapsForAllDances(lang), uniform));
        applyToggleButton(binding.sameMusicHeapsBtn, sameMusic, accent, theme);
        applyToggleButton(binding.sameHeapsAllDancesBtn, uniform, accent, theme);

        if (uniform) {
            binding.heapDancesSublabel.setVisibility(View.GONE);
        } else {
            binding.heapDancesSublabel.setVisibility(View.VISIBLE);
            binding.heapDancesSublabel.setText(buildHeapCountsSummary());
        }

        updateSectionSummaries();
    }

    private void updateSectionStates() {
        binding.heapContent.setVisibility(heapExpanded ? View.VISIBLE : View.GONE);
        binding.burstContent.setVisibility(roundsExpanded ? View.VISIBLE : View.GONE);
        binding.heapArrow.setText(heapExpanded ? "▴" : "▾");
        binding.burstArrow.setText(roundsExpanded ? "▴" : "▾");
    }

    private void updateSectionSummaries() {
        List<String> dances = settings.getSelectedDancesList();
        int steps = settings.buildHeapSteps(dances).size();
        binding.heapSettingsSummary.setText(Translations.getHeapSummary(lang,
                settings.getHeapCount(), steps, settings.isSameMusicInHeaps(),
                settings.isSameHeapsForAllDances()));
        binding.burstSettingsSummary.setText(Translations.getRoundsSummary(lang,
                settings.getBurstCount(), settings.getBurstPause()));
    }

    private String buildHeapCountsSummary() {
        List<String> dances = settings.getSelectedDancesList();
        if (dances.isEmpty()) {
            return Translations.getSelectDancesHint(lang);
        }
        int global = settings.getHeapCount();
        List<String> parts = new ArrayList<>();
        for (String dance : dances) {
            int count = settings.getDanceHeapCount(dance);
            if (count <= 0) count = global;
            parts.add(Translations.getDanceName(lang, dance) + ": " + count);
        }
        return String.join("  ·  ", parts);
    }

    private void showHeapCountsDialog() {
        final List<String> dances = settings.getSelectedDancesList();
        if (dances.isEmpty()) {
            Toast.makeText(this, Translations.getSelectDancesHint(lang), Toast.LENGTH_SHORT).show();
            return;
        }

        String dialogTheme = ThemeHelper.getEffectiveTheme(this, settings.getTheme());
        int accent = ThemeHelper.getAccentColor(settings.getAccentColorIndex());
        int global = settings.getHeapCount();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(20);
        root.setPadding(pad, dpToPx(16), pad, dpToPx(8));
        root.addView(ThemeHelper.createDialogTitle(this,
                Translations.getHeapCountsDialogTitle(lang), dialogTheme));

        TextView hint = new TextView(this);
        hint.setText(Translations.getHeapCountsDialogHint(lang, global));
        hint.setTextSize(13);
        hint.setTextColor(ThemeHelper.getOnSurfaceVariantColor(dialogTheme));
        hint.setPadding(0, 0, 0, dpToPx(8));
        root.addView(hint);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        final List<String> rowDances = new ArrayList<>();
        final List<TextView> rowValues = new ArrayList<>();

        for (String dance : dances) {
            int initial = settings.getDanceHeapCount(dance);
            if (initial <= 0) initial = global;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dpToPx(2), 0, dpToPx(2));

            TextView name = new TextView(this);
            name.setText(Translations.getDanceName(lang, dance));
            name.setTextSize(15);
            name.setTextColor(ThemeHelper.getOnSurfaceColor(dialogTheme));
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button minus = new Button(this);
            minus.setText("-");
            minus.setTextSize(18);
            minus.setMinWidth(0);
            minus.setMinHeight(0);
            minus.setPadding(0, 0, 0, 0);
            styleStepperButton(minus, accent);
            row.addView(minus, new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44)));

            final TextView value = new TextView(this);
            value.setText(String.valueOf(initial));
            value.setTextSize(16);
            value.setTypeface(null, Typeface.BOLD);
            value.setTextColor(ThemeHelper.getOnSurfaceColor(dialogTheme));
            value.setGravity(Gravity.CENTER);
            row.addView(value, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(44)));

            Button plus = new Button(this);
            plus.setText("+");
            plus.setTextSize(18);
            plus.setMinWidth(0);
            plus.setMinHeight(0);
            plus.setPadding(0, 0, 0, 0);
            styleStepperButton(plus, accent);
            row.addView(plus, new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44)));

            minus.setOnClickListener(v -> {
                int current = parseCount(value.getText().toString(), global);
                value.setText(String.valueOf(Math.max(HEAPS_MIN, current - 1)));
            });
            plus.setOnClickListener(v -> {
                int current = parseCount(value.getText().toString(), global);
                value.setText(String.valueOf(Math.min(HEAPS_MAX, current + 1)));
            });

            rowDances.add(dance);
            rowValues.add(value);
            rows.addView(row);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(rows);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(260)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(root)
                .setNegativeButton(Translations.getCancel(lang), null)
                .setPositiveButton(Translations.getConfirm(lang), (d, w) -> {
                    for (int i = 0; i < rowDances.size(); i++) {
                        settings.setDanceHeapCount(rowDances.get(i),
                                parseCount(rowValues.get(i).getText().toString(), global));
                    }
                    updateValues();
                })
                .create();
        dialog.show();
        ThemeHelper.styleDialog(dialog, dialogTheme, settings.getAccentColorIndex());
    }

    private int parseCount(String text, int fallback) {
        try {
            return clamp(Integer.parseInt(text.trim()), HEAPS_MIN, HEAPS_MAX);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void startInlineEdit(TextView tv, int currentValue, int min, int max, int step,
                                 java.util.function.IntConsumer onValue) {
        ViewGroup parent = (ViewGroup) tv.getParent();
        int index = parent.indexOfChild(tv);

        EditText edit = new EditText(this);
        edit.setInputType(InputType.TYPE_CLASS_NUMBER);
        edit.setText(String.valueOf(currentValue));
        edit.setSelectAllOnFocus(true);
        edit.setSingleLine(true);
        edit.setGravity(tv.getGravity());
        edit.setTextSize(TypedValue.COMPLEX_UNIT_PX, tv.getTextSize());
        edit.setTextColor(tv.getCurrentTextColor());
        edit.setImeOptions(EditorInfo.IME_ACTION_DONE);
        edit.setLayoutParams(tv.getLayoutParams());

        parent.addView(edit, index);
        parent.removeView(tv);

        edit.requestFocus();
        edit.post(() -> {
            edit.selectAll();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(edit, InputMethodManager.SHOW_IMPLICIT);
        });

        edit.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                commitInlineEdit(parent, edit, index, tv, min, max, step, onValue);
                return true;
            }
            return false;
        });
        edit.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) commitInlineEdit(parent, edit, index, tv, min, max, step, onValue);
        });
    }

    private void commitInlineEdit(ViewGroup parent, EditText edit, int index, TextView tv,
                                  int min, int max, int step, java.util.function.IntConsumer onValue) {
        edit.setOnEditorActionListener(null);
        edit.setOnFocusChangeListener(null);

        String text = edit.getText().toString().trim();
        if (!text.isEmpty()) {
            try {
                int value = Integer.parseInt(text);
                if (step > 1) {
                    value = Math.round((float) value / step) * step;
                }
                onValue.accept(clamp(value, min, max));
            } catch (NumberFormatException ignored) {
            }
        }

        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(edit.getWindowToken(), 0);

        parent.removeView(edit);
        parent.addView(tv, index);
        updateValues();
    }

    public static void goToMain(android.app.Activity activity) {
        Intent intent = new Intent(activity, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.finish();
    }
}
