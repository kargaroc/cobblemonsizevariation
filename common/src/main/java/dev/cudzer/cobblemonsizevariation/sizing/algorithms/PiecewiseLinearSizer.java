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
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PiecewiseLinearSizer implements ISizer {

	private static final Random RNG = new Random();

	private final SizeDefinition sizeDefinition;
	private final float minSizeModifier;
	private final float maxSizeModifier;

	// Parallel arrays for the piecewise-linear density
	private final float[] xs;
	private final float[] ys;
	
	public PiecewiseLinearSizer( SizeDefinition sizeDefinition ) {
		this.sizeDefinition = sizeDefinition;
		this.minSizeModifier = Float.parseFloat( sizeDefinition.getMinSizeModifier() );
		this.maxSizeModifier = Float.parseFloat( sizeDefinition.getMaxSizeModifier() );

		List<Float> graph = sizeDefinition.getDistributionGraph();
		if( graph == null || graph.size() < 2 || ( graph.size() % 2 ) != 0 ) {
			// Fallback to a trivial flat density so the sizer never crashes
			this.xs = new float[]{ minSizeModifier, maxSizeModifier };
			this.ys = new float[]{ 1.0f, 1.0f };
		} else {
			int n, i;
			n = graph.size() / 2;
			this.xs = new float[ n ];
			this.ys = new float[ n ];
			for( i = 0; i < n; ++i ) {
				this.xs[ i ] = graph.get( i * 2 );
				this.ys[ i ] = graph.get( ( i * 2 ) + 1 );
			}
		}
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
	
    private float piecewise_linear_eval( float x ) {
		int i;
		if( x <= xs[ 0 ] ) return ys[ 0 ];
		if( x >= xs[ xs.length - 1 ] ) return ys[ ys.length - 1 ];
		
		for( i = 0; i < ( xs.length - 1 ); ++i ) {
			float x0, y0, x1, y1;
			x0 = xs[ i ];
			y0 = ys[ i ];
			x1 = xs[ i + 1 ];
			y1 = ys[ i + 1 ];

			if( x >= x0 && x <= x1 ) {
				float t;
				t = ( x - x0 ) / ( x1 - x0 );
				return y0 + ( t * ( y1 - y0 ) );
			}
		}
		return 0.0f;
	}

	// Rejection sampling
	private float rejection_sample( float minX, float maxX ) {
		int attempt;
		float x, y, fx;
		
		if( maxX <= minX ) return minX;
		
		// Safety: never loop forever
		for( attempt = 0; attempt < 8192; attempt++ ) {
			x = minX + ( RNG.nextFloat() * ( maxX - minX ) );
			y = RNG.nextFloat();
			fx = piecewise_linear_eval( x );
			
			if( y <= fx ) {
				return x;
			}
		}
		
		if( ModConfig.verboseLogging == true ) {
			CobblemonSizeVariation.LOGGER.info( "[PiecewiseLinearSizer rejection_sample()] Could not find good value after 8192 tries, returning fallback value" );
		}
		
		// Extremely unlikely fallback
		if( 3.0f < minX ) {
			// lol
			return minX;
		} else if( 3.0f > maxX ) {
			// you monster
			return maxX;
		} else {
			// consolation prize
			return 3.0f;
		}
	}
	
	@Override
	public float getSize() {
		float r;
		
		r = rejection_sample( minSizeModifier, maxSizeModifier );
		r = float_clamp( r, minSizeModifier, maxSizeModifier ); // this does not feel necessary
		
		if( ModConfig.verboseLogging == true ) {
			CobblemonSizeVariation.LOGGER.info( "[PiecewiseLinearSizer getSize()] Generated random size {}", r );
		}
		
		return r;
	}
	
	@Override
	public float getSize( float min, float max ) {
		float r;
		// same except you clamp it yourself
		
		r = rejection_sample( min, max );
		r = float_clamp( r, min, max );
		if( ModConfig.verboseLogging == true ) {
			CobblemonSizeVariation.LOGGER.info( "[PiecewiseLinearSizer getSize(min,max)] Generated random size {}", r );
		}
		return r;
	}

	@Override
	public Size getSizeInformation( float size ) {
		var sizeDefinitions = sizeDefinition.getSizes();
		if( size > maxSizeModifier ) return sizeDefinitions.getLast();
		if( size < minSizeModifier ) return sizeDefinitions.getFirst();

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

	// Config file creation (same pattern as BasicSizer / GenIXSizer)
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
			CobblemonSizeVariation.LOGGER.error("File for piecewise_linear sizer was not created.");
			throw new RuntimeException("The configured size algorithm was not loaded correctly");
		}
	}

	private static void addDefaultFields( JsonObject defaultConfig ) {
		defaultConfig.addProperty( "name", "piecewise_linear" );
		defaultConfig.addProperty( "minSizeModifier", "0.1"   );
		defaultConfig.addProperty( "maxSizeModifier", "50.0"  );
		
		// Default density graph, should keep most mons normal-ish
		JsonArray graph = new JsonArray();
		float[] points = {
			0.1f,   0.0f,
			0.2f,   0.05f,
			0.4f,   0.12f,
			0.6f,   0.28f,
			0.75f,  0.55f,
			0.9f,   0.85f,
			1.000f, 1.000f,
			1.100f, 0.85f,
			1.250f, 0.55f,
			1.400f, 0.28f,
			1.600f, 0.12f,
			1.800f, 0.045f,
			2.000f, 0.012f,
			2.300f, 0.0035f,
			2.600f, 0.0012f,
			3.000f, 0.00035f,
			3.500f, 0.00012f,
			4.000f, 0.00004f,
			5.000f, 0.000012f,
			7.000f, 0.000003f,
			10.00f, 0.0000006f,
			15.00f, 0.00000015f,
			25.00f, 0.00000003f,
			49.99f, 0.000000005f,
			50.00f, 0.0f
		};
		for( float v : points ) {
			graph.add( v );
		}
		defaultConfig.add( "distribution_graph", graph );

		// Size categories (same style as the other sizers)
		defaultConfig.add( "sizes", generateDefaultSizeDefinitions() );
	}

	private static JsonArray generateDefaultSizeDefinitions() {
		JsonArray arr = new JsonArray();
		// I admit this was kinda lazily made
		addBand( arr, "Tiny",     "0.1",  "0.40", "#1b88cc" );
		addBand( arr, "Small",    "0.41", "0.80", "#1bcc9a" );
		addBand( arr, "Average",  "0.81", "1.25", "#ffffff" );
		addBand( arr, "Big",      "1.26", "1.80", "#e6ff2b" );
		addBand( arr, "Large",    "1.81", "2.50", "#f07426" );
		addBand( arr, "Huge",     "2.51", "4.00", "#f21800" );
		addBand( arr, "Giant",    "4.01", "8.00", "#c000c0" );
		addBand( arr, "Colossal", "8.01", "50.0", "#8000ff" );
		return arr;
	}

	private static void addBand( JsonArray arr, String name, String min, String max, String color ) {
		JsonObject o = new JsonObject();
		o.addProperty( ConfigKey.SIZE_DEFINITION_NAME,  name  );
		o.addProperty( ConfigKey.SIZE_DEFINITION_MIN,   min   );
		o.addProperty( ConfigKey.SIZE_DEFINITION_MAX,   max   );
		o.addProperty( ConfigKey.SIZE_DEFINITION_COLOR, color );
		arr.add(o);
	}
}

