package dev.cudzer.cobblemonsizevariation;

import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.cudzer.cobblemonsizevariation.command.ChangeSizeCommand;
import dev.cudzer.cobblemonsizevariation.command.CheckMonSizeCommand;
import dev.cudzer.cobblemonsizevariation.config.ModConfig;
import dev.cudzer.cobblemonsizevariation.data.CustomSizeDataManager;
import dev.cudzer.cobblemonsizevariation.event.ModEvents;
import dev.cudzer.cobblemonsizevariation.item.ModCreativeModeTab;
import dev.cudzer.cobblemonsizevariation.item.ModItems;
import dev.cudzer.cobblemonsizevariation.sizing.SizeDataManager;
import dev.cudzer.cobblemonsizevariation.sizing.algorithms.BasicSizer;
import dev.cudzer.cobblemonsizevariation.sizing.algorithms.GenIXSizer;

import dev.cudzer.cobblemonsizevariation.sizing.algorithms.NormalSizer;
import dev.cudzer.cobblemonsizevariation.sizing.algorithms.PiecewiseLinearSizer;

import dev.cudzer.cobblemonsizevariation.sizing.algorithms.ISizer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CobblemonSizeVariation {
	public static final String MOD_ID = "cobblemonsizevariation";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static SizeDataManager sizeDataManager;
	public static ISizer SIZER;

	public static Platform platform;
	public static ModDependencyChecker dependencyChecker;

	public static ResourceLocation cobblemonSizeResource(String path){
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	public static void init(Platform modPlatform) {
		platform = modPlatform;
		dependencyChecker = new ModDependencyChecker(platform);
		dependencyChecker.checkDependencies();

		ModConfig.init(platform.getConfigDirectory());
		sizeDataManager = new SizeDataManager();
		sizeDataManager.init();
		SIZER = getSizer();
		if( ModConfig.enableEssences == true ) {
			ModItems.register();
			ModCreativeModeTab.register();
		} else {
			LOGGER.info("[CobblemonSizeVariation] Essence items are disabled!");
		}
		

		ReloadListenerRegistry.register(PackType.SERVER_DATA, new CustomSizeDataManager(), cobblemonSizeResource("custom_sizes"));
		ModEvents.registerEvents();
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher){
		ChangeSizeCommand.registerCommand(dispatcher);
		CheckMonSizeCommand.registerCommand( dispatcher );
	}

	private static ISizer getSizer(){
		String sizerName = ModConfig.sizingAlgorithm;
		if( sizerName.equalsIgnoreCase( "gen9" ) ) {
			return new GenIXSizer( CobblemonSizeVariation.sizeDataManager.getDefinition( sizerName ) );
		} else if( sizerName.equalsIgnoreCase( "normal_distribution" ) ) {
			return new NormalSizer( CobblemonSizeVariation.sizeDataManager.getDefinition( sizerName ) );
		} else if( sizerName.equalsIgnoreCase( "piecewise_linear" ) ) {
			return new PiecewiseLinearSizer( CobblemonSizeVariation.sizeDataManager.getDefinition( sizerName ) );
		}
		// fall back
		return new BasicSizer( CobblemonSizeVariation.sizeDataManager.getDefinition( sizerName ) );
	}
}

