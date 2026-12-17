package dev.gatocriativo.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.keyframehandler.AutoPlayingSoundKeyframeHandler;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import dev.gatocriativo.contrato.Contratos;
import dev.gatocriativo.registro.ModAttachments;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * O Gato Mago: invencível, nunca some, só existe um por mundo.
 * Senta/segue com Shift + clique direito; clique normal abre o contrato.
 */
public class GatoEntity extends PathfinderMob implements GeoEntity {
	private static final String ANIM = "animation.gato_mago.";
	public static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM + "idle");
	public static final RawAnimation WALK = RawAnimation.begin().thenLoop(ANIM + "walk");
	public static final RawAnimation SIT = RawAnimation.begin().thenLoop(ANIM + "sit");
	public static final RawAnimation LOAF = RawAnimation.begin().thenPlay(ANIM + "settle").thenLoop(ANIM + "loaf");
	public static final RawAnimation SLEEP = RawAnimation.begin().thenPlay(ANIM + "lie_down").thenLoop(ANIM + "sleep");
	public static final RawAnimation WAKE = RawAnimation.begin().thenPlay(ANIM + "wake_up").thenLoop(ANIM + "idle");
	/** Acordou de dia com gente por perto: levanta e volta a ser pão. */
	public static final RawAnimation WAKE_LOAF = RawAnimation.begin().thenPlay(ANIM + "wake_up").thenPlay(ANIM + "settle")
		.thenLoop(ANIM + "loaf");
	/** Sem a transição: para quando o gato aparece já descansando (entrou no alcance ou o mundo carregou). */
	public static final RawAnimation LOAF_DIRETO = RawAnimation.begin().thenLoop(ANIM + "loaf");
	public static final RawAnimation SLEEP_DIRETO = RawAnimation.begin().thenLoop(ANIM + "sleep");
	public static final RawAnimation CONTRACT_OPEN = RawAnimation.begin().thenPlayAndHold(ANIM + "contract_open");
	public static final RawAnimation CONTRACT_GRANT = RawAnimation.begin().thenPlay(ANIM + "contract_grant");
	public static final RawAnimation SIX_SEVEN = RawAnimation.begin().thenPlay(ANIM + "six_seven");
	public static final String CONTROLLER = "main";

	/** Humor calculado no servidor e sincronizado: acordado, pão (descansando) ou dormindo. */
	public static final byte ACORDADO = 0, PAO = 1, DORMINDO = 2;
	private static final int TICKS_PARA_PAO = 20 * 20;
	private static final int TICKS_PARA_DORMIR = 20 * 60;
	/** Duração da animação de acordar (wake_up, 1,6 s): o gato não anda enquanto ela toca. */
	private static final int TICKS_ACORDANDO = 32;
	/** Segura o pergaminho enquanto a tela está aberta; se o jogador sair sem fechar, guarda sozinho em 2 min. */
	private static final int TICKS_CONTRATO_ABERTO = 20 * 120;
	/** O carimbo dura 2,4 s; o servidor encerra a animação em 2,3 s (o pergaminho já sumiu) para o GeckoLib voltar às poses normais. */
	private static final int TICKS_CARIMBO = 46;
	/** Momentos das animações de contrato, em ticks desde o início (para os sons baterem com a imagem). */
	private static final int TICKS_ATE_DESENROLAR = 17, TICKS_ATE_ENROLAR = 28, TICKS_ATE_GUARDAR = 44;
	/** O 67 dura 2,6 s. Ele pode acontecer uma vez a cada vez que o gato para, entre 3 s e 17 s parado
	 * (antes de virar pão, aos 20 s), com esta chance. */
	private static final int TICKS_SEIS_SETE = 52;
	private static final int SEIS_SETE_DESDE = 20 * 3, SEIS_SETE_ATE = 20 * 17;
	private static final float CHANCE_SEIS_SETE = 0.4F;

	private static final EntityDataAccessor<Boolean> DATA_SENTADO = SynchedEntityData.defineId(GatoEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Byte> DATA_HUMOR = SynchedEntityData.defineId(GatoEntity.class, EntityDataSerializers.BYTE);

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private @Nullable UUID seguindo;
	private int paradoTicks;
	private int contratoTicks;
	private int seloTicks = -1;
	private int carimboTicks;
	private boolean sonoForcado;
	private int acordandoTicks;
	private int seisSeteTicks;
	private int momentoDoSeisSete = -1;
	// só no cliente: o humor da última animação escolhida, para tocar a transição certa
	private byte humorAnimado = -1;
	private boolean semTransicao;
	private int acordarAte;
	private boolean acordouPao;

	public GatoEntity(EntityType<? extends GatoEntity> type, Level level) {
		super(type, level);
		this.setPermanentlyInvulnerable(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.MOVEMENT_SPEED, 0.28)
			.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SENTADO, false);
		builder.define(DATA_HUMOR, ACORDADO);
	}

	public boolean isSentado() {
		return this.entityData.get(DATA_SENTADO);
	}

	public void setSentado(boolean sentado) {
		this.entityData.set(DATA_SENTADO, sentado);
	}

	public byte getHumor() {
		return this.entityData.get(DATA_HUMOR);
	}

	private void setHumor(byte humor) {
		this.entityData.set(DATA_HUMOR, humor);
	}

	/** Parado de propósito: sentado, descansando ou com o contrato aberto. */
	public boolean isOcupado() {
		return this.isSentado() || this.getHumor() != ACORDADO || this.acordandoTicks > 0 || this.contratoTicks > 0
			|| this.carimboTicks > 0 || this.seisSeteTicks > 0;
	}

	public @Nullable Player getJogadorSeguido() {
		return this.seguindo == null ? null : this.level().getPlayerByUUID(this.seguindo);
	}

	/** Para o comando /gato: muda o humor na hora, sem esperar o tempo parado. */
	public void forcarHumor(byte humor) {
		if (humor == ACORDADO) {
			this.acordar();
			return;
		}
		this.pararSeisSete();
		this.sonoForcado = humor == DORMINDO;
		this.paradoTicks = (humor == DORMINDO ? TICKS_PARA_DORMIR : TICKS_PARA_PAO) + 1;
		this.getNavigation().stop();
		this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
		this.setHumor(humor);
	}

	public void acordar() {
		this.pararSeisSete();
		this.sonoForcado = false;
		this.paradoTicks = 0;
		if (this.getHumor() != ACORDADO) {
			this.setHumor(ACORDADO);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Sentado", this.isSentado());
		output.storeNullable("Seguindo", UUIDUtil.CODEC, this.seguindo);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setSentado(input.getBooleanOr("Sentado", false));
		this.seguindo = input.read("Seguindo", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new FicarParadoGoal(this));
		this.goalSelector.addGoal(2, new SeguirJogadorGoal(this, 1.1, 6.0F, 2.5F));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F) {
			@Override
			public boolean canUse() {
				return GatoEntity.this.getHumor() == ACORDADO && super.canUse();
			}
		});
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
			@Override
			public boolean canUse() {
				return GatoEntity.this.getHumor() == ACORDADO && super.canUse();
			}
		});
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel serverLevel) {
			this.tickServidor(serverLevel);
		}
	}

	private void tickServidor(ServerLevel level) {
		if (this.tickCount % 20 == 0) {
			this.garantirGatoUnico(level);
			if (this.isRemoved()) {
				return;
			}
		}

		// contrato aberto: o gato fica parado olhando para quem pediu; fecha sozinho depois de um tempo
		if (this.contratoTicks > 0 && --this.contratoTicks == 0) {
			this.stopTriggeredAnim(CONTROLLER, "contract_open");
		}
		if (this.contratoTicks == TICKS_CONTRATO_ABERTO - TICKS_ATE_DESENROLAR) {
			this.somDePapel();
		}
		if (this.seloTicks >= 0 && --this.seloTicks < 0) {
			this.efeitoDoSelo(level);
		}
		if (this.carimboTicks > 0 && --this.carimboTicks == 0) {
			this.stopTriggeredAnim(CONTROLLER, "contract_grant");
		}
		if (this.carimboTicks == TICKS_CARIMBO - TICKS_ATE_ENROLAR) {
			this.somDePapel();
		} else if (this.carimboTicks == TICKS_CARIMBO - TICKS_ATE_GUARDAR) {
			this.brilhar(1.6F);
		}

		boolean andando = this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 || !this.getNavigation().isDone();
		Player seguido = this.getJogadorSeguido();
		boolean chamado = seguido != null && !this.isSentado() && this.distanceToSqr(seguido) > 36.0;
		if (andando || chamado || this.contratoTicks > 0 || this.carimboTicks > 0) {
			this.paradoTicks = 0;
			this.sonoForcado = false;
		} else {
			this.paradoTicks++;
		}

		byte humor;
		if (this.paradoTicks > TICKS_PARA_DORMIR && (this.sonoForcado || level.isDarkOutside() || level.getNearestPlayer(this, 6.0) == null)) {
			humor = DORMINDO;
		} else if (this.paradoTicks > TICKS_PARA_PAO) {
			humor = PAO;
		} else {
			humor = ACORDADO;
		}
		if (humor != this.getHumor()) {
			if (this.getHumor() == DORMINDO) {
				this.acordandoTicks = TICKS_ACORDANDO;
			}
			this.setHumor(humor);
		} else if (this.acordandoTicks > 0) {
			this.acordandoTicks--;
		}
		this.tickSeisSete();
	}

	/** De vez em quando, parado e acordado, o gato faz o 67 (sem som). */
	private void tickSeisSete() {
		if (this.seisSeteTicks > 0) {
			if (--this.seisSeteTicks == 0) {
				this.stopTriggeredAnim(CONTROLLER, "six_seven");
			}
			return;
		}
		if (this.paradoTicks <= 1) {
			this.momentoDoSeisSete = this.random.nextFloat() < CHANCE_SEIS_SETE
				? Mth.randomBetweenInclusive(this.random, SEIS_SETE_DESDE, SEIS_SETE_ATE) : -1;
			return;
		}
		if (this.paradoTicks == this.momentoDoSeisSete && this.getHumor() == ACORDADO && !this.isOcupado()) {
			this.seisSeteTicks = TICKS_SEIS_SETE;
			this.triggerAnim(CONTROLLER, "six_seven");
		}
	}

	private void pararSeisSete() {
		if (this.seisSeteTicks > 0) {
			this.seisSeteTicks = 0;
			this.stopTriggeredAnim(CONTROLLER, "six_seven");
		}
	}

	/** Só pode existir um gato por mundo: o registrado no Overworld. Cópias somem sozinhas. */
	private void garantirGatoUnico(ServerLevel level) {
		ServerLevel overworld = level.getServer().overworld();
		UUID oficial = overworld.getAttached(ModAttachments.GATO_DO_MUNDO);
		if (oficial == null) {
			overworld.setAttached(ModAttachments.GATO_DO_MUNDO, this.getUUID());
		} else if (!oficial.equals(this.getUUID())) {
			level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5, this.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
			this.discard();
		}
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		this.acordar();
		if (player.isShiftKeyDown()) {
			boolean sentar = !this.isSentado();
			this.setSentado(sentar);
			this.getNavigation().stop();
			if (sentar) {
				this.seguindo = null;
				player.sendOverlayMessage(Component.translatable("message.gatocriativo.sentou"));
			} else {
				this.seguindo = player.getUUID();
				player.sendOverlayMessage(Component.translatable("message.gatocriativo.seguindo"));
			}
			this.brilhar(sentar ? 0.8F : 1.4F);
			return InteractionResult.SUCCESS_SERVER;
		}

		this.virarPara(player);
		if (player instanceof ServerPlayer serverPlayer) {
			Contratos.abrirMenu(serverPlayer, this);
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Tira o pergaminho do chapéu e fica segurando (até carimbar ou passar o tempo). */
	public void abrirContrato() {
		this.acordar();
		this.carimboTicks = 0;
		this.contratoTicks = TICKS_CONTRATO_ABERTO;
		this.getNavigation().stop();
		this.triggerAnim(CONTROLLER, "contract_open");
		this.brilhar(1.3F);
	}

	/** Guarda o pergaminho (o jogador fechou a tela). */
	public void fecharContrato() {
		if (this.contratoTicks > 0) {
			this.contratoTicks = 0;
			this.stopTriggeredAnim(CONTROLLER, "contract_open");
		}
	}

	/** Carimba com a barriga, solta faíscas e guarda o pergaminho no chapéu. */
	public void carimbarContrato() {
		this.acordar();
		this.contratoTicks = 0;
		this.carimboTicks = TICKS_CARIMBO;
		this.seloTicks = 9;
		this.getNavigation().stop();
		this.triggerAnim(CONTROLLER, "contract_grant");
	}

	private void virarPara(Player player) {
		double dx = player.getX() - this.getX();
		double dz = player.getZ() - this.getZ();
		float yaw = (float)(Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		this.setYRot(yaw);
		this.setYBodyRot(yaw);
		this.setYHeadRot(yaw);
		this.getNavigation().stop();
	}

	private void efeitoDoSelo(ServerLevel level) {
		double angulo = this.yBodyRot * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(angulo) * 0.6, fz = Mth.cos(angulo) * 0.6;
		level.sendParticles(ParticleTypes.WAX_ON, this.getX() + fx, this.getY() + 0.4, this.getZ() + fz, 20, 0.25, 0.2, 0.25, 0.4);
		this.playSound(SoundEvents.HONEYCOMB_WAX_ON, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 1.6, this.getZ(), 30, 0.3, 0.3, 0.3, 0.6);
	}

	// O gato mago não mia: fala por brilhos de ametista (magia), papel e cera, e só ronrona quando descansa.

	/** Brilho de magia. Tom 1,0 é o normal; acima disso fica mais agudo. */
	public void brilhar(float tom) {
		this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, tom);
	}

	private void somDePapel() {
		this.playSound(SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F);
	}

	/** O ronronado do gato do Minecraft (os gatos do jogo têm sons por variante, então vem do registro). */
	private static @Nullable SoundEvent ronronado() {
		return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace("entity.cat.purr"));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.getHumor() == ACORDADO ? SoundEvents.AMETHYST_BLOCK_CHIME : ronronado();
	}

	@Override
	public void playAmbientSound() {
		if (this.getHumor() == ACORDADO) {
			// um brilho baixinho, cada vez num tom
			this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 0.9F + this.random.nextFloat() * 0.6F);
			return;
		}
		SoundEvent som = ronronado();
		if (som != null) {
			this.playSound(som, 0.4F, 1.0F);
		}
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<GatoEntity>(CONTROLLER, 5, this::escolherAnimacao)
			.setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler<>())
			.triggerableAnim("contract_open", CONTRACT_OPEN)
			.triggerableAnim("contract_grant", CONTRACT_GRANT)
			.triggerableAnim("six_seven", SIX_SEVEN));
	}

	private PlayState escolherAnimacao(AnimationTest<GatoEntity> test) {
		byte humor = this.getHumor();
		if (humor != this.humorAnimado) {
			this.semTransicao = this.humorAnimado < 0;
			if (this.humorAnimado == DORMINDO) {
				this.acordarAte = this.tickCount + TICKS_ACORDANDO;
			}
			this.acordouPao = this.humorAnimado == DORMINDO && humor == PAO;
			this.humorAnimado = humor;
		}
		if (humor == DORMINDO) {
			return test.setAndContinue(this.semTransicao ? SLEEP_DIRETO : SLEEP);
		}
		if (humor == PAO) {
			return test.setAndContinue(this.semTransicao ? LOAF_DIRETO : this.acordouPao ? WAKE_LOAF : LOAF);
		}
		if (this.tickCount < this.acordarAte) {
			return test.setAndContinue(WAKE);
		}
		if (this.isSentado()) {
			return test.setAndContinue(SIT);
		}
		return test.setAndContinue(test.isMoving() ? WALK : IDLE);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}

	/** Mantém o gato parado enquanto está sentado, descansando ou com o contrato aberto. */
	static class FicarParadoGoal extends Goal {
		private final GatoEntity gato;

		FicarParadoGoal(GatoEntity gato) {
			this.gato = gato;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return this.gato.isOcupado() && !this.gato.isInWater();
		}

		@Override
		public void start() {
			this.gato.getNavigation().stop();
		}
	}
}
