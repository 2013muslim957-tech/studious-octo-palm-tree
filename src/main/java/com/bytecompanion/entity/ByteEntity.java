package com.bytecompanion.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.NonNullList;

public class ByteEntity extends Animal {
    public enum CommandMode { FOLLOW, STAY, GUARD, MINING }
    private CommandMode commandMode = CommandMode.FOLLOW;
    private final NonNullList<ItemStack> byteInventory = NonNullList.withSize(9, ItemStack.EMPTY);
    private int miningCooldown = 0;
    private int pickupCooldown = 0;
    private int giftCooldown = 0;

    public CommandMode getCommandMode() { return commandMode; }
    public void setCommandMode(CommandMode mode) {
        this.commandMode = mode;
        this.getNavigation().stop();
    }

    public ByteEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.2D));
        goalSelector.addGoal(2, new FollowPlayerGoal(this, 1.15D, 3.0F, 12.0F));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(4, new ByteWanderGoal(this, 0.85D));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new GuardTargetGoal(this));
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (miningCooldown > 0) miningCooldown--;
        if (pickupCooldown > 0) pickupCooldown--;
        if (giftCooldown > 0) giftCooldown--;
        if (pickupCooldown == 0) { collectNearbyItems(); pickupCooldown = 10; }
        if (commandMode == CommandMode.MINING && miningCooldown == 0) mineNearbyBlock();
    }

    private void collectNearbyItems() {
        for (ItemEntity itemEntity : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(2.5))) {
            if (!itemEntity.isAlive() || itemEntity.getItem().isEmpty()) continue;
            ItemStack remaining = insertIntoInventory(itemEntity.getItem());
            if (remaining.isEmpty()) itemEntity.discard();
            else itemEntity.setItem(remaining);
        }
    }

    private ItemStack insertIntoInventory(ItemStack incoming) {
        ItemStack remainder = incoming.copy();
        for (ItemStack slot : byteInventory) {
            if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, remainder) && slot.getCount() < slot.getMaxStackSize()) {
                int moved = Math.min(remainder.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved); remainder.shrink(moved);
                if (remainder.isEmpty()) return ItemStack.EMPTY;
            }
        }
        for (int i = 0; i < byteInventory.size(); i++) {
            if (byteInventory.get(i).isEmpty()) {
                int moved = Math.min(remainder.getCount(), remainder.getMaxStackSize());
                ItemStack placed = remainder.copy(); placed.setCount(moved);
                byteInventory.set(i, placed); remainder.shrink(moved);
                if (remainder.isEmpty()) return ItemStack.EMPTY;
            }
        }
        return remainder;
    }

    private void mineNearbyBlock() {
        if (!(level() instanceof ServerLevel serverLevel) || !(getMainHandItem().getItem() instanceof PickaxeItem)) return;
        BlockPos origin = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-5, -2, -5), origin.offset(5, 2, 5))) {
            BlockState state = serverLevel.getBlockState(pos);
            if (!isMineable(state)) continue;
            double distance = pos.distToCenterSqr(getX(), getY(), getZ());
            if (distance < bestDistance) { bestDistance = distance; best = pos.immutable(); }
        }
        if (best == null) { miningCooldown = 40; return; }
        if (bestDistance > 5.0D) {
            getNavigation().moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 1.0D);
            miningCooldown = 20;
        } else {
            if (serverLevel.destroyBlock(best, true, this)) miningCooldown = 12;
            else miningCooldown = 40;
        }
    }

    private boolean isMineable(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE) || state.is(Blocks.COAL_ORE)
                || state.is(Blocks.DEEPSLATE_COAL_ORE) || state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)
                || state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)
                || state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)
                || state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE);
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (held.getItem() instanceof ArmorItem armor) {
                EquipmentSlot slot = armor.getEquipmentSlot();
                ItemStack old = getItemBySlot(slot);
                setItemSlot(slot, held.copyWithCount(1));
                if (!player.getAbilities().instabuild) held.shrink(1);
                if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
                serverPlayer.sendSystemMessage(Component.literal("Чепушило надел: " + slot.getName() + "."));
                return InteractionResult.CONSUME;
            }
            if (held.getItem() instanceof SwordItem || held.getItem() instanceof PickaxeItem) {
                ItemStack old = getMainHandItem();
                setItemSlot(EquipmentSlot.MAINHAND, held.copyWithCount(1));
                if (!player.getAbilities().instabuild) held.shrink(1);
                if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
                serverPlayer.sendSystemMessage(Component.literal(held.getItem() instanceof PickaxeItem
                        ? "Чепушило взял кирку. Используй R → Добывай ресурсы." : "Чепушило вооружился мечом!"));
                return InteractionResult.CONSUME;
            }
            if (held.is(Items.BREAD) || held.is(Items.COOKED_BEEF) || held.is(Items.GOLDEN_CARROT)) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                heal(4.0F);
                serverPlayer.sendSystemMessage(Component.literal("Чепушило: Спасибо за еду!"));
                return InteractionResult.CONSUME;
            }
            if (held.isEmpty()) {
                serverPlayer.sendSystemMessage(Component.literal(getInventorySummary()));
                return InteractionResult.SUCCESS;
            }
            ItemStack remainder = insertIntoInventory(held);
            int moved = held.getCount() - remainder.getCount();
            if (moved > 0) {
                if (!player.getAbilities().instabuild) held.shrink(moved);
                serverPlayer.sendSystemMessage(Component.literal("Чепушило положил предметы в свой инвентарь. " + getInventorySummary()));
                return InteractionResult.CONSUME;
            }
            serverPlayer.sendSystemMessage(Component.literal("Инвентарь Чепушилы заполнен!"));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    public String getInventorySummary() {
        StringBuilder text = new StringBuilder("Инвентарь Чепушилы: ");
        boolean any = false;
        for (int i = 0; i < byteInventory.size(); i++) {
            ItemStack stack = byteInventory.get(i);
            if (!stack.isEmpty()) { if (any) text.append(", "); text.append(stack.getCount()).append("x ").append(stack.getHoverName().getString()); any = true; }
        }
        if (!any) text.append("пусто");
        text.append(". Оружие: ").append(getMainHandItem().isEmpty() ? "нет" : getMainHandItem().getHoverName().getString());
        return text.toString();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("ByteCommandMode", commandMode.name());
        ListTag items = new ListTag();
        for (int i = 0; i < byteInventory.size(); i++) {
            if (!byteInventory.get(i).isEmpty()) {
                CompoundTag itemTag = new CompoundTag(); itemTag.putInt("Slot", i);
                items.add(byteInventory.get(i).save(itemTag));
            }
        }
        tag.put("ByteInventory", items);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try { commandMode = CommandMode.valueOf(tag.getString("ByteCommandMode")); }
        catch (IllegalArgumentException ignored) { commandMode = CommandMode.FOLLOW; }
        for (int i = 0; i < byteInventory.size(); i++) byteInventory.set(i, ItemStack.EMPTY);
        ListTag items = tag.getList("ByteInventory", 10);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i); int slot = itemTag.getInt("Slot");
            if (slot >= 0 && slot < byteInventory.size()) byteInventory.set(slot, ItemStack.of(itemTag));
        }
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.BREAD) || stack.is(Items.COOKED_BEEF) || stack.is(Items.GOLDEN_CARROT); }
    @Override public ByteEntity getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    private static class FollowPlayerGoal extends Goal {
        private final ByteEntity mob; private final double speed; private final float startDistance, stopDistance; private Player target;
        FollowPlayerGoal(ByteEntity mob, double speed, float startDistance, float stopDistance) { this.mob=mob; this.speed=speed; this.startDistance=startDistance; this.stopDistance=stopDistance; }
        @Override public boolean canUse() {
            if (mob.getCommandMode() == CommandMode.STAY || mob.getCommandMode() == CommandMode.MINING) return false;
            Player p = mob.level().getNearestPlayer(mob, stopDistance);
            if (p == null || p.isSpectator()) return false;
            target=p; return mob.distanceToSqr(p) > startDistance * startDistance;
        }
        @Override public boolean canContinueToUse() { return mob.getCommandMode() != CommandMode.STAY && mob.getCommandMode() != CommandMode.MINING && target != null && target.isAlive() && mob.distanceToSqr(target) > 2.25D; }
        @Override public void tick() { if (target != null) mob.getNavigation().moveTo(target, speed); }
    }
    private static class ByteWanderGoal extends WaterAvoidingRandomStrollGoal {
        private final ByteEntity byteEntity;
        ByteWanderGoal(ByteEntity mob, double speed) { super(mob, speed); byteEntity=mob; }
        @Override public boolean canUse() { return byteEntity.getCommandMode() != CommandMode.STAY && byteEntity.getCommandMode() != CommandMode.MINING && super.canUse(); }
    }
    private static class GuardTargetGoal extends NearestAttackableTargetGoal<Monster> {
        private final ByteEntity byteEntity;
        GuardTargetGoal(ByteEntity mob) { super(mob, Monster.class, true); byteEntity=mob; }
        @Override public boolean canUse() { return byteEntity.getCommandMode() == CommandMode.GUARD && super.canUse(); }
        @Override public boolean canContinueToUse() { return byteEntity.getCommandMode() == CommandMode.GUARD && super.canContinueToUse(); }
    }
}
