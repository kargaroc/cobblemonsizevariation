package dev.cudzer.cobblemonsizevariation.sizing.algorithms;

import com.google.gson.*;
import dev.cudzer.cobblemonsizevariation.CobblemonSizeVariation;
import dev.cudzer.cobblemonsizevariation.config.ConfigKey;
import dev.cudzer.cobblemonsizevariation.config.Size;
import dev.cudzer.cobblemonsizevariation.sizing.SizeDefinition;
import dev.cudzer.cobblemonsizevariation.utils.FileUtils;

import dev.cudzer.cobblemonsizevariation.config.ModConfig;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.nio.file.Path;
import java.util.Random;

public class NormalSizer implements ISizer {

	private static final Random RNG = new Random();

	private final SizeDefinition sizeDefinition;
	private final float minSizeModifier;
	private final float maxSizeModifier;
	private final float averageSize;
	private final float standardDeviation;
	private final float SDPowerExponent;
	private final float SDPowerScale;

	public NormalSizer( SizeDefinition sizeDefinition ) {
		this.sizeDefinition    = sizeDefinition;
		this.minSizeModifier   = Float.parseFloat( sizeDefinition.getMinSizeModifier()   );
		this.maxSizeModifier   = Float.parseFloat( sizeDefinition.getMaxSizeModifier()   );
		this.averageSize       = Float.parseFloat( sizeDefinition.getAverageSize()       );
		this.standardDeviation = Float.parseFloat( sizeDefinition.getStandardDeviation() );
		this.SDPowerExponent   = Float.parseFloat( sizeDefinition.getSDPowerExponent()   );
		this.SDPowerScale      = Float.parseFloat( sizeDefinition.getSDPowerScale()      );
	}

	private float float_clamp( float n, float min, float max ) {
		// this really should be a basic library function
		if( n < min ) {
			return min;
		} else if( n > max ) {
			return max;
		}
		return n;
	}
	
	private float sd_size_algorithm() {
		// calculate a normal distribution
		float R, Rabs, Rsign;
		R = (float)( RNG.nextGaussian() * standardDeviation );
		Rabs = (float)Math.abs( R );
		if( R < 0.0f ) {
			Rsign = -1.0f;
		} else {
			Rsign = 1.0f;
		}
		R = (float)Math.pow( Rabs, SDPowerExponent ) * Rsign;
		R *= SDPowerScale;
		R += averageSize;
		return R;
	}
	
	@Override
	public float getSize() {
		float r;
		r = sd_size_algorithm();
		r = float_clamp( r, minSizeModifier, maxSizeModifier );
		if( ModConfig.verboseLogging == true ) {
			CobblemonSizeVariation.LOGGER.info( "[NormalSizer getSize()] Generated random size {}", r );
		}
		return r;
	}
	
	@Override
	public float getSize( float min, float max ) {
		float r;
		r = sd_size_algorithm();
		r = float_clamp( r, min, max );
		if( ModConfig.verboseLogging == true ) {
			CobblemonSizeVariation.LOGGER.info( "[NormalSizer getSize(min,max)] Generated random size {}", r );
		}
		return r;
	}
	
	@Override
	public Size getSizeInformation( float size ) {
		var sizeDefinitions = sizeDefinition.getSizes();
		if( size > maxSizeModifier ) {
			return sizeDefinitions.getLast();
		} else if( size < minSizeModifier ) {
			return sizeDefinitions.getFirst();
		}
		for( Size s : sizeDefinitions ) {
			if( size >= Float.parseFloat( s.min() ) && size <= Float.parseFloat( s.max() ) ) {
				return s;
			}
		}
		return null;
	}
	
	@Override
	public float getMinSizeModifier() {
		return minSizeModifier;
	}
	
	@Override
	public float getMaxSizeModifier() {
		return maxSizeModifier;
	}
	
	public static JsonElement createConfig( Path sizeFile ) {
		final JsonObject defaultConfiguration;
		Gson gson;
		JsonObject configuration;
		
		defaultConfiguration = new JsonObject();
		addDefaultFields( defaultConfiguration );
		
		gson = new GsonBuilder().setPrettyPrinting().create();
		
		try {
			configuration = JsonParser.parseReader( new FileReader( sizeFile.toString() ) ).getAsJsonObject();
		} catch( FileNotFoundException e ) {
			configuration = FileUtils.createFile( gson, defaultConfiguration, sizeFile );
		}
		
		if( configuration != null ) {
			return configuration;
		} else {
			CobblemonSizeVariation.LOGGER.error( "File for normal_distribution sizer was not created!" );
			throw new RuntimeException( "The configured size algorithm was not loaded correctly!" );
		}
	}

	private static void addDefaultFields( JsonObject defaultConfig ) {
		defaultConfig.addProperty( "name", "normal_distribution" );
		defaultConfig.addProperty( "minSizeModifier",   "0.1" );
		defaultConfig.addProperty( "maxSizeModifier",  "20.0" );
		defaultConfig.addProperty( "averageSize",       "1.0" );
		defaultConfig.addProperty( "standardDeviation", "0.565" );
		defaultConfig.addProperty( "SDPowerExponent",   "1.0" );
		defaultConfig.addProperty( "SDPowerScale",      "1.0" );
		defaultConfig.add( "sizes", generateDefaultSizeDefinitions() );
	}

	private static JsonArray generateDefaultSizeDefinitions() {
		JsonArray sizeDefinitions = new JsonArray();

		// Wider bands so they remain meaningful when max is 20
		addBand( sizeDefinitions, "Tiny",    "0.1",  "0.4" , "#1b88cc" );
		addBand( sizeDefinitions, "Small",   "0.41", "0.8" , "#1bcc9a" );
		addBand( sizeDefinitions, "Average", "0.81", "1.25", "#ffffff" );
		addBand( sizeDefinitions, "Big",     "1.26", "1.8" , "#e6ff2b" );
		addBand( sizeDefinitions, "Large",   "1.81", "2.5" , "#f07426" );
		addBand( sizeDefinitions, "Huge",    "2.51", "4.0" , "#f21800" );
		addBand( sizeDefinitions, "Giant",   "4.01", "8.0" , "#c000c0" );
		addBand( sizeDefinitions, "Colossal","8.01","20.0" , "#8000ff" );

		return sizeDefinitions;
	}

	private static void addBand( JsonArray arr, String name, String min, String max, String color ) {
		JsonObject o;
		o = new JsonObject();
		o.addProperty( ConfigKey.SIZE_DEFINITION_NAME,  name  );
		o.addProperty( ConfigKey.SIZE_DEFINITION_MIN,   min   );
		o.addProperty( ConfigKey.SIZE_DEFINITION_MAX,   max   );
		o.addProperty( ConfigKey.SIZE_DEFINITION_COLOR, color );
		arr.add( o );
	}
}

