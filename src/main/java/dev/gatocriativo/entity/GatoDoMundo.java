package dev.gatocriativo.entity;

import dev.gatocriativo.registro.ModAttachments;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** O único gato do mundo: o UUID fica guardado no Overworld. */
public final class GatoDoMundo {
	private GatoDoMundo() {}

	public static @Nullable UUID registrado(MinecraftServer server) {
		return server.overworld().getAttached(ModAttachments.GATO_DO_MUNDO);
	}

	public static void registrar(MinecraftServer server, @Nullable UUID id) {
		if (id == null) {
			server.overworld().removeAttached(ModAttachments.GATO_DO_MUNDO);
		} else {
			server.overworld().setAttached(ModAttachments.GATO_DO_MUNDO, id);
		}
	}

	/** O gato registrado, se estiver carregado em alguma dimensão. */
	public static @Nullable GatoEntity achar(MinecraftServer server) {
		UUID id = registrado(server);
		if (id == null) {
			return null;
		}
		for (ServerLevel level : server.getAllLevels()) {
			if (level.getEntity(id) instanceof GatoEntity gato && gato.isAlive()) {
				return gato;
			}
		}
		return null;
	}
}
