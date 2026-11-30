package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MintgramBadges;
import org.telegram.messenger.MintgramConfig;
import org.telegram.messenger.MintgramPlugins;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MintgramSettingsActivity extends BaseFragment {

    private static final int REQUEST_PICK_PLUGIN = 4912;
    private static final int REQUEST_PICK_RPC_ICON = 4913;
    private static final int REQUEST_PICK_ICON_PACK = 4914;

    private RecyclerListView listView;
    private ListAdapter listAdapter;

    private int rowCount;
    private int ghostHeaderRow;
    private int ghostMasterRow;
    private int ghostReadRow;
    private int ghostTypingRow;
    private int ghostOnlineRow;
    private int ghostStoriesRow;
    private int ghostDividerRow;

    private int messagesHeaderRow;
    private int saveDeletedRow;
    private int saveEditedRow;
    private int messagesDividerRow;

    private int customHeaderRow;
    private int hidePhoneRow;
    private int hideStoriesRow;
    private int showSecondsRow;
    private int squareAvatarsRow;
    private int confirmStickersRow;
    private int disableCameraRow;
    private int hideKeyboardRow;
    private int disableNextChannelRow;
    private int doubleTapReplyRow;
    private int showIdRow;
    private int confirmCallsRow;
    private int disableProximityRow;
    private int disableArchiveSwipeRow;
    private int keepScreenOnRow;
    private int hideCameraFabRow;
    private int hidePremiumPromoRow;
    private int disableVideoAutoPlayRow;
    private int disableGifAutoPlayRow;
    private int disableBlurRow;
    private int disableVibrationRow;
    private int hideSponsoredRow;
    private int useSystemFontRow;
    private int disableSwipeBackRow;
    private int force24hTimeRow;
    private int showDcRow;
    private int hideTypingInDialogsRow;
    private int hideGiftButtonRow;
    private int hideChannelShareRow;
    private int confirmLinksRow;
    private int bubbleRadiusRow;
    private int customDividerRow;

    private int badgesHeaderRow;
    private int customAppTitleRow;
    private int profileBannerRow;
    private int shareMintgramRow;
    private int mintgramStatsRow;
    private int panicLockRow;
    private int refreshBadgesRow;
    private int autoCheckUpdatesRow;
    private int checkUpdatesRow;
    private int badgesDividerRow;

    private int richPresenceHeaderRow;
    private int richPresenceEnabledRow;
    private int richPresenceMusicRow;
    private int richPresenceSyncBioRow;
    private int richPresenceCustomRow;
    private int richPresenceDescRow;
    private int richPresenceIconRow;
    private int richPresenceDividerRow;

    private int atmosphereHeaderRow;
    private int atmosphereEffectRow;
    private int atmosphereLightingRow;
    private int atmosphereLightingStrengthRow;
    private int atmosphereLightingHexRow;
    private int atmosphereIntensityRow;
    private int atmosphereAutoWeatherRow;
    private int atmosphereWeatherInfoRow;
    private int atmosphereDividerRow;

    private int m3eHeaderRow;
    private int mintThemeLightRow;
    private int mintThemeDarkRow;
    private int expressiveAnimationsRow;
    private int deletedAlphaRow;
    private int deletedDimRow;
    private int deletedEmojiRow;
    private int editedEmojiRow;
    private int syncGroupRow;
    private int autoSyncRow;
    private int syncNowRow;
    private int chatCommandsRow;
    private int modulesRow;
    private int shizukuPermRow;
    private int m3eDividerRow;

    private int pluginsHeaderRow;
    private int pluginsSystemEnabledRow;
    private int iconPackSelectRow;
    private int iconPackImportRow;
    private int importPluginRow;
    private int pluginLogsRow;
    private int pluginsStartRow;
    private int pluginsEndRow;

    private static final int REQUEST_PICK_BANNER = 7913;
    private List<MintgramPlugins.PluginInfo> plugins = new ArrayList<>();

    @Override
    public boolean onFragmentCreate() {
        MintgramConfig.ensureLoaded();
        updateRows();
        return super.onFragmentCreate();
    }

    private void updateRows() {
        rowCount = 0;
        plugins = MintgramPlugins.getPlugins();

        ghostHeaderRow = rowCount++;
        ghostMasterRow = rowCount++;
        ghostReadRow = rowCount++;
        ghostTypingRow = rowCount++;
        ghostOnlineRow = rowCount++;
        ghostStoriesRow = rowCount++;
        ghostDividerRow = rowCount++;

        messagesHeaderRow = rowCount++;
        saveDeletedRow = rowCount++;
        saveEditedRow = rowCount++;
        messagesDividerRow = rowCount++;

        customHeaderRow = rowCount++;
        hidePhoneRow = rowCount++;
        hideStoriesRow = rowCount++;
        showSecondsRow = rowCount++;
        squareAvatarsRow = rowCount++;
        confirmStickersRow = rowCount++;
        disableCameraRow = rowCount++;
        hideKeyboardRow = rowCount++;
        disableNextChannelRow = rowCount++;
        doubleTapReplyRow = rowCount++;
        showIdRow = rowCount++;
        confirmCallsRow = rowCount++;
        disableProximityRow = rowCount++;
        disableArchiveSwipeRow = rowCount++;
        keepScreenOnRow = rowCount++;
        hideCameraFabRow = rowCount++;
        hidePremiumPromoRow = rowCount++;
        disableVideoAutoPlayRow = rowCount++;
        disableGifAutoPlayRow = rowCount++;
        disableBlurRow = rowCount++;
        disableVibrationRow = rowCount++;
        hideSponsoredRow = rowCount++;
        useSystemFontRow = rowCount++;
        disableSwipeBackRow = rowCount++;
        force24hTimeRow = rowCount++;
        showDcRow = rowCount++;
        hideTypingInDialogsRow = rowCount++;
        hideGiftButtonRow = rowCount++;
        hideChannelShareRow = rowCount++;
        confirmLinksRow = rowCount++;
        bubbleRadiusRow = rowCount++;
        customDividerRow = rowCount++;

        badgesHeaderRow = rowCount++;
        customAppTitleRow = rowCount++;
        profileBannerRow = rowCount++;
        shareMintgramRow = rowCount++;
        mintgramStatsRow = rowCount++;
        panicLockRow = rowCount++;
        refreshBadgesRow = rowCount++;
        autoCheckUpdatesRow = rowCount++;
        checkUpdatesRow = rowCount++;
        badgesDividerRow = rowCount++;

        richPresenceHeaderRow = rowCount++;
        richPresenceEnabledRow = rowCount++;
        richPresenceMusicRow = rowCount++;
        richPresenceSyncBioRow = rowCount++;
        richPresenceCustomRow = rowCount++;
        richPresenceDescRow = rowCount++;
        richPresenceIconRow = rowCount++;
        richPresenceDividerRow = rowCount++;

        atmosphereHeaderRow = rowCount++;
        atmosphereEffectRow = rowCount++;
        atmosphereLightingRow = rowCount++;
        atmosphereLightingStrengthRow = rowCount++;
        atmosphereLightingHexRow = rowCount++;
        atmosphereIntensityRow = rowCount++;
        atmosphereAutoWeatherRow = rowCount++;
        atmosphereWeatherInfoRow = rowCount++;
        atmosphereDividerRow = rowCount++;

        m3eHeaderRow = rowCount++;
        mintThemeLightRow = rowCount++;
        mintThemeDarkRow = rowCount++;
        expressiveAnimationsRow = rowCount++;
        deletedAlphaRow = rowCount++;
        deletedDimRow = rowCount++;
        deletedEmojiRow = rowCount++;
        editedEmojiRow = rowCount++;
        syncGroupRow = rowCount++;
        autoSyncRow = rowCount++;
        syncNowRow = rowCount++;
        chatCommandsRow = rowCount++;
        modulesRow = rowCount++;
        shizukuPermRow = rowCount++;
        m3eDividerRow = rowCount++;

        pluginsHeaderRow = rowCount++;
        pluginsSystemEnabledRow = rowCount++;
        iconPackSelectRow = rowCount++;
        iconPackImportRow = rowCount++;
        importPluginRow = rowCount++;
        pluginLogsRow = rowCount++;
        pluginsStartRow = rowCount;
        rowCount += plugins.size();
        pluginsEndRow = rowCount;
    }

    private void showTextInputDialog(String title, String initial, org.telegram.messenger.Utilities.Callback<String> onSave) {
        android.app.Activity act = getParentActivity();
        if (act == null) return;
        android.widget.EditText et = new android.widget.EditText(act);
        et.setText(initial == null ? "" : initial);
        et.setSingleLine(true);
        et.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(12));
        new AlertDialog.Builder(act)
                .setTitle(title)
                .setView(et)
                .setPositiveButton("Сохранить", (d, w) -> {
                    if (onSave != null) onSave.run(et.getText().toString());
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Mintgram Settings");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setSections();
        listView.setAdapter(listAdapter = new ListAdapter(context));
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        listView.setOnItemClickListener((view, position) -> {
            if (position == ghostMasterRow) {
                MintgramConfig.setBool("ghostMode", !MintgramConfig.ghostMode);
                ((TextCheckCell) view).setChecked(MintgramConfig.ghostMode);
            } else if (position == ghostReadRow) {
                MintgramConfig.setBool("ghostDontReadMessages", !MintgramConfig.ghostDontReadMessages);
                ((TextCheckCell) view).setChecked(MintgramConfig.ghostDontReadMessages);
            } else if (position == ghostTypingRow) {
                MintgramConfig.setBool("ghostDontSendTyping", !MintgramConfig.ghostDontSendTyping);
                ((TextCheckCell) view).setChecked(MintgramConfig.ghostDontSendTyping);
            } else if (position == ghostOnlineRow) {
                MintgramConfig.setBool("ghostDontSendOnline", !MintgramConfig.ghostDontSendOnline);
                ((TextCheckCell) view).setChecked(MintgramConfig.ghostDontSendOnline);
            } else if (position == ghostStoriesRow) {
                MintgramConfig.setBool("ghostDontReadStories", !MintgramConfig.ghostDontReadStories);
                ((TextCheckCell) view).setChecked(MintgramConfig.ghostDontReadStories);
            } else if (position == saveDeletedRow) {
                MintgramConfig.setBool("saveDeletedMessages", !MintgramConfig.saveDeletedMessages);
                ((TextCheckCell) view).setChecked(MintgramConfig.saveDeletedMessages);
            } else if (position == saveEditedRow) {
                MintgramConfig.setBool("saveEditedMessages", !MintgramConfig.saveEditedMessages);
                ((TextCheckCell) view).setChecked(MintgramConfig.saveEditedMessages);
            } else if (position == hidePhoneRow) {
                MintgramConfig.setBool("hidePhoneNumber", !MintgramConfig.hidePhoneNumber);
                ((TextCheckCell) view).setChecked(MintgramConfig.hidePhoneNumber);
            } else if (position == hideStoriesRow) {
                MintgramConfig.setBool("hideStories", !MintgramConfig.hideStories);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideStories);
            } else if (position == showSecondsRow) {
                MintgramConfig.setBool("showSecondsInTime", !MintgramConfig.showSecondsInTime);
                ((TextCheckCell) view).setChecked(MintgramConfig.showSecondsInTime);
            } else if (position == mintThemeLightRow) {
                if (org.telegram.messenger.MintgramTheme.applyMintTheme(context, false)) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Светлая мятная тема применена").show();
                }
            } else if (position == mintThemeDarkRow) {
                if (org.telegram.messenger.MintgramTheme.applyMintTheme(context, true)) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Тёмная мятная тема применена").show();
                }
            } else if (position == expressiveAnimationsRow) {
                MintgramConfig.setBool("expressiveAnimations", !MintgramConfig.expressiveAnimations);
                ((TextCheckCell) view).setChecked(MintgramConfig.expressiveAnimations);
            } else if (position == deletedAlphaRow) {
                final int[] vals = {25, 40, 55, 75, 90, 100};
                final CharSequence[] labels = {"25% (Сильно прозрачные)", "40%", "55% (По умолчанию)", "75%", "90%", "100% (Без прозрачности)"};
                new AlertDialog.Builder(context)
                        .setTitle("Прозрачность удалённых")
                        .setItems(labels, (d, which) -> {
                            MintgramConfig.setDeletedMessageAlpha(vals[which]);
                            listAdapter.notifyItemChanged(deletedAlphaRow);
                        })
                        .show();
            } else if (position == deletedDimRow) {
                MintgramConfig.setBool("deletedMessageDim", !MintgramConfig.deletedMessageDim);
                ((TextCheckCell) view).setChecked(MintgramConfig.deletedMessageDim);
            } else if (position == deletedEmojiRow) {
                showTextInputDialog("Эмодзи удалённых сообщений", MintgramConfig.deletedMessageEmoji, val -> {
                    MintgramConfig.setString("deletedMessageEmoji", val);
                    listAdapter.notifyItemChanged(deletedEmojiRow);
                });
            } else if (position == editedEmojiRow) {
                showTextInputDialog("Эмодзи изменённых (пусто = по умолчанию)", MintgramConfig.editedMessageEmoji, val -> {
                    MintgramConfig.setString("editedMessageEmoji", val);
                    listAdapter.notifyItemChanged(editedEmojiRow);
                });
            } else if (position == syncGroupRow) {
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Используется официальная группа @mintgram_sync").show();
            } else if (position == autoSyncRow) {
                MintgramConfig.setBool("autoSyncEnabled", !MintgramConfig.autoSyncEnabled);
                ((TextCheckCell) view).setChecked(MintgramConfig.autoSyncEnabled);
            } else if (position == syncNowRow) {
                org.telegram.messenger.MintgramSync.syncNow(() ->
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Синхронизация завершена").show());
            } else if (position == chatCommandsRow) {
                MintgramConfig.setBool("chatCommandsEnabled", !MintgramConfig.chatCommandsEnabled);
                ((TextCheckCell) view).setChecked(MintgramConfig.chatCommandsEnabled);
            } else if (position == modulesRow) {
                org.telegram.messenger.MintgramModules.openModulesDialog(getParentActivity(), this);
            } else if (position == shizukuPermRow) {
                if (org.telegram.messenger.MintgramShizuku.hasPermission()) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Shizuku уже подключён!").show();
                } else if (org.telegram.messenger.MintgramShizuku.isAvailable()) {
                    org.telegram.messenger.MintgramShizuku.requestPermission();
                } else {
                    BulletinFactory.of(this).createErrorBulletin("Shizuku не запущен на устройстве").show();
                }
            } else if (position == squareAvatarsRow) {
                final int[] pcts = {50, 35, 22, 10, 0};
                final CharSequence[] labels = {"50% (Круг)", "35% (Squircle)", "22% (Скруглённый)", "10% (Мягкий квадрат)", "0% (Квадрат)"};
                new AlertDialog.Builder(context)
                        .setTitle("Скругление аватаров")
                        .setItems(labels, (d, which) -> {
                            MintgramConfig.setAvatarRadiusPercent(pcts[which]);
                            listAdapter.notifyItemChanged(squareAvatarsRow);
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Скругление аватаров: " + labels[which]).show();
                        })
                        .show();
            } else if (position == confirmStickersRow) {
                MintgramConfig.setBool("confirmStickers", !MintgramConfig.confirmStickers);
                ((TextCheckCell) view).setChecked(MintgramConfig.confirmStickers);
            } else if (position == disableCameraRow) {
                MintgramConfig.setBool("disableCameraButton", !MintgramConfig.disableCameraButton);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableCameraButton);
            } else if (position == hideKeyboardRow) {
                MintgramConfig.setBool("hideKeyboardOnScroll", !MintgramConfig.hideKeyboardOnScroll);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideKeyboardOnScroll);
            } else if (position == disableNextChannelRow) {
                MintgramConfig.setBool("disableNextChannel", !MintgramConfig.disableNextChannel);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableNextChannel);
            } else if (position == doubleTapReplyRow) {
                MintgramConfig.setBool("doubleTapReply", !MintgramConfig.doubleTapReply);
                ((TextCheckCell) view).setChecked(MintgramConfig.doubleTapReply);
            } else if (position == showIdRow) {
                MintgramConfig.setBool("showIdInProfile", !MintgramConfig.showIdInProfile);
                ((TextCheckCell) view).setChecked(MintgramConfig.showIdInProfile);
            } else if (position == confirmCallsRow) {
                MintgramConfig.setBool("confirmCalls", !MintgramConfig.confirmCalls);
                ((TextCheckCell) view).setChecked(MintgramConfig.confirmCalls);
            } else if (position == disableProximityRow) {
                MintgramConfig.setBool("disableProximitySensor", !MintgramConfig.disableProximitySensor);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableProximitySensor);
            } else if (position == disableArchiveSwipeRow) {
                MintgramConfig.setBool("disableArchiveSwipe", !MintgramConfig.disableArchiveSwipe);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableArchiveSwipe);
            } else if (position == keepScreenOnRow) {
                MintgramConfig.setBool("keepScreenOnInChat", !MintgramConfig.keepScreenOnInChat);
                ((TextCheckCell) view).setChecked(MintgramConfig.keepScreenOnInChat);
            } else if (position == hideCameraFabRow) {
                MintgramConfig.setBool("hideCameraFab", !MintgramConfig.hideCameraFab);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideCameraFab);
            } else if (position == hidePremiumPromoRow) {
                MintgramConfig.setBool("hidePremiumPromo", !MintgramConfig.hidePremiumPromo);
                ((TextCheckCell) view).setChecked(MintgramConfig.hidePremiumPromo);
            } else if (position == disableVideoAutoPlayRow) {
                MintgramConfig.setBool("disableVideoAutoPlay", !MintgramConfig.disableVideoAutoPlay);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableVideoAutoPlay);
            } else if (position == disableGifAutoPlayRow) {
                MintgramConfig.setBool("disableGifAutoPlay", !MintgramConfig.disableGifAutoPlay);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableGifAutoPlay);
            } else if (position == disableBlurRow) {
                MintgramConfig.setBool("disableBlur", !MintgramConfig.disableBlur);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableBlur);
            } else if (position == disableVibrationRow) {
                MintgramConfig.setBool("disableVibration", !MintgramConfig.disableVibration);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableVibration);
            } else if (position == hideSponsoredRow) {
                MintgramConfig.setBool("hideSponsoredMessages", !MintgramConfig.hideSponsoredMessages);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideSponsoredMessages);
            } else if (position == useSystemFontRow) {
                MintgramConfig.setBool("useSystemFont", !MintgramConfig.useSystemFont);
                ((TextCheckCell) view).setChecked(MintgramConfig.useSystemFont);
            } else if (position == disableSwipeBackRow) {
                MintgramConfig.setBool("disableSwipeBack", !MintgramConfig.disableSwipeBack);
                ((TextCheckCell) view).setChecked(MintgramConfig.disableSwipeBack);
            } else if (position == force24hTimeRow) {
                MintgramConfig.setBool("force24hTime", !MintgramConfig.force24hTime);
                ((TextCheckCell) view).setChecked(MintgramConfig.force24hTime);
                org.telegram.messenger.LocaleController.getInstance().recreateFormatters();
            } else if (position == showDcRow) {
                MintgramConfig.setBool("showDcInProfile", !MintgramConfig.showDcInProfile);
                ((TextCheckCell) view).setChecked(MintgramConfig.showDcInProfile);
            } else if (position == hideTypingInDialogsRow) {
                MintgramConfig.setBool("hideTypingInDialogs", !MintgramConfig.hideTypingInDialogs);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideTypingInDialogs);
            } else if (position == hideGiftButtonRow) {
                MintgramConfig.setBool("hideGiftButton", !MintgramConfig.hideGiftButton);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideGiftButton);
            } else if (position == hideChannelShareRow) {
                MintgramConfig.setBool("hideChannelShareButton", !MintgramConfig.hideChannelShareButton);
                ((TextCheckCell) view).setChecked(MintgramConfig.hideChannelShareButton);
            } else if (position == confirmLinksRow) {
                MintgramConfig.setBool("confirmLinks", !MintgramConfig.confirmLinks);
                ((TextCheckCell) view).setChecked(MintgramConfig.confirmLinks);
            } else if (position == bubbleRadiusRow) {
                final int[] radii = {4, 10, 17, 24};
                final CharSequence[] labels = {"4 dp (Острые)", "10 dp (Умеренные)", "17 dp (Стандарт)", "24 dp (Круглые)"};
                new AlertDialog.Builder(context)
                        .setTitle("Скругление пузырьков сообщений")
                        .setItems(labels, (d, which) -> {
                            org.telegram.messenger.SharedConfig.bubbleRadius = radii[which];
                            org.telegram.messenger.MessagesController.getGlobalMainSettings().edit().putInt("bubbleRadius", radii[which]).apply();
                            listAdapter.notifyItemChanged(bubbleRadiusRow);
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Скругление: " + radii[which] + " dp").show();
                        })
                        .show();
            } else if (position == shareMintgramRow) {
                org.telegram.messenger.MintgramFeatures.shareMintgram(getParentActivity());
            } else if (position == profileBannerRow) {
                org.telegram.messenger.MintgramBanners.showBannerPicker(getParentActivity(), getResourceProvider(), this, () -> {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("image/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(Intent.createChooser(intent, "Выберите фото-баннер"), REQUEST_PICK_BANNER);
                }, () -> listAdapter.notifyItemChanged(profileBannerRow));
            } else if (position == customAppTitleRow) {
                android.widget.EditText edit = new android.widget.EditText(context);
                edit.setText(MintgramConfig.getAppTitle());
                edit.setHint("Mintgram");
                edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                int pad = AndroidUtilities.dp(20);
                android.widget.LinearLayout wrap = new android.widget.LinearLayout(context);
                wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                new AlertDialog.Builder(context)
                        .setTitle("Заголовок в списке чатов")
                        .setView(wrap)
                        .setPositiveButton("Сохранить", (d, w) -> {
                            MintgramConfig.setString("customAppTitle", edit.getText().toString().trim());
                            listAdapter.notifyItemChanged(customAppTitleRow);
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            } else if (position == mintgramStatsRow) {
                String statsMsg = "Отправлено сообщений: " + MintgramConfig.sentMessagesCount
                        + "\nЗашифровано (.encrypt): " + MintgramConfig.encryptedMessagesCount
                        + "\nУстановлено плагинов: " + MintgramPlugins.getPlugins().size()
                        + "\nПаков иконок (.icons): " + org.telegram.messenger.MintgramIconPacks.getPacks().size();
                new AlertDialog.Builder(context)
                        .setTitle("Статистика Mintgram")
                        .setMessage(statsMsg)
                        .setPositiveButton("OK", null)
                        .show();
            } else if (position == panicLockRow) {
                if (getParentActivity() != null) {
                    getParentActivity().finishAffinity();
                }
            } else if (position == refreshBadgesRow) {
                MintgramBadges.fetchAsync(() -> {
                    listAdapter.notifyItemChanged(refreshBadgesRow);
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Бейджи обновлены: " + MintgramBadges.getBadgeCount()).show();
                });
            } else if (position == checkUpdatesRow) {
                org.telegram.messenger.MintgramUpdater.checkForUpdates(getParentActivity(), getResourceProvider(), false);
            } else if (position == richPresenceEnabledRow) {
                MintgramConfig.setBool("richPresenceEnabled", !MintgramConfig.richPresenceEnabled);
                ((TextCheckCell) view).setChecked(MintgramConfig.richPresenceEnabled);
            } else if (position == richPresenceMusicRow) {
                MintgramConfig.setBool("richPresenceMusic", !MintgramConfig.richPresenceMusic);
                ((TextCheckCell) view).setChecked(MintgramConfig.richPresenceMusic);
            } else if (position == richPresenceSyncBioRow) {
                MintgramConfig.setBool("richPresenceSyncBio", !MintgramConfig.richPresenceSyncBio);
                ((TextCheckCell) view).setChecked(MintgramConfig.richPresenceSyncBio);
                org.telegram.messenger.MintgramRichPresence.syncBioIfNeeded(currentAccount);
            } else if (position == richPresenceCustomRow) {
                android.widget.EditText edit = new android.widget.EditText(context);
                edit.setText(MintgramConfig.richPresenceCustomText);
                edit.setHint("Например: В Mintgram");
                edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                int pad = AndroidUtilities.dp(20);
                android.widget.LinearLayout wrap = new android.widget.LinearLayout(context);
                wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                new AlertDialog.Builder(context)
                        .setTitle("Кастомный статус Rich Presence")
                        .setView(wrap)
                        .setPositiveButton("Сохранить", (d, w) -> {
                            MintgramConfig.setString("richPresenceCustomText", edit.getText().toString().trim());
                            listAdapter.notifyItemChanged(richPresenceCustomRow);
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            } else if (position == richPresenceDescRow) {
                android.widget.EditText edit = new android.widget.EditText(context);
                edit.setText(MintgramConfig.richPresenceDescription);
                edit.setHint("Например: На связи");
                edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                int pad = AndroidUtilities.dp(20);
                android.widget.LinearLayout wrap = new android.widget.LinearLayout(context);
                wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                new AlertDialog.Builder(context)
                        .setTitle("Описание (Description)")
                        .setView(wrap)
                        .setPositiveButton("Сохранить", (d, w) -> {
                            MintgramConfig.setString("richPresenceDescription", edit.getText().toString().trim());
                            listAdapter.notifyItemChanged(richPresenceDescRow);
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            } else if (position == richPresenceIconRow) {
                CharSequence[] opts = {"Выбрать картинку", "Задать эмодзи / символ", "Сбросить"};
                new AlertDialog.Builder(context)
                        .setTitle("Иконка Rich Presence")
                        .setItems(opts, (d, which) -> {
                            if (which == 0) {
                                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                                intent.setType("image/*");
                                intent.addCategory(Intent.CATEGORY_OPENABLE);
                                startActivityForResult(Intent.createChooser(intent, "Выберите иконку"), REQUEST_PICK_RPC_ICON);
                            } else if (which == 1) {
                                android.widget.EditText edit = new android.widget.EditText(context);
                                edit.setText(MintgramConfig.richPresenceIcon);
                                edit.setHint("Например: ⚡ или 🎮");
                                edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                                int pad = AndroidUtilities.dp(20);
                                android.widget.LinearLayout wrap = new android.widget.LinearLayout(context);
                                wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                                wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                                new AlertDialog.Builder(context)
                                        .setTitle("Эмодзи / символ")
                                        .setView(wrap)
                                        .setPositiveButton("Сохранить", (d2, w2) -> {
                                            MintgramConfig.setString("richPresenceIconPath", "");
                                            MintgramConfig.setString("richPresenceIcon", edit.getText().toString().trim());
                                            listAdapter.notifyItemChanged(richPresenceIconRow);
                                        })
                                        .setNegativeButton("Отмена", null)
                                        .show();
                            } else {
                                MintgramConfig.setString("richPresenceIconPath", "");
                                MintgramConfig.setString("richPresenceIcon", "⚡");
                                listAdapter.notifyItemChanged(richPresenceIconRow);
                            }
                        })
                        .show();
            } else if (position == atmosphereEffectRow) {
                CharSequence[] items = {"Выкл", "Дождь", "Снег", "Листья", "Дым / Туман", "Светлячки", "Звёзды", "Сакура"};
                new AlertDialog.Builder(context)
                        .setTitle("Эффект атмосферы")
                        .setItems(items, (d, which) -> {
                            org.telegram.messenger.MintgramAtmosphere.setAutoWeather(false);
                            org.telegram.messenger.MintgramAtmosphere.setEffect(which);
                            listAdapter.notifyItemChanged(atmosphereEffectRow);
                            listAdapter.notifyItemChanged(atmosphereAutoWeatherRow);
                        })
                        .show();
            } else if (position == atmosphereLightingRow) {
                CharSequence[] items = {"Выкл", "Мятное сияние", "Тёплый закат", "Холодная ночь", "Неон / Киберпанк", "Золотой час", "Северное сияние", "Свой цвет (HEX)"};
                new AlertDialog.Builder(context)
                        .setTitle("Освещение")
                        .setItems(items, (d, which) -> {
                            org.telegram.messenger.MintgramAtmosphere.setLighting(which);
                            listAdapter.notifyItemChanged(atmosphereLightingRow);
                        })
                        .show();
            } else if (position == atmosphereLightingStrengthRow) {
                CharSequence[] items = {"Очень мягкое (25%)", "Комфортное (55%)", "Насыщенное (85%)"};
                float[] vals = {0.25f, 0.55f, 0.85f};
                new AlertDialog.Builder(context)
                        .setTitle("Яркость освещения")
                        .setItems(items, (d, which) -> {
                            org.telegram.messenger.MintgramAtmosphere.setLightingStrength(vals[which]);
                            listAdapter.notifyItemChanged(atmosphereLightingStrengthRow);
                        })
                        .show();
            } else if (position == atmosphereLightingHexRow) {
                android.widget.EditText edit = new android.widget.EditText(context);
                edit.setText(org.telegram.messenger.MintgramAtmosphere.getCustomLightHex());
                edit.setHint("#43E6A0");
                edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                int pad = AndroidUtilities.dp(20);
                android.widget.LinearLayout wrap = new android.widget.LinearLayout(context);
                wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                new AlertDialog.Builder(context)
                        .setTitle("Свой цвет освещения (HEX)")
                        .setView(wrap)
                        .setPositiveButton("Сохранить", (d, w) -> {
                            org.telegram.messenger.MintgramAtmosphere.setCustomLightHex(edit.getText().toString().trim());
                            org.telegram.messenger.MintgramAtmosphere.setLighting(org.telegram.messenger.MintgramAtmosphere.LIGHT_CUSTOM);
                            listAdapter.notifyItemChanged(atmosphereLightingHexRow);
                            listAdapter.notifyItemChanged(atmosphereLightingRow);
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            } else if (position == atmosphereIntensityRow) {
                CharSequence[] items = {"Лёгкая", "Средняя", "Сильная"};
                new AlertDialog.Builder(context)
                        .setTitle("Интенсивность частиц")
                        .setItems(items, (d, which) -> {
                            org.telegram.messenger.MintgramAtmosphere.setIntensity(which);
                            listAdapter.notifyItemChanged(atmosphereIntensityRow);
                        })
                        .show();
            } else if (position == atmosphereAutoWeatherRow) {
                boolean next = !org.telegram.messenger.MintgramAtmosphere.isAutoWeather();
                org.telegram.messenger.MintgramAtmosphere.setAutoWeather(next);
                ((TextCheckCell) view).setChecked(next);
                if (next) {
                    org.telegram.messenger.MintgramAtmosphere.fetchWeatherAsync(() -> {
                        listAdapter.notifyItemChanged(atmosphereEffectRow);
                        listAdapter.notifyItemChanged(atmosphereWeatherInfoRow);
                    });
                }
            } else if (position == atmosphereWeatherInfoRow) {
                org.telegram.messenger.MintgramAtmosphere.fetchWeatherAsync(() -> {
                    listAdapter.notifyItemChanged(atmosphereEffectRow);
                    listAdapter.notifyItemChanged(atmosphereWeatherInfoRow);
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Погода: " + org.telegram.messenger.MintgramAtmosphere.getWeatherSummary()).show();
                });
            } else if (position == pluginsSystemEnabledRow) {
                boolean next = !MintgramConfig.pluginsSystemEnabled;
                MintgramPlugins.setPluginsSystemEnabled(next);
                ((TextCheckCell) view).setChecked(next);
            } else if (position == iconPackSelectRow) {
                java.util.List<org.telegram.messenger.MintgramIconPacks.IconPackInfo> packs = org.telegram.messenger.MintgramIconPacks.getPacks();
                java.util.List<String> labels = new java.util.ArrayList<>();
                java.util.List<String> ids = new java.util.ArrayList<>();
                labels.add("Стандартные (Mintgram)");
                ids.add("");
                for (org.telegram.messenger.MintgramIconPacks.IconPackInfo p : packs) {
                    labels.add(p.name + " (" + p.iconCount + " иконок)");
                    ids.add(p.id);
                }
                new AlertDialog.Builder(context)
                        .setTitle("Пакет иконок (.icons)")
                        .setItems(labels.toArray(new CharSequence[0]), (d, which) -> {
                            org.telegram.messenger.MintgramIconPacks.setActivePack(ids.get(which));
                            listAdapter.notifyItemChanged(iconPackSelectRow);
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Перезапустите клиент для применения иконок").show();
                        })
                        .show();
            } else if (position == iconPackImportRow) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(intent, "Выберите .icons"), REQUEST_PICK_ICON_PACK);
            } else if (position == importPluginRow) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(intent, "Выберите .plugin"), REQUEST_PICK_PLUGIN);
            } else if (position == pluginLogsRow) {
                String logs = MintgramPlugins.getLogs();
                android.app.Dialog fullDialog = new android.app.Dialog(context, android.R.style.Theme_DeviceDefault_NoActionBar);
                android.widget.LinearLayout root = new android.widget.LinearLayout(context);
                root.setOrientation(android.widget.LinearLayout.VERTICAL);
                root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                root.setFitsSystemWindows(true);

                android.widget.LinearLayout topBar = new android.widget.LinearLayout(context);
                topBar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                topBar.setGravity(android.view.Gravity.CENTER_VERTICAL);
                topBar.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
                topBar.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefault));

                android.widget.TextView titleTv = new android.widget.TextView(context);
                titleTv.setText("Логи плагинов");
                titleTv.setTextColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
                titleTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 18);
                titleTv.setTypeface(AndroidUtilities.bold());
                topBar.addView(titleTv, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

                android.widget.TextView logTv = new android.widget.TextView(context);
                logTv.setText(logs);
                logTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                logTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12);
                logTv.setTypeface(android.graphics.Typeface.MONOSPACE);
                logTv.setTextIsSelectable(true);
                logTv.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(16));

                String[] btnLabels = {"Копировать", "Очистить", "Закрыть"};
                for (int bi = 0; bi < btnLabels.length; bi++) {
                    final int idx = bi;
                    android.widget.TextView btn = new android.widget.TextView(context);
                    btn.setText(btnLabels[bi]);
                    btn.setTextColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
                    btn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13);
                    btn.setTypeface(AndroidUtilities.bold());
                    btn.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(10), AndroidUtilities.dp(6));
                    btn.setOnClickListener(bv -> {
                        if (idx == 0) {
                            AndroidUtilities.addToClipboard(logTv.getText().toString());
                            BulletinFactory.of(this).createCopyBulletin("Логи скопированы").show();
                        } else if (idx == 1) {
                            MintgramPlugins.clearLogs();
                            logTv.setText(MintgramPlugins.getLogs());
                        } else {
                            fullDialog.dismiss();
                        }
                    });
                    topBar.addView(btn, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
                }
                root.addView(topBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

                android.widget.ScrollView sv = new android.widget.ScrollView(context);
                sv.addView(logTv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                root.addView(sv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

                fullDialog.setContentView(root);
                if (fullDialog.getWindow() != null) {
                    fullDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT);
                }
                fullDialog.show();
            } else if (position >= pluginsStartRow && position < pluginsEndRow) {
                MintgramPlugins.PluginInfo info = plugins.get(position - pluginsStartRow);
                MintgramPlugins.showPluginSettingsSheet(getParentActivity(), info, getResourceProvider(), () -> {
                    updateRows();
                    listAdapter.notifyDataSetChanged();
                });
            }
        });

        listView.setOnItemLongClickListener((view, position) -> {
            if (position >= pluginsStartRow && position < pluginsEndRow) {
                MintgramPlugins.PluginInfo info = plugins.get(position - pluginsStartRow);
                AlertDialog.Builder b = new AlertDialog.Builder(context);
                b.setTitle(info.name + " v" + info.version);
                b.setMessage("Author: " + info.author + "\n\n" + info.description);
                b.setNegativeButton("Удалить", (d, w) -> {
                    MintgramPlugins.deletePlugin(info);
                    updateRows();
                    listAdapter.notifyDataSetChanged();
                });
                if (info.hasSettings()) {
                    b.setNeutralButton("Настройки", (d, w) -> MintgramPlugins.showPluginSettingsSheet(getParentActivity(), info, getResourceProvider(), () -> listAdapter.notifyItemChanged(position)));
                }
                b.setPositiveButton("OK", null);
                showDialog(b.create());
                return true;
            }
            return false;
        });

        return fragmentView;
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_PICK_BANNER && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            org.telegram.messenger.MintgramBanners.uploadAndSetBanner(getParentActivity(), data.getData(), this, () -> listAdapter.notifyItemChanged(profileBannerRow));
            return;
        }
        if (requestCode == REQUEST_PICK_ICON_PACK && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (InputStream is = getParentActivity().getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        bos.write(buf, 0, n);
                    }
                    String name = uri.getLastPathSegment();
                    if (name == null || !name.toLowerCase().endsWith(".icons")) {
                        name = "pack_" + System.currentTimeMillis() + ".icons";
                    }
                    if (org.telegram.messenger.MintgramIconPacks.importIconPack(name, bos.toByteArray())) {
                        listAdapter.notifyItemChanged(iconPackSelectRow);
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Пакет .icons установлен! Перезапустите клиент").show();
                    } else {
                        BulletinFactory.of(this).createErrorBulletin("Не удалось прочитать .icons").show();
                    }
                }
            } catch (Throwable ignore) {
            }
            return;
        }
        if (requestCode == REQUEST_PICK_RPC_ICON && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (InputStream is = getParentActivity().getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    java.io.File outFile = new java.io.File(org.telegram.messenger.ApplicationLoader.getFilesDirFixed(), "rpc_custom_icon.png");
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                        }
                    }
                    MintgramConfig.setString("richPresenceIconPath", outFile.getAbsolutePath());
                    listAdapter.notifyItemChanged(richPresenceIconRow);
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Иконка обновлена").show();
                }
            } catch (Throwable ignore) {
            }
            return;
        }
        if (requestCode == REQUEST_PICK_PLUGIN && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (InputStream is = getParentActivity().getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        bos.write(buf, 0, n);
                    }
                    String name = uri.getLastPathSegment();
                    if (name == null || !name.endsWith(".plugin")) {
                        name = "imported_" + System.currentTimeMillis() + ".plugin";
                    }
                    if (MintgramPlugins.importPlugin(name, bos.toByteArray())) {
                        updateRows();
                        listAdapter.notifyDataSetChanged();
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Плагин импортирован").show();
                    }
                }
            } catch (Throwable e) {
                BulletinFactory.of(this).createErrorBulletin("Ошибка импорта плагина").show();
            }
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == 1 || type == 2;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ghostHeaderRow || position == messagesHeaderRow || position == customHeaderRow || position == badgesHeaderRow || position == richPresenceHeaderRow || position == atmosphereHeaderRow || position == m3eHeaderRow || position == pluginsHeaderRow) {
                return 0;
            } else if (position == ghostDividerRow || position == messagesDividerRow || position == customDividerRow || position == badgesDividerRow || position == richPresenceDividerRow || position == atmosphereDividerRow || position == m3eDividerRow) {
                return 3;
            } else if (position == autoCheckUpdatesRow) {
                return 4;
            } else if (position == customAppTitleRow || position == squareAvatarsRow || position == bubbleRadiusRow || position == profileBannerRow || position == shareMintgramRow || position == mintgramStatsRow || position == panicLockRow || position == refreshBadgesRow || position == checkUpdatesRow || position == richPresenceCustomRow || position == richPresenceDescRow || position == richPresenceIconRow || position == atmosphereEffectRow || position == atmosphereLightingRow || position == atmosphereLightingStrengthRow || position == atmosphereLightingHexRow || position == atmosphereIntensityRow || position == atmosphereWeatherInfoRow || position == mintThemeLightRow || position == mintThemeDarkRow || position == deletedAlphaRow || position == deletedEmojiRow || position == editedEmojiRow || position == syncGroupRow || position == syncNowRow || position == modulesRow || position == shizukuPermRow || position == iconPackSelectRow || position == iconPackImportRow || position == importPluginRow || position == pluginLogsRow) {
                return 2;
            }
            return 1;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == 0) {
                view = new HeaderCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == 1) {
                view = new TextCheckCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == 2) {
                view = new TextCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == 4) {
                android.widget.LinearLayout box = new android.widget.LinearLayout(context);
                box.setOrientation(android.widget.LinearLayout.VERTICAL);
                box.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                box.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(12), AndroidUtilities.dp(20), AndroidUtilities.dp(8));

                android.widget.LinearLayout header = new android.widget.LinearLayout(context);
                header.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                header.setGravity(android.view.Gravity.CENTER_VERTICAL);

                android.widget.TextView title = new android.widget.TextView(context);
                title.setText("Интервал проверки обновлений");
                title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16);
                title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                header.addView(title, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

                android.widget.TextView pill = new android.widget.TextView(context);
                pill.setTag("pill");
                pill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13);
                pill.setTypeface(AndroidUtilities.bold());
                int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
                pill.setTextColor(accent);
                android.graphics.drawable.GradientDrawable pillBg = new android.graphics.drawable.GradientDrawable();
                pillBg.setCornerRadius(AndroidUtilities.dp(12));
                pillBg.setColor(Theme.multAlpha(accent, 0.14f));
                pill.setBackground(pillBg);
                pill.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(4), AndroidUtilities.dp(10), AndroidUtilities.dp(4));
                header.addView(pill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
                box.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

                final int curMin = Math.max(0, Math.min(120, MintgramConfig.updateCheckIntervalMinutes));
                pill.setText(curMin <= 0 ? "Выкл" : (curMin >= 60 ? (curMin / 60) + " ч " + (curMin % 60 > 0 ? (curMin % 60) + " м" : "") : curMin + " мин").trim());

                final int accentColor = accent;
                View m3Slider = new View(context) {
                    float progress = curMin / 120f;
                    boolean dragging = false;
                    final android.graphics.Paint pActive = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                    final android.graphics.Paint pTrack = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                    final android.graphics.Paint pThumb = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                    final android.graphics.RectF rect = new android.graphics.RectF();

                    {
                        pActive.setColor(accentColor);
                        pTrack.setColor(Theme.multAlpha(accentColor, 0.22f));
                        pThumb.setColor(accentColor);
                    }

                    @Override
                    protected void onDraw(android.graphics.Canvas canvas) {
                        float w = getWidth();
                        float h = getHeight();
                        if (w <= 0 || h <= 0) return;
                        float padX = AndroidUtilities.dp(8);
                        float cy = h * 0.5f;
                        float trackH = AndroidUtilities.dp(16);
                        float halfT = trackH * 0.5f;
                        float usable = Math.max(1f, w - padX * 2f);
                        float thumbX = padX + usable * progress;
                        float gap = AndroidUtilities.dp(6);
                        float thumbW = AndroidUtilities.dp(dragging ? 3 : 4);
                        float thumbH = AndroidUtilities.dp(dragging ? 44 : 40);

                        float activeRight = Math.max(padX, thumbX - thumbW * 0.5f - gap);
                        if (activeRight > padX + AndroidUtilities.dp(4)) {
                            rect.set(padX, cy - halfT, activeRight, cy + halfT);
                            canvas.drawRoundRect(rect, halfT, halfT, pActive);
                        }

                        float inactiveLeft = Math.min(w - padX, thumbX + thumbW * 0.5f + gap);
                        if (w - padX - inactiveLeft > AndroidUtilities.dp(4)) {
                            rect.set(inactiveLeft, cy - halfT, w - padX, cy + halfT);
                            canvas.drawRoundRect(rect, halfT, halfT, pTrack);
                        }

                        if (progress < 0.96f) {
                            canvas.drawCircle(w - padX - halfT, cy, AndroidUtilities.dp(2.2f), pActive);
                        }

                        rect.set(thumbX - thumbW * 0.5f, cy - thumbH * 0.5f, thumbX + thumbW * 0.5f, cy + thumbH * 0.5f);
                        canvas.drawRoundRect(rect, thumbW * 0.5f, thumbW * 0.5f, pThumb);
                    }

                    @Override
                    public boolean onTouchEvent(android.view.MotionEvent e) {
                        float padX = AndroidUtilities.dp(8);
                        float usable = Math.max(1f, getWidth() - padX * 2f);
                        int action = e.getActionMasked();
                        if (action == android.view.MotionEvent.ACTION_DOWN) {
                            dragging = true;
                            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                            progress = Math.max(0f, Math.min(1f, (e.getX() - padX) / usable));
                            int mins = Math.round(progress * 120f);
                            pill.setText(mins <= 0 ? "Выкл" : (mins >= 60 ? (mins / 60) + " ч " + (mins % 60 > 0 ? (mins % 60) + " м" : "") : mins + " мин").trim());
                            invalidate();
                            return true;
                        } else if (action == android.view.MotionEvent.ACTION_MOVE && dragging) {
                            float next = Math.max(0f, Math.min(1f, (e.getX() - padX) / usable));
                            int prevMins = Math.round(progress * 120f);
                            progress = next;
                            int mins = Math.round(progress * 120f);
                            if (mins != prevMins) {
                                AndroidUtilities.vibrateCursor(this);
                            }
                            pill.setText(mins <= 0 ? "Выкл" : (mins >= 60 ? (mins / 60) + " ч " + (mins % 60 > 0 ? (mins % 60) + " м" : "") : mins + " мин").trim());
                            invalidate();
                            return true;
                        } else if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                            if (dragging) {
                                dragging = false;
                                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                                int mins = Math.round(progress * 120f);
                                MintgramConfig.setUpdateIntervalMinutes(mins);
                                invalidate();
                            }
                            return true;
                        }
                        return super.onTouchEvent(e);
                    }
                };
                box.addView(m3Slider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 6, 0, 0));
                view = box;
            } else {
                view = new ShadowSectionCell(context);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == 0) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == ghostHeaderRow) cell.setText("Режим призрака");
                else if (position == messagesHeaderRow) cell.setText("Сообщения");
                else if (position == customHeaderRow) cell.setText("Кастомизация");
                else if (position == badgesHeaderRow) cell.setText("Бейджи Mintgram");
                else if (position == richPresenceHeaderRow) cell.setText("Rich Presence");
                else if (position == atmosphereHeaderRow) cell.setText("Атмосфера и погода");
                else if (position == m3eHeaderRow) cell.setText("Мята, M3E, Синхронизация и Команды");
                else if (position == pluginsHeaderRow) cell.setText("Плагины (exteraGram .plugin)");
            } else if (type == 1) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == ghostMasterRow) cell.setTextAndCheck("Режим призрака", MintgramConfig.ghostMode, true);
                else if (position == ghostReadRow) cell.setTextAndCheck("Не отправлять «прочитано»", MintgramConfig.ghostDontReadMessages, true);
                else if (position == ghostTypingRow) cell.setTextAndCheck("Скрывать «печатает...»", MintgramConfig.ghostDontSendTyping, true);
                else if (position == ghostOnlineRow) cell.setTextAndCheck("Всегда оффлайн", MintgramConfig.ghostDontSendOnline, true);
                else if (position == ghostStoriesRow) cell.setTextAndCheck("Не отмечать просмотр историй", MintgramConfig.ghostDontReadStories, false);
                else if (position == saveDeletedRow) cell.setTextAndCheck("Сохранять удалённые сообщения", MintgramConfig.saveDeletedMessages, true);
                else if (position == saveEditedRow) cell.setTextAndCheck("Сохранять историю изменений", MintgramConfig.saveEditedMessages, false);
                else if (position == hidePhoneRow) cell.setTextAndCheck("Скрыть номер телефона", MintgramConfig.hidePhoneNumber, true);
                else if (position == hideStoriesRow) cell.setTextAndCheck("Скрыть истории", MintgramConfig.hideStories, true);
                else if (position == showSecondsRow) cell.setTextAndCheck("Секунды во времени сообщений", MintgramConfig.showSecondsInTime, true);
                else if (position == confirmStickersRow) cell.setTextAndCheck("Подтверждать отправку стикеров", MintgramConfig.confirmStickers, true);
                else if (position == disableCameraRow) cell.setTextAndCheck("Скрыть кнопку камеры", MintgramConfig.disableCameraButton, true);
                else if (position == hideKeyboardRow) cell.setTextAndCheck("Скрывать клавиатуру при скролле", MintgramConfig.hideKeyboardOnScroll, true);
                else if (position == disableNextChannelRow) cell.setTextAndCheck("Откл. свайп к след. каналу", MintgramConfig.disableNextChannel, true);
                else if (position == doubleTapReplyRow) cell.setTextAndCheck("Двойной тап — ответить", MintgramConfig.doubleTapReply, true);
                else if (position == showIdRow) cell.setTextAndCheck("Показывать ID в профиле", MintgramConfig.showIdInProfile, true);
                else if (position == confirmCallsRow) cell.setTextAndCheck("Подтверждать звонки", MintgramConfig.confirmCalls, true);
                else if (position == disableProximityRow) cell.setTextAndCheck("Откл. датчик приближения (голосовые)", MintgramConfig.disableProximitySensor, true);
                else if (position == disableArchiveSwipeRow) cell.setTextAndCheck("Откл. свайп чата в архив", MintgramConfig.disableArchiveSwipe, true);
                else if (position == keepScreenOnRow) cell.setTextAndCheck("Не гасить экран в чатах", MintgramConfig.keepScreenOnInChat, true);
                else if (position == hideCameraFabRow) cell.setTextAndCheck("Скрыть кнопку камеры на главном", MintgramConfig.hideCameraFab, true);
                else if (position == hidePremiumPromoRow) cell.setTextAndCheck("Скрыть рекламу Telegram Premium", MintgramConfig.hidePremiumPromo, true);
                else if (position == disableVideoAutoPlayRow) cell.setTextAndCheck("Откл. автовоспроизведение видео", MintgramConfig.disableVideoAutoPlay, true);
                else if (position == disableGifAutoPlayRow) cell.setTextAndCheck("Откл. автовоспроизведение GIF", MintgramConfig.disableGifAutoPlay, true);
                else if (position == disableBlurRow) cell.setTextAndCheck("Откл. размытие (Blur)", MintgramConfig.disableBlur, true);
                else if (position == disableVibrationRow) cell.setTextAndCheck("Откл. виброотдачу в клиенте", MintgramConfig.disableVibration, true);
                else if (position == hideSponsoredRow) cell.setTextAndCheck("Скрыть рекламные посты в каналах", MintgramConfig.hideSponsoredMessages, true);
                else if (position == useSystemFontRow) cell.setTextAndCheck("Системный шрифт", MintgramConfig.useSystemFont, true);
                else if (position == disableSwipeBackRow) cell.setTextAndCheck("Откл. свайп назад в чатах", MintgramConfig.disableSwipeBack, true);
                else if (position == force24hTimeRow) cell.setTextAndCheck("24-часовой формат времени", MintgramConfig.force24hTime, true);
                else if (position == showDcRow) cell.setTextAndCheck("Показывать DC в профиле", MintgramConfig.showDcInProfile, true);
                else if (position == hideTypingInDialogsRow) cell.setTextAndCheck("Скрыть «печатает...» в списке чатов", MintgramConfig.hideTypingInDialogs, true);
                else if (position == hideGiftButtonRow) cell.setTextAndCheck("Скрыть кнопку подарков в чате", MintgramConfig.hideGiftButton, true);
                else if (position == hideChannelShareRow) cell.setTextAndCheck("Скрыть кнопку «Поделиться» в каналах", MintgramConfig.hideChannelShareButton, true);
                else if (position == confirmLinksRow) cell.setTextAndCheck("Подтверждать открытие ссылок", MintgramConfig.confirmLinks, true);
                else if (position == richPresenceEnabledRow) cell.setTextAndCheck("Показывать Rich Presence в профиле", MintgramConfig.richPresenceEnabled, true);
                else if (position == expressiveAnimationsRow) cell.setTextAndCheck("Expressive-анимации M3E", MintgramConfig.expressiveAnimations, true);
                else if (position == deletedDimRow) cell.setTextAndCheck("Затемнять удалённые сообщения", MintgramConfig.deletedMessageDim, true);
                else if (position == autoSyncRow) cell.setTextAndCheck("Автосинхронизация в группу", MintgramConfig.autoSyncEnabled, true);
                else if (position == chatCommandsRow) cell.setTextAndCheck("Команды в чате (.ping, .info, .adb)", MintgramConfig.chatCommandsEnabled, true);
                else if (position == richPresenceMusicRow) cell.setTextAndCheck("Отслеживать музыку", MintgramConfig.richPresenceMusic, true);
                else if (position == richPresenceSyncBioRow) cell.setTextAndCheck("Транслировать трек в «О себе» (Bio)", MintgramConfig.richPresenceSyncBio, true);
                else if (position == atmosphereAutoWeatherRow) cell.setTextAndCheck("Атмосфера по погоде (Авто)", org.telegram.messenger.MintgramAtmosphere.isAutoWeather(), true);
                else if (position == pluginsSystemEnabledRow) cell.setTextAndCheck("Система плагинов", MintgramConfig.pluginsSystemEnabled, true);
                else if (position >= pluginsStartRow && position < pluginsEndRow) {
                    MintgramPlugins.PluginInfo info = plugins.get(position - pluginsStartRow);
                    String sub = info.description == null ? "" : info.description;
                    if (info.hasSettings()) {
                        sub = sub.isEmpty() ? "Нажмите для настроек" : sub + " • Есть настройки";
                    }
                    cell.setTextAndValueAndCheck(info.name + " v" + info.version, sub, info.enabled, true, position < pluginsEndRow - 1);
                }
            } else if (type == 2) {
                TextCell cell = (TextCell) holder.itemView;
                if (position == customAppTitleRow) {
                    cell.setTextAndValueAndIcon("Заголовок списка чатов", MintgramConfig.getAppTitle(), R.drawable.msg_edit, true);
                } else if (position == mintThemeLightRow) {
                    cell.setTextAndIcon("Применить Светлую Мятную тему", R.drawable.msg_theme, true);
                } else if (position == mintThemeDarkRow) {
                    cell.setTextAndIcon("Применить Тёмную Мятную тему", R.drawable.msg_theme, true);
                } else if (position == deletedAlphaRow) {
                    cell.setTextAndValueAndIcon("Прозрачность удалённых сообщений", MintgramConfig.deletedMessageAlpha + "%", R.drawable.msg_delete, true);
                } else if (position == deletedEmojiRow) {
                    cell.setTextAndValueAndIcon("Эмодзи удалённых сообщений", MintgramConfig.deletedMessageEmoji, R.drawable.msg_emoji_recent, true);
                } else if (position == editedEmojiRow) {
                    String ev = android.text.TextUtils.isEmpty(MintgramConfig.editedMessageEmoji) ? "По умолчанию" : MintgramConfig.editedMessageEmoji;
                    cell.setTextAndValueAndIcon("Эмодзи изменённых сообщений", ev, R.drawable.msg_edit, true);
                } else if (position == syncGroupRow) {
                    cell.setTextAndValueAndIcon("Группа синхронизации", "@mintgram_sync", R.drawable.msg_groups, true);
                } else if (position == syncNowRow) {
                    cell.setTextAndIcon("Синхронизировать данные сейчас", R.drawable.msg_download, true);
                } else if (position == modulesRow) {
                    cell.setTextAndIcon("Модули Mintgram (Linux, Shizuku и др.)", R.drawable.msg_download, true);
                } else if (position == shizukuPermRow) {
                    String st = org.telegram.messenger.MintgramShizuku.hasPermission() ? "Подключён" : (org.telegram.messenger.MintgramShizuku.isAvailable() ? "Выдать права" : "Не запущен");
                    cell.setTextAndValueAndIcon("Shizuku (ADB / Shell)", st, R.drawable.msg_settings_old, false);
                } else if (position == squareAvatarsRow) {
                    cell.setTextAndValueAndIcon("Скругление аватаров", MintgramConfig.avatarRadiusPercent + "%", R.drawable.msg_theme, true);
                } else if (position == bubbleRadiusRow) {
                    cell.setTextAndValueAndIcon("Скругление пузырьков", org.telegram.messenger.SharedConfig.bubbleRadius + " dp", R.drawable.msg_theme, false);
                } else if (position == profileBannerRow) {
                    boolean hasBanner = !android.text.TextUtils.isEmpty(org.telegram.messenger.MintgramBanners.getMyLocalBannerPath()) || !android.text.TextUtils.isEmpty(org.telegram.messenger.MintgramBanners.getMyBannerUrl());
                    cell.setTextAndValueAndIcon("Фото-баннер профиля", hasBanner ? "Выбрано" : "Не выбрано", R.drawable.msg_theme, true);
                } else if (position == shareMintgramRow) {
                    cell.setTextAndIcon("Поделиться Mintgram", R.drawable.msg_share, true);
                } else if (position == mintgramStatsRow) {
                    cell.setTextAndValueAndIcon("Статистика Mintgram", MintgramConfig.sentMessagesCount + " соо", R.drawable.msg_stats, true);
                } else if (position == panicLockRow) {
                    cell.setTextAndIcon("Экстренно закрыть клиент", R.drawable.msg_block, true);
                } else if (position == refreshBadgesRow) {
                    cell.setTextAndValueAndIcon("Обновить бейджи из JSON", String.valueOf(MintgramBadges.getBadgeCount()), R.drawable.msg_info, true);
                } else if (position == autoCheckUpdatesRow) {
                    int m = MintgramConfig.updateCheckIntervalMinutes;
                    String v = m <= 0 ? "Выкл" : (m >= 60 ? (m / 60) + " ч" : m + " мин");
                    cell.setTextAndValueAndIcon("Интервал проверки обновлений", v, R.drawable.msg_settings_old, true);
                } else if (position == checkUpdatesRow) {
                    cell.setTextAndValueAndIcon("Проверить обновления (GitHub)", org.telegram.messenger.MintgramUpdater.CURRENT_TAG, R.drawable.msg_download, false);
                } else if (position == richPresenceCustomRow) {
                    String val = android.text.TextUtils.isEmpty(MintgramConfig.richPresenceCustomText) ? "В Mintgram" : MintgramConfig.richPresenceCustomText;
                    cell.setTextAndValueAndIcon("Кастомный статус", val, R.drawable.msg_edit, true);
                } else if (position == richPresenceDescRow) {
                    String val = android.text.TextUtils.isEmpty(MintgramConfig.richPresenceDescription) ? "На связи" : MintgramConfig.richPresenceDescription;
                    cell.setTextAndValueAndIcon("Описание (Description)", val, R.drawable.msg_info, true);
                } else if (position == richPresenceIconRow) {
                    String val = !android.text.TextUtils.isEmpty(MintgramConfig.richPresenceIconPath) ? "Картинка выбрана" : (android.text.TextUtils.isEmpty(MintgramConfig.richPresenceIcon) ? "⚡" : MintgramConfig.richPresenceIcon);
                    cell.setTextAndValueAndIcon("Иконка статуса", val, R.drawable.msg_sticker, false);
                } else if (position == atmosphereEffectRow) {
                    cell.setTextAndValueAndIcon("Частицы и эффекты", org.telegram.messenger.MintgramAtmosphere.getEffectName(org.telegram.messenger.MintgramAtmosphere.getEffect()), R.drawable.msg_theme, true);
                } else if (position == atmosphereLightingRow) {
                    cell.setTextAndValueAndIcon("Освещение / Подсветка", org.telegram.messenger.MintgramAtmosphere.getLightingName(org.telegram.messenger.MintgramAtmosphere.getLighting()), R.drawable.msg_colors, true);
                } else if (position == atmosphereLightingStrengthRow) {
                    cell.setTextAndValueAndIcon("Яркость освещения", org.telegram.messenger.MintgramAtmosphere.getLightingStrengthName(), R.drawable.msg_settings_old, true);
                } else if (position == atmosphereLightingHexRow) {
                    cell.setTextAndValueAndIcon("Свой цвет (HEX)", org.telegram.messenger.MintgramAtmosphere.getCustomLightHex(), R.drawable.msg_edit, true);
                } else if (position == atmosphereIntensityRow) {
                    cell.setTextAndValueAndIcon("Интенсивность", org.telegram.messenger.MintgramAtmosphere.getIntensityName(org.telegram.messenger.MintgramAtmosphere.getIntensity()), R.drawable.msg_settings_old, true);
                } else if (position == atmosphereWeatherInfoRow) {
                    cell.setTextAndValueAndIcon("Обновить погоду", org.telegram.messenger.MintgramAtmosphere.getWeatherSummary(), R.drawable.msg_retry, false);
                } else if (position == iconPackSelectRow) {
                    String active = org.telegram.messenger.MintgramIconPacks.getActivePackId();
                    cell.setTextAndValueAndIcon("Пакет иконок (.icons)", android.text.TextUtils.isEmpty(active) ? "Стандартные" : active, R.drawable.msg_theme, true);
                } else if (position == iconPackImportRow) {
                    cell.setTextAndIcon("Импортировать .icons", R.drawable.msg_add, true);
                } else if (position == importPluginRow) {
                    cell.setTextAndIcon("Импортировать .plugin", R.drawable.msg_add, true);
                } else if (position == pluginLogsRow) {
                    cell.setTextAndIcon("Логи плагинов", R.drawable.msg_info, !plugins.isEmpty());
                }
            }
        }
    }
}
