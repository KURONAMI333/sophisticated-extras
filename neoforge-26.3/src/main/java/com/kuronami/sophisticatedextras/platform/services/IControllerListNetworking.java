package com.kuronami.sophisticatedextras.platform.services;

import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * コントローラ一覧画面の通信をローダーごとに差し込む境界。
 * パケットの中身は共通だが、送出の API がローダーで違うためここだけ実装を分ける。
 */
public interface IControllerListNetworking {

    /** サーバーから開いているプレイヤーへ合算一覧の差分を送る。 */
    void sendSync(ServerPlayer player, ControllerListSyncPayload payload);

    /** クライアントから取り出し・投入の要求を送る。 */
    void sendAction(ControllerListActionPayload payload);
}
