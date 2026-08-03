package dev.cudzer.cobblemonsizevariation.sizing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cudzer.cobblemonsizevariation.config.Size;

import java.util.Collections;
import java.util.List;

public class SizeDefinition {
	public static Codec<SizeDefinition> CODEC = RecordCodecBuilder.create( inst -> inst
		.group(
				Codec.STRING.fieldOf(                 "name").forGetter(n -> n.name),
				Codec.STRING.fieldOf(                 "minSizeModifier").forGetter(s -> s.minSizeModifier),
				Codec.STRING.fieldOf(                 "maxSizeModifier").forGetter(s -> s.maxSizeModifier),
				Codec.STRING.optionalFieldOf(         "averageSize", "1.0"          ).forGetter( s -> s.averageSize ),
				Codec.STRING.optionalFieldOf(         "standardDeviation", "0.565"  ).forGetter( s -> s.standardDeviation ),
				Codec.STRING.optionalFieldOf(         "SDPowerExponent", "1.0" ).forGetter( s -> s.SDPowerExponent ),
				Codec.STRING.optionalFieldOf(         "SDPowerScale", "1.0" ).forGetter( s -> s.SDPowerScale ),
				Codec.FLOAT.listOf().optionalFieldOf( "distribution_graph", Collections.emptyList() ).forGetter(s -> s.distributionGraph),
				Size.CODEC.listOf().fieldOf("sizes").forGetter(s -> s.sizes)
		).apply(inst, SizeDefinition::new)
	);
	
	protected String  name;
	protected String  minSizeModifier;
	protected String  maxSizeModifier;
	protected String  averageSize;
	protected String  standardDeviation;
	protected String  SDPowerExponent;
	protected String  SDPowerScale;
	protected List<Float> distributionGraph;
	protected List<Size> sizes;
	
	public SizeDefinition( String name, String minSizeModifier, String maxSizeModifier, String averageSize, String standardDeviation, String SDPowerExponent, String SDPowerScale, List<Float> distributionGraph, List<Size> sizes){
		this.name = name;
		this.minSizeModifier = minSizeModifier;
		this.maxSizeModifier = maxSizeModifier;
		this.sizes = sizes;
		this.averageSize = averageSize;
		this.standardDeviation = standardDeviation;
		this.SDPowerExponent = SDPowerExponent;
		this.SDPowerScale = SDPowerScale;
		this.distributionGraph = distributionGraph;
	}
	
	public List<Size> getSizes() {
		return sizes;
	}
	
	public String getMinSizeModifier() {
		return minSizeModifier;
	}
	
	public String getMaxSizeModifier() {
		return maxSizeModifier;
	}
	
	public String getAverageSize() {
		return averageSize;
	}
	
	public String getStandardDeviation() {
		return standardDeviation;
	}
	
	public String getSDPowerExponent() {
		return SDPowerExponent;
	}
	
	public String getSDPowerScale() {
		return SDPowerScale;
	}
	
	public List<Float> getDistributionGraph() {
		return distributionGraph;
	}
}

