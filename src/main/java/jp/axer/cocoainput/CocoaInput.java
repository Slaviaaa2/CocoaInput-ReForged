package jp.axer.cocoainput;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.commons.io.IOUtils;

import com.sun.jna.Platform;

import jp.axer.cocoainput.arch.darwin.DarwinController;
import jp.axer.cocoainput.arch.dummy.DummyController;
import jp.axer.cocoainput.arch.win.WinController;
import jp.axer.cocoainput.arch.x11.X11Controller;
import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.util.ConfigPack;
import jp.axer.cocoainput.util.ModLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class CocoaInput {
	private static CocoaInputController controller = new DummyController();
	private static String zipsource;
	public static ConfigPack config = ConfigPack.defaultConfig;

	public CocoaInput(String loader, String zipfile) {
		ModLogger.log("Modloader:" + loader);
		CocoaInput.zipsource = zipfile;
		try {
			if (Platform.isMac()) {
				CocoaInput.applyController(new DarwinController());
			} else if (Platform.isWindows()) {
				CocoaInput.applyController(new WinController());
			} else if (Platform.isX11()) {
				try {
                    CocoaInput.applyController(new X11Controller());
                } catch (IOException error) {
                    ModLogger.log("X11 input context unavailable. Using Minecraft keyboard input.");
                    CocoaInput.applyController(new DummyController());
                }
			} else {
				ModLogger.log("CocoaInput cannot find appropriate Controller in running OS.");
				CocoaInput.applyController(new DummyController());
			}
			ModLogger.log("CocoaInput has been initialized.");
		} catch (Exception | LinkageError e) {
			ModLogger.error("IME initialization failed, using Minecraft input: " + e);
		}
	}

	public static double getScreenScaledFactor() {
		return Minecraft.getInstance().getWindow().getGuiScale();
	}

	public static void applyController(CocoaInputController controller) throws IOException {
		CocoaInput.controller = controller;
		ModLogger.log("CocoaInput is now using controller:" + controller.getClass().toString());
	}

	public static CocoaInputController getController() {
		return CocoaInput.controller;
	}

	public void distributeScreen(Screen sc) {
		if (CocoaInput.getController() != null) {
			CocoaInput.getController().screenOpenNotify(sc);
		}
	}

	public static void copyLibrary(String libraryName, String libraryPath) throws IOException {
		Minecraft mc = Minecraft.getInstance();
		File nativeDir = new File(mc.gameDirectory, "native");
		File copyLibFile = new File(nativeDir, libraryName);
		nativeDir.mkdirs();

		try (InputStream direct = CocoaInput.class.getResourceAsStream("/" + libraryPath)) {
			if (direct != null) {
				try (FileOutputStream fos = new FileOutputStream(copyLibFile)) {
					IOUtils.copy(direct, fos);
				}
			} else if (zipsource != null) {
				try (ZipFile jarfile = new ZipFile(CocoaInput.zipsource)) {
					ZipEntry entry = jarfile.getEntry(libraryPath);
					if (entry == null) {
						throw new FileNotFoundException("Native library not found in jar: " + libraryPath);
					}
					try (InputStream libFile = jarfile.getInputStream(entry);
						 FileOutputStream fos = new FileOutputStream(copyLibFile)) {
						IOUtils.copy(libFile, fos);
					}
				}
			} else {
				throw new FileNotFoundException("Native library not found on classpath: " + libraryPath);
			}
		} catch (IOException e1) {
			ModLogger.error("Attempted to copy library to ./native/" + libraryName + " but failed.");
			throw e1;
		}
		System.setProperty("jna.library.path", nativeDir.getAbsolutePath());
		ModLogger.log("CocoaInput has copied library to native directory.");
	}
}
