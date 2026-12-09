package com.kuronami.sophisticatedextras.compost;

import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント側の初期化。登録は {@code SophisticatedExtras} のコンストラクタから行う。 */
public final class ForgeCompostClient {

    private ForgeCompostClient() {
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CompostUpgradeRegistration::registerTab);
    }
}
