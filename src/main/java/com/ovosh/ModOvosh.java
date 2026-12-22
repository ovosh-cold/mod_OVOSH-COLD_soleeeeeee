package com.ovosh;

import net.fabricmc.api.ModInitializer;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

public class ModOvosh implements ModInitializer {
    public static final String MOD_ID = "mod_ovosh";

    // Шприцы
    public static final Item SYRINGE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "syringe"),
            new Item(new Item.Settings())
    );

    public static final Item SYRINGE_SOLE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "syringe_sole"),
            new SyringeSoleItem(new Item.Settings().maxCount(16))
    );

    // Базилик (блок + предмет)
    public static final Block BASIL_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(MOD_ID, "basil"),
            new BasilBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.DARK_GREEN)
                    .noCollision()
                    .ticksRandomly()
                    .breakInstantly()
                    .sounds(BlockSoundGroup.CROP)
                    .pistonBehavior(PistonBehavior.DESTROY))
    );

    public static final Item BASIL_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "basil"),
            new BlockItem(BASIL_BLOCK, new Item.Settings())
    );

    // УВ-лампа с фиолетовым свечением (luminance = 15) и ускорением роста ниже по вертикали
    public static final Block UV_LAMP_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(MOD_ID, "uv_lamp"),
            new UvLampBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PURPLE)
                    .strength(1.5f)
                    .luminance(state -> 15)
                    .ticksRandomly()
                    .sounds(BlockSoundGroup.GLASS))
    );

    public static final Item UV_LAMP_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "uv_lamp"),
            new BlockItem(UV_LAMP_BLOCK, new Item.Settings())
    );

    @Override
    public void onInitialize() {
        // Регистрация выполнена в статических полях выше.
        // При необходимости сверь названия методов под актуальные маппинги Minecraft 26.2.
    }

    public static class SyringeSoleItem extends Item {
        public SyringeSoleItem(Settings settings) {
            super(settings);
        }

        @Override
        public ActionResult use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient()) {
                // Урон на 1 сердце (2.0f) и откид назад
                user.damage(world.getDamageSources().generic(), 2.0f);
                Vec3d look = user.getRotationVector();
                user.addVelocity(-look.x * 1.2, 0.45, -look.z * 1.2);
                user.velocityModified = true;
                if (!user.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }

        @Override
        public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
            if (!user.getEntityWorld().isClient()) {
                // Урон на 1 сердце (2.0f) цели и откид назад от пользователя
                entity.damage(user.getEntityWorld().getDamageSources().playerAttack(user), 2.0f);
                Vec3d knockDir = entity.getEntityPos().subtract(user.getEntityPos()).normalize();
                entity.addVelocity(knockDir.x * 1.2, 0.45, knockDir.z * 1.2);
                entity.velocityModified = true;
                if (!user.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }
    }

    public static class BasilBlock extends Block {
        public BasilBlock(Settings settings) {
            super(settings);
        }

        @Override
        public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            super.randomTick(state, world, pos, random);
        }
    }

    public static class UvLampBlock extends Block {
        // Ярко-фиолетовый цвет (0xA020F0) для частиц УФ-света
        private static final DustParticleEffect PURPLE_UV_PARTICLE =
                new DustParticleEffect(0xA020F0, 1.15f);

        public UvLampBlock(Settings settings) {
            super(settings);
        }

        @Override
        public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
            // Визуальный фиолетовый УФ-свет и частицы под лампой
            if (random.nextInt(2) == 0) {
                double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
                double y = pos.getY() - 0.1 - random.nextDouble() * 0.8;
                double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
                world.addParticleClient(PURPLE_UV_PARTICLE, x, y, z, 0.0, -0.02, 0.0);
            }
        }

        @Override
        public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            // Ускорение роста растений/посевов/базилика ниже лампы по вертикали (независимо от высоты Y)
            int minY = world.getBottomY();
            for (int y = pos.getY() - 1; y >= minY; y--) {
                BlockPos targetPos = new BlockPos(pos.getX(), y, pos.getZ());
                BlockState targetState = world.getBlockState(targetPos);

                if (targetState.isAir()) {
                    continue;
                }

                Block targetBlock = targetState.getBlock();
                if (targetBlock instanceof CropBlock || targetBlock instanceof Fertilizable || targetBlock instanceof BasilBlock) {
                    if (targetBlock instanceof Fertilizable fertilizable && fertilizable.isFertilizable(world, targetPos, targetState)) {
                        if (fertilizable.canGrow(world, random, targetPos, targetState)) {
                            fertilizable.grow(world, random, targetPos, targetState);
                        }
                    }
                    targetState.randomTick(world, targetPos, random);

                    // Фиолетовые частицы в точке ускоренного роста
                    world.spawnParticles(
                            PURPLE_UV_PARTICLE,
                            targetPos.getX() + 0.5,
                            targetPos.getY() + 0.4,
                            targetPos.getZ() + 0.5,
                            4,
                            0.25,
                            0.2,
                            0.25,
                            0.01
                    );
                }
            }
        }
    }
}
