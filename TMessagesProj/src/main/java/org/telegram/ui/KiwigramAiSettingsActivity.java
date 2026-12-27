package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramAiCommand;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Settings screen for Kiwigram's custom AI Command (trigger, provider, API key, model, prompt, auto-send)
 * and Whisper voice/round-video transcription.
 */
public class KiwigramAiSettingsActivity extends BaseFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_TRIGGER = 2;
    private static final int ID_PROVIDER = 3;
    private static final int ID_API_KEY = 4;
    private static final int ID_MODEL = 5;
    private static final int ID_BASE_URL = 6;
    private static final int ID_SYSTEM_PROMPT = 7;
    private static final int ID_AUTO_SEND = 8;
    private static final int ID_TEST_PING = 9;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("ИИ-команда");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Вызов ИИ в любом чате"));
        items.add(UItem.asCheck(ID_ENABLED, "Включить ИИ-команду").setChecked(KiwigramAiCommand.isEnabled()));
        items.add(UItem.asButton(ID_TRIGGER, "Команда вызова", KiwigramAiCommand.getTrigger()));
        items.add(UItem.asCheck(ID_AUTO_SEND, "Сразу отправлять ответ в чат").setChecked(KiwigramAiCommand.isAutoSend()));
        items.add(UItem.asShadow("Напишите в любом чате: «" + KiwigramAiCommand.getTrigger()
                + " ваш вопрос» и нажмите Отправить. Если «Сразу отправлять» выключено, сначала откроется окно с ответом и кнопками отправки/копирования."));

        items.add(UItem.asHeader("Подключение и API-ключ"));
        items.add(UItem.asButton(ID_PROVIDER, "Провайдер", KiwigramAiCommand.PROVIDER_NAMES[KiwigramAiCommand.getProvider()]));
        items.add(UItem.asButton(ID_API_KEY, "API-ключ", KiwigramAiCommand.getMaskedApiKey()));
        items.add(UItem.asButton(ID_MODEL, "Модель", KiwigramAiCommand.getModel()));
        items.add(UItem.asButton(ID_BASE_URL, "URL эндпоинта", KiwigramAiCommand.getBaseUrl()));
        items.add(UItem.asButton(ID_SYSTEM_PROMPT, "Системный промпт",
                KiwigramAiCommand.getSystemPrompt().isEmpty() ? "Не задан" : "Задан"));
        items.add(UItem.asButton(ID_TEST_PING, "Проверить подключение ИИ"));
        items.add(UItem.asShadow("API-ключ хранится только локально на вашем устройстве. Ключи Groq (бесплатный) и OpenAI также включают расшифровку голосовых и кружков без Premium!"));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        if (ctx == null) return;
        switch (item.id) {
            case ID_ENABLED:
                KiwigramAiCommand.setEnabled(!KiwigramAiCommand.isEnabled());
                refresh();
                break;
            case ID_AUTO_SEND:
                KiwigramAiCommand.setAutoSend(!KiwigramAiCommand.isAutoSend());
                refresh();
                break;
            case ID_TRIGGER:
                showTextDialog("Команда вызова", KiwigramAiCommand.getTrigger(), ".ai  или  /gpt  или  !ии", false, val -> {
                    KiwigramAiCommand.setTrigger(val);
                    refresh();
                });
                break;
            case ID_PROVIDER:
                new AlertDialog.Builder(ctx)
                        .setTitle("Выберите провайдера ИИ")
                        .setItems(KiwigramAiCommand.PROVIDER_NAMES, (d, which) -> {
                            KiwigramAiCommand.setProvider(which);
                            refresh();
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
                break;
            case ID_API_KEY:
                showTextDialog("API-ключ", KiwigramAiCommand.getApiKey(), "Вставьте sk-... или gsk_...", true, val -> {
                    KiwigramAiCommand.setApiKey(val);
                    refresh();
                });
                break;
            case ID_MODEL:
                showTextDialog("Модель ИИ", KiwigramAiCommand.getModel(), "gpt-4o-mini / llama-3.3-70b-versatile", false, val -> {
                    KiwigramAiCommand.setModel(val);
                    refresh();
                });
                break;
            case ID_BASE_URL:
                showTextDialog("Базовый URL (OpenAI-совместимый)", KiwigramAiCommand.getBaseUrl(), "https://api.openai.com/v1", false, val -> {
                    KiwigramAiCommand.setBaseUrl(val);
                    refresh();
                });
                break;
            case ID_SYSTEM_PROMPT:
                showTextDialog("Системный промпт", KiwigramAiCommand.getSystemPrompt(), "Инструкция для ИИ...", false, val -> {
                    KiwigramAiCommand.setSystemPrompt(val);
                    refresh();
                });
                break;
            case ID_TEST_PING:
                Toast.makeText(ctx, "Проверяю подключение к ИИ...", Toast.LENGTH_SHORT).show();
                KiwigramAiCommand.askAsync("Ответь одним словом: Работает!", (answer, error) -> {
                    if (getParentActivity() == null) return;
                    new AlertDialog.Builder(getParentActivity())
                            .setTitle(error == null ? "ИИ подключён ✅" : "Ошибка подключения")
                            .setMessage(error == null ? ("Ответ модели (" + KiwigramAiCommand.getModel() + "):\n\n" + answer) : error)
                            .setPositiveButton("ОК", null)
                            .show();
                });
                break;
        }
    }

    private interface StrCb {
        void onSave(String val);
    }

    private void showTextDialog(String title, String initial, String hint, boolean isSecret, StrCb cb) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));

        EditText et = new EditText(ctx);
        et.setText(initial == null ? "" : initial);
        et.setHint(hint);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        if (isSecret) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(title);
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> cb.onSave(et.getText() != null ? et.getText().toString() : ""));
        if (isSecret) {
            b.setNeutralButton("Очистить", (d, w) -> cb.onSave(""));
        }
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }
}
