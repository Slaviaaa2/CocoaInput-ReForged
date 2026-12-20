package jp.axer.cocoainput.loader;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.FCConfig;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLPaths;

@Mod(value = "cocoainput", dist = Dist.CLIENT)
public class NeoForgeLoader {
	private CocoaInput instance;

	public NeoForgeLoader(IEventBus modEventBus, ModContainer modContainer){
		modEventBus.addListener(this::setup);
		NeoForge.EVENT_BUS.register(this);
		IConfigScreenFactory configScreenFactory = (container, modListScreen) -> new FCConfig().getScreen(modListScreen);
		modContainer.registerExtensionPoint(IConfigScreenFactory.class, configScreenFactory);

	}

	private void setup(final FMLClientSetupEvent event) {
			event.enqueueWork(() -> this.instance = new CocoaInput("NeoForge",
				ModList.get().getModFileById("cocoainput").getFile().getFilePath().toString()));
			ModLogger.log("Config path:"+FMLPaths.CONFIGDIR.get().resolve("cocoainput.json").toString());
			FCConfig.init("cocoainput",FMLPaths.CONFIGDIR.get().resolve("cocoainput.json"), FCConfig.class);
			CocoaInput.config=new FCConfig();
			ModLogger.log("ConfigPack:"+CocoaInput.config.isAdvancedPreeditDraw()+" "+CocoaInput.config.isNativeCharTyped());
	}
	@SubscribeEvent
    public void didChangeGui(ScreenEvent.Opening event) {
		if (this.instance != null) this.instance.distributeScreen(event.getScreen());
	}
	@SubscribeEvent
	public void didChangeGui(ScreenEvent.Closing event) {
		if (event.getScreen() instanceof CocoaInputScreen screen) {
			screen.cocoainput$onClose();
		}
		if (this.instance != null) this.instance.distributeScreen(null);
	}
}
