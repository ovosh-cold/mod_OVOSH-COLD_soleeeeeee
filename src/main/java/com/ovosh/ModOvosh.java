package com.ovosh;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public class ModOvosh implements ModInitializer {
    public static final String MOD_ID = "mod_ovosh";

    public static final Item SYRINGE = Registry.register(
            BuiltInRegistries.ITEM,
            id("syringe"),
            new Item(new Item.Properties())
    );

    public static final Item SYRINGE_SOLE = Registry.register(
            BuiltInRegistries.ITEM,
            id("syringe_sole"),
            new SyringeSoleItem(new Item.Properties().stacksTo(16))
    );

    public static final Block BASIL_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            id("basil"),
            new BasilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .noCollision()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.CROP)
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final Item BASIL_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            id("basil"),
            new BlockItem(BASIL_BLOCK, new Item.Properties())
    );

    public static final Block UV_LAMP_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            id("uv_lamp"),
            new UvLampBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5f)
                    .lightLevel(state -> 15)
                    .randomTicks()
                    .sound(SoundType.GLASS))
    );

    public static final Item UV_LAMP_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            id("uv_lamp"),
            new BlockItem(UV_LAMP_BLOCK, new Item.Properties())
    );

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
    }

    public static class SyringeSoleItem extends Item {
        public SyringeSoleItem(Properties settings) {
            super(settings);
        }

        @Override
        public InteractionResult use(Level world, Player user, InteractionHand hand) {
            ItemStack stack = user.getItemInHand(hand);
            if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
                user.hurtServer(serverLevel, world.damageSources().generic(), 2.0f);
                Vec3 look = user.getLookAngle();
                user.push(-look.x * 1.2, 0.45, -look.z * 1.2);
                user.hurtMarked = true;
                if (!user.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
            if (!user.level().isClientSide() && user.level() instanceof ServerLevel serverLevel) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(user), 2.0f);
                Vec3 knockDir = entity.position().subtract(user.position()).normalize();
                entity.push(knockDir.x * 1.2, 0.45, knockDir.z * 1.2);
                entity.hurtMarked = true;
                if (!user.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class BasilBlock extends Block {
        public BasilBlock(Properties settings) {
            super(settings);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
            super.randomTick(state, world, pos, random);
        }
    }

    public static class UvLampBlock extends Block {
        private static final DustParticleOptions PURPLE_UV_PARTICLE =
                new DustParticleOptions(0xA020F0, 1.15f);

        public UvLampBlock(Properties settings) {
            super(settings);
        }

        @Override
        public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
            if (random.nextInt(2) == 0) {
                double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
                double y = pos.getY() - 0.1 - random.nextDouble() * 0.8;
                double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
                world.addParticle(PURPLE_UV_PARTICLE, x, y, z, 0.0, -0.02, 0.0);
            }
        }

        @Override
        public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
            int minY = world.getMinY();
            for (int y = pos.getY() - 1; y >= minY; y--) {
                BlockPos targetPos = new BlockPos(pos.getX(), y, pos.getZ());
                BlockState targetState = world.getBlockState(targetPos);

                if (targetState.isAir()) {
                    continue;
                }

                Block targetBlock = targetState.getBlock();
                if (targetBlock instanceof CropBlock || targetBlock instanceof BonemealableBlock || targetBlock instanceof BasilBlock) {
                    if (targetBlock instanceof BonemealableBlock bonemealable && bonemealable.isValidBonemealTarget(world, targetPos, targetState)) {
                        if (bonemealable.isBonemealSuccess(world, random, targetPos, targetState)) {
                            bonemealable.performBonemeal(world, random, targetPos, targetState);
                        }
                    }
                    targetState.randomTick(world, targetPos, random);

                    world.sendParticles(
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



