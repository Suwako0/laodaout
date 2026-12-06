package com.suwako.laodaout;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Laodaout —— 一个只做一件事的模组。
 *
 * <p>玩家因摔落伤害死亡时，在其死亡坐标播放 {@code laodaout:manbaout}。
 * 判定完全走原版伤害标签 {@link DamageTypeTags#IS_FALL}，因此普通的
 * {@code minecraft:fall}、石笋、以及数据包自定义但挂了该标签的伤害都算数，
 * 而末影珍珠、虚空这类伤害不会触发。</p>
 */
@Mod(Laodaout.MOD_ID)
public final class Laodaout {

    public static final String MOD_ID = "laodaout";

    /** 死亡音效的可听半径（格）。死亡点往往是“事后才想去看一眼”的地方，给宽一点。 */
    private static final float SOUND_RANGE = 64.0F;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);

    /**
     * 定距（fixed range）音效：可听距离与传入的 volume 无关，始终是 {@link #SOUND_RANGE}。
     * 这样 playSound 用 volume = 1.0 就能保持正常响度，不至于为了传得更远把音量放大四倍。
     *
     * <p>字段类型写成 {@link Supplier} 而不是 RegistryObject / DeferredHolder，
     * 免得跟着注册表实现的类型签名来回改。</p>
     */
    public static final Supplier<SoundEvent> MANBAOUT = SOUND_EVENTS.register("manbaout",
            () -> SoundEvent.createFixedRangeEvent(
                    new ResourceLocation(MOD_ID, "manbaout"), SOUND_RANGE));

    public Laodaout() {
        SOUND_EVENTS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(Laodaout::onLivingDeath);
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!event.getSource().is(DamageTypeTags.IS_FALL)) {
            return;
        }
        // die() 在客户端也可能被走到，只有服务端才发包。
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // 以 null 作为“排除的玩家”，声音会广播给半径内所有玩家；
        // 位置用尸体坐标，不受掉落物/死亡动画影响。
        level.playSound(null,
                player.getX(), player.getY(), player.getZ(),
                MANBAOUT.get(), SoundSource.PLAYERS,
                1.0F, 1.0F);
    }
}
