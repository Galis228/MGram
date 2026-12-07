package org.telegram.ui.Components;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MGramPrivacy;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HintDialogCell;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;

/**
 * MGram: a row of favorite people (Telegram's frequent contacts) above the chat list, as in design B.
 */
public class MGramFavoritesRow extends FrameLayout {

    public static final int HEIGHT_DP = 90;

    private final int account;
    private final BaseFragment fragment;
    private final ArrayList<Long> ids = new ArrayList<>();
    private final RecyclerListView listView;
    private final RecyclerListView.SelectionAdapter adapter;

    public MGramFavoritesRow(Context context, int account, BaseFragment fragment) {
        super(context);
        this.account = account;
        this.fragment = fragment;
        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        listView.setPadding(AndroidUtilities.dp(6), 0, AndroidUtilities.dp(6), 0);
        listView.setClipToPadding(false);
        listView.setHorizontalScrollBarEnabled(false);
        listView.setNestedScrollingEnabled(false);
        adapter = new RecyclerListView.SelectionAdapter() {
            @Override
            public boolean isEnabled(RecyclerView.ViewHolder holder) {
                return true;
            }

            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
                HintDialogCell cell = new HintDialogCell(parent.getContext(), false, null);
                cell.setLayoutParams(new RecyclerView.LayoutParams(AndroidUtilities.dp(80), AndroidUtilities.dp(86)));
                return new RecyclerListView.Holder(cell);
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                long did = ids.get(position);
                MessagesController mc = MessagesController.getInstance(account);
                String name = "";
                if (did > 0) {
                    TLRPC.User user = mc.getUser(did);
                    if (user != null) name = UserObject.getFirstName(user);
                } else {
                    TLRPC.Chat chat = mc.getChat(-did);
                    if (chat != null) name = chat.title;
                }
                ((HintDialogCell) holder.itemView).setDialog(did, true, name);
            }

            @Override
            public int getItemCount() {
                return ids.size();
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= ids.size() || this.fragment == null) {
                return;
            }
            long did = ids.get(position);
            Bundle args = new Bundle();
            if (did > 0) {
                args.putLong("user_id", did);
            } else {
                args.putLong("chat_id", -did);
            }
            this.fragment.presentFragment(new ChatActivity(args));
        });
        addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 86, android.view.Gravity.CENTER_VERTICAL));
        update();
    }

    /** The people to show; empty when Telegram has no frequent contacts (or they are switched off). */
    public static ArrayList<Long> collect(int account) {
        ArrayList<Long> out = new ArrayList<>();
        for (TLRPC.TL_topPeer peer : MediaDataController.getInstance(account).hints) {
            long did = peer.peer.user_id != 0 ? peer.peer.user_id : peer.peer.channel_id != 0 ? -peer.peer.channel_id : -peer.peer.chat_id;
            if (did != 0 && !MGramPrivacy.conceals(account, did) && !out.contains(did)) {
                out.add(did);
            }
            if (out.size() >= 20) {
                break;
            }
        }
        return out;
    }

    public void update() {
        ids.clear();
        ids.addAll(collect(account));
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(HEIGHT_DP), MeasureSpec.EXACTLY));
    }
}
