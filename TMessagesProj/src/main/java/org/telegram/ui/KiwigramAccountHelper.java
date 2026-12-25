package org.telegram.ui;

import android.content.Context;
import android.widget.Toast;

import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

/**
 * Shared helper for adding up to 25 accounts in Kiwigram, showing a clear warning
 * whenever the user already has 3 or more active accounts.
 */
public final class KiwigramAccountHelper {

    private KiwigramAccountHelper() {}

    public static void requestAddAccount(BaseFragment fragment) {
        if (fragment == null) return;
        Context ctx = fragment.getParentActivity();
        if (ctx == null) ctx = fragment.getContext();
        if (ctx == null) return;

        Integer availableAccount = null;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) {
                availableAccount = a;
                break;
            }
        }
        if (availableAccount == null) {
            Toast.makeText(ctx, "Достигнут лимит в " + UserConfig.MAX_ACCOUNT_COUNT + " аккаунтов", Toast.LENGTH_SHORT).show();
            return;
        }

        final int targetSlot = availableAccount;
        int activeCount = UserConfig.getActivatedAccountsCount();
        if (activeCount >= 3) {
            AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
            builder.setTitle("Внимание");
            builder.setMessage("Внимание, при добавлении 3+ аккаунтов Kiwigram может лагать или вылетать на слабых устройствах, делайте всё на свой страх и риск!");
            builder.setPositiveButton("Добавить аккаунт", (dialog, which) -> {
                fragment.presentFragment(new LoginActivity(targetSlot));
            });
            builder.setNegativeButton("Отмена", null);
            fragment.showDialog(builder.create());
        } else {
            fragment.presentFragment(new LoginActivity(targetSlot));
        }
    }
}
