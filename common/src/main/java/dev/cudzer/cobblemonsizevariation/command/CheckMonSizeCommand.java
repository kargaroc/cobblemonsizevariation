package dev.cudzer.cobblemonsizevariation.command;

import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.cudzer.cobblemonsizevariation.CobblemonSizeVariation;
import dev.cudzer.cobblemonsizevariation.config.Size;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

// Make a command that lets a regular player check the size of their pokemon.
// The rationale is, they may not actually *have* the client mod and so
// would otherwise have no way to see the size of their pokemon without being an op.

// So how this works is
// "/check_mon_size"  > lists the sizes of every mon in the party
// "/check_mon_size <slot_number>"  > lists the size for the mon in that slot

public class CheckMonSizeCommand {

	public static void registerCommand( CommandDispatcher<CommandSourceStack> dispatcher ) {
		dispatcher.register(
				literal("check_mon_size")
						.requires( src -> src.hasPermission( 0 ) )
						.executes( CheckMonSizeCommand::showAll )
						.then(
								argument( "slot", IntegerArgumentType.integer( 1, 6 ) )
										.executes( CheckMonSizeCommand::showSlot )
						)
		);
	}
	
	private static int showAll( CommandContext<CommandSourceStack> context ) {
		boolean party_is_empty;
		int i;
		ServerPlayer player;
		PlayerPartyStore party;
		
		player = context.getSource().getPlayer();
		if( player == null ) {
			// it wouldn't make sense to do this on the server console
			context.getSource().sendFailure( Component.literal( "You must be a player to use this command." ) );
			return 0;
		}
		
		party = PlayerExtensionsKt.party( player );
		party_is_empty = true;
		
		context.getSource().sendSuccess( () -> Component.literal( "--- Sizes of your party ---" ), false );
		
		for( i = 0; i < 6; ++i ) {
			Pokemon mon;
			final Pokemon p;
			final int slot;
			
			mon = party.get( i );
			if( mon == null ) continue;
			
			party_is_empty = false;
			
			slot = i + 1;
			p = mon;
			
			context.getSource().sendSuccess( () -> Component.literal( formatLine( slot, p ) ), false );
		}

		if( party_is_empty ) {
			context.getSource().sendFailure( Component.literal( "Your party is empty!" ) );
			return 0;
		}
		return 1;
	}

	private static int showSlot( CommandContext<CommandSourceStack> context ) {
		ServerPlayer player;
		int slot;
		PlayerPartyStore party;
		Pokemon mon;
		
		player = context.getSource().getPlayer();
		if( player == null ) {
			// doesn't make sense to do it as console
			context.getSource().sendFailure( Component.literal( "You must be a player to use this command!" ) );
			return 0;
		}
		
		// get the slot
		slot = IntegerArgumentType.getInteger( context, "slot" ); // from one to six
		
		// get the party
		party = PlayerExtensionsKt.party( player );
		
		// get the mon in the party, but its zero-indexed so minus one.
		mon = party.get( slot - 1 );
		
		if( mon == null ) {
			// if there's nothing in that slot or something went wrong
			context.getSource().sendFailure( Component.literal( "Slot " + slot + " is empty." ) );
			return 0;
		}
		
		context.getSource().sendSuccess( () -> Component.literal( formatLine( slot, mon ) ), false );
		return 1;
	}
	
	private static String formatLine( int slot, Pokemon mon ) {
		float scale;
		String name;
		String R;
		
		scale = mon.getScaleModifier();
		
		// I dunno how this method works here
		name  = mon.getDisplayName( false ).getString();
		
		// build the string
		R = String.format( "Slot %d: ", slot );
		
		if( name != null ) {
			R += name + " ";
		}
		
		R += String.format( "-- %.3fx", scale );
		
		try {
			Size info;
			info = CobblemonSizeVariation.SIZER.getSizeInformation( scale );
			if( info != null ) {
				R += " (" + info.name() + ")";
			}
		} catch( Exception ignored ) {
			// do nothing
		}
		
		return R;
	}
}

