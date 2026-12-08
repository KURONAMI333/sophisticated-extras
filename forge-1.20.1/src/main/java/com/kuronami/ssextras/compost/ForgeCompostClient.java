package com.kuronami.ssextras.compost;

import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント側の初期化。登録は {@code Ssextras} のコンストラクタから行う。 */
public final class ForgeCompostClient {

    private ForgeCompostClient() {
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CompostUpgradeRegistration::registerTab);
    }
}
