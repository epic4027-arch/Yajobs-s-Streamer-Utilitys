package com.yajobs.tools;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.util.*;

/** Dünyada yere kurulan artırma sahnesi. Bloklar ve varlıklar sadece bu bilgisayarda vardır. */
public final class Showcase {
    public static final String[] THEMES = {"Cam Fanus", "Yılbaşı", "Karadelik", "Hazine Sandığı"};
    private static final Map<BlockPos, BlockState[]> blocks = new LinkedHashMap<>(); // {eski, bizim}
    private static final List<Entity> entities = new ArrayList<>();
    private static ClientWorld world;
    private static BlockPos base;
    private static Direction facing, right;
    private static ItemEntity prize;
    private static final ArmorStandEntity[] lines = new ArmorStandEntity[3];
    private static Entity santa, sleigh, deer1, deer2;
    private static long startAt, endAt, previewUntil;
    private static boolean wasRunning;
    private static int theme, nextId = -900000;

    public static void preview() { previewUntil = System.currentTimeMillis() + 14000; }

    public static void tick(MinecraftClient mc) {
        if (world != null && world != mc.world) forget(); // sunucu/boyut değişti
        if (mc.world == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        boolean preview = now < previewUntil;
        boolean running = State.mode == State.Mode.AUCTION || (preview && previewUntil - now > 6000);
        if (running && !wasRunning) build(mc, now);
        if (!running && wasRunning) endAt = now;
        wasRunning = running;
        if (world == null) return;
        boolean sold = !running && now - endAt < 6000 && (preview || State.leader != null);
        if (!running && !sold) { clear(); return; }
        // Sunucu olmayan bloklara basmanı hile sanmasın: yaklaşınca sahne kalkar
        for (BlockPos p : blocks.keySet())
            if (mc.player.squaredDistanceTo(Vec3d.ofCenter(p)) < 4 && !blocks.get(p)[1].isOf(Blocks.SNOW)) {
                clear();
                State.info("Sahneye çok yaklaştın, kaldırıldı.");
                return;
            }
        animate(mc, now, sold, preview);
    }

    private static BlockPos at(int side, int up, int depth) {
        return base.offset(right, side).offset(facing, depth).up(up);
    }

    private static void block(int side, int up, int depth, BlockState state) {
        BlockPos p = at(side, up, depth);
        BlockState old = world.getBlockState(p);
        if (!old.isAir() || blocks.containsKey(p)) return; // gerçek bloklara dokunma
        blocks.put(p, new BlockState[]{old, state});
        world.setBlockState(p, state, 18);
    }

    private static <T extends Entity> T spawn(T e, Vec3d pos) {
        e.setId(nextId--);
        e.setPosition(pos.x, pos.y, pos.z);
        e.setNoGravity(true);
        world.addEntity(e);
        entities.add(e);
        return e;
    }

    private static Vec3d point(double side, double up, double depth) {
        return Vec3d.ofBottomCenter(base).add(
                right.getOffsetX() * side + facing.getOffsetX() * depth, up,
                right.getOffsetZ() * side + facing.getOffsetZ() * depth);
    }

    private static void build(MinecraftClient mc, long now) {
        clear();
        world = mc.world;
        theme = Math.floorMod(Config.INSTANCE.theme, THEMES.length);
        startAt = now;
        facing = mc.player.getHorizontalFacing();
        right = facing.rotateYClockwise();
        base = mc.player.getBlockPos().offset(facing, 6);
        for (int i = 0; i < 6 && world.getBlockState(base.down()).isAir(); i++) base = base.down();

        Item item = Registries.ITEM.get(Identifier.of(Config.INSTANCE.auctionItem));
        ItemStack hand = mc.player.getMainHandStack();
        ItemStack stack = hand.isOf(item) ? hand.copy() : new ItemStack(item);

        if (theme == 0) { // cam fanus
            block(0, 0, 0, Blocks.QUARTZ_PILLAR.getDefaultState());
            block(0, 1, 0, Blocks.GLASS.getDefaultState());
            for (int s = -1; s <= 1; s += 2) {
                block(s, 0, 0, Blocks.GOLD_BLOCK.getDefaultState());
                block(s * 2, 0, 0, Blocks.SEA_LANTERN.getDefaultState());
            }
        } else if (theme == 1) { // yılbaşı
            block(0, 0, 0, Blocks.QUARTZ_BLOCK.getDefaultState());
            for (int s = -4; s <= 4; s += 8) {
                block(s, 0, 1, Blocks.SPRUCE_LOG.getDefaultState());
                for (int y = 1; y <= 4; y++) {
                    int r = y <= 2 ? 1 : 0;
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++)
                            block(s + dx, y, 1 + dz, Blocks.SPRUCE_LEAVES.getDefaultState());
                }
                block(s, 5, 1, Blocks.GLOWSTONE.getDefaultState());
                block(s / 2, 0, 0, Blocks.REDSTONE_BLOCK.getDefaultState()); // hediye kutuları
            }
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -2; dz <= 3; dz++)
                    if (!world.getBlockState(at(dx, -1, dz)).isAir())
                        block(dx, 0, dz, Blocks.SNOW.getDefaultState());
        } else if (theme == 2) { // karadelik: oyuncuya bakan dikey disk
            for (int dx = -3; dx <= 3; dx++)
                for (int y = 0; y <= 6; y++) {
                    double d = Math.sqrt(dx * dx + (y - 3) * (y - 3));
                    if (d <= 2.3) block(dx, y, 1, Blocks.BLACK_CONCRETE.getDefaultState());
                    else if (d <= 3.2) block(dx, y, 1, Blocks.CRYING_OBSIDIAN.getDefaultState());
                }
        } else { // hazine sandığı
            block(0, 0, 0, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing.getOpposite()));
            for (int s = -1; s <= 1; s += 2) {
                block(s, 0, 0, Blocks.GOLD_BLOCK.getDefaultState());
                block(s, 0, 1, Blocks.RAW_GOLD_BLOCK.getDefaultState());
                block(s * 2, 0, 0, Blocks.LANTERN.getDefaultState());
            }
            block(0, 0, 1, Blocks.GOLD_BLOCK.getDefaultState());
        }

        prize = spawn(new ItemEntity(world, 0, 0, 0, stack), point(0, 1.3, 0));
        for (int i = 0; i < lines.length; i++) {
            ArmorStandEntity a = spawn(new ArmorStandEntity(world, 0, 0, 0), point(0, (theme == 2 ? 4.7 : 0.7) - i * 0.28, -0.4));
            a.setInvisible(true);
            a.setCustomNameVisible(true);
            lines[i] = a;
        }
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static void move(Entity e, Vec3d p) {
        if (e == null) return;
        e.setPosition(p.x, p.y, p.z);
        e.setVelocity(Vec3d.ZERO);
    }

    private static void particle(MinecraftClient mc, net.minecraft.particle.ParticleEffect type, Vec3d p, Vec3d v) {
        mc.particleManager.addParticle(type, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static void animate(MinecraftClient mc, long now, boolean sold, boolean preview) {
        double age = (now - startAt) / 1000.0, t = sold ? (now - endAt) / 1000.0 : 0;
        Random r = new Random();
        Vec3d home = point(0, (theme == 2 ? 3.2 : 1.3) + Math.sin(age * 2) * 0.08, theme == 2 ? 0.3 : 0);
        Vec3d pos;
        // Eşya senden sahneye uçar
        Vec3d from = mc.player.getEyePos().add(0, -0.5, 0);
        double in = ease(age / 1.4);
        pos = from.lerp(home, in).add(0, Math.sin(in * Math.PI) * 1.2, 0);
        if (theme == 2 && age < 2.5) { // sarmal çizerek deliğe
            double s = 1 - ease(age / 2.5), a = age * 6;
            pos = pos.add(right.getOffsetX() * Math.cos(a) * s * 2, Math.sin(a) * s * 2, right.getOffsetZ() * Math.cos(a) * s * 2);
        }

        if (sold && theme == 1) pos = santaStep(home, t);
        else if (sold) pos = home.lerp(from, ease((t - 0.6) / 1.6));

        if (theme == 2) {
            for (int i = 0; i < 6; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                Vec3d p = point(Math.cos(a) * 3, 3.5 + Math.sin(a) * 3, 0.4);
                particle(mc, ParticleTypes.REVERSE_PORTAL, p, point(0, 3.5, 0.4).subtract(p).multiply(0.04));
            }
            // El: delikten uzanıp eşyayı tutar, satışta geri çeker
            if (age > 2) {
                Vec3d root = point(0, 2.4, 0.6), tip = pos.add(0, -0.25, 0);
                for (int i = 0; i <= 10; i++)
                    particle(mc, ParticleTypes.REVERSE_PORTAL, root.lerp(tip, i / 10.0), Vec3d.ZERO);
                for (int f = -2; f <= 2; f++)
                    particle(mc, ParticleTypes.SOUL_FIRE_FLAME,
                            tip.add(right.getOffsetX() * f * 0.18, 0.35, right.getOffsetZ() * f * 0.18), Vec3d.ZERO);
            }
        } else if (theme == 1) {
            for (int i = 0; i < 8; i++)
                particle(mc, ParticleTypes.SNOWFLAKE,
                        point(r.nextDouble() * 12 - 6, 5 + r.nextDouble(), r.nextDouble() * 6 - 3), new Vec3d(0, -0.05, 0));
        } else {
            particle(mc, theme == 3 ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD,
                    point(r.nextDouble() - 0.5, 1 + r.nextDouble(), 0), new Vec3d(0, 0.02, 0));
        }
        if (sold)
            for (int i = 0; i < 5; i++)
                particle(mc, ParticleTypes.FIREWORK, point(0, 2.5, 0),
                        new Vec3d(r.nextGaussian() * 0.1, r.nextDouble() * 0.15, r.nextGaussian() * 0.1));
        move(prize, pos);

        long sec = preview ? Math.max(0, (previewUntil - 6000 - now) / 1000) : State.secondsLeft();
        String who = preview ? "Void" : State.leader;
        long bid = preview ? 2_500_000 : State.highest;
        lines[0].setCustomName(Text.literal(sold ? "§a§lSATILDI!" : (sec <= 10 ? "§c§l" : "§f§l") + String.format("%02d:%02d", sec / 60, sec % 60)));
        lines[1].setCustomName(Text.literal(who == null ? "§7Teklif yok" : "§b" + who));
        lines[2].setCustomName(Text.literal(who == null ? "§7-" : "§e" + Profit.money(bid)));
    }

    private static Entity create(EntityType<?> type, Vec3d p) {
        Entity e = type.create(world, SpawnReason.COMMAND);
        return e == null ? null : spawn(e, p);
    }

    private static ItemStack red(Item item) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0xD81E2C));
        return s;
    }

    /** Noel Baba iner (0-2 sn), eşyayı alır, geyikleriyle uçup gider. */
    private static Vec3d santaStep(Vec3d home, double t) {
        Vec3d sky = point(14, 12, 2), away = point(-18, 14, 4), stop = home.add(0, -0.4, 0);
        Vec3d p = t < 2.4 ? sky.lerp(stop, ease(t / 2)) : stop.lerp(away, ease((t - 2.4) / 2.6));
        if (santa == null) {
            ArmorStandEntity a = spawn(new ArmorStandEntity(world, 0, 0, 0), p);
            a.equipStack(EquipmentSlot.HEAD, red(Items.LEATHER_HELMET));
            a.equipStack(EquipmentSlot.CHEST, red(Items.LEATHER_CHESTPLATE));
            a.equipStack(EquipmentSlot.LEGS, red(Items.LEATHER_LEGGINGS));
            a.equipStack(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            a.setCustomName(Text.literal("§c§lNoel Baba"));
            a.setCustomNameVisible(true);
            a.setInvisible(true);
            santa = a;
            sleigh = create(EntityType.SPRUCE_BOAT, p);
            deer1 = create(EntityType.HORSE, p);
            deer2 = create(EntityType.HORSE, p);
        }
        double lx = -right.getOffsetX(), lz = -right.getOffsetZ(); // uçuş yönü
        float yaw = (float) Math.toDegrees(Math.atan2(-lx, lz));
        move(santa, p);
        move(sleigh, p.add(0, -0.3, 0));
        move(deer1, p.add(lx * 2.2, 0, lz * 2.2));
        move(deer2, p.add(lx * 4, 0.3, lz * 4));
        for (Entity e : new Entity[]{santa, sleigh, deer1, deer2}) {
            if (e == null) continue;
            e.setYaw(yaw);
            if (e instanceof LivingEntity living) { living.setBodyYaw(yaw); living.setHeadYaw(yaw); }
        }
        return t < 2 ? home : p.add(0, 2.2, 0);
    }

    public static void clear() {
        if (world != null) {
            entities.forEach(e -> world.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED));
            blocks.forEach((pos, s) -> {
                if (world.getBlockState(pos).isOf(s[1].getBlock())) world.setBlockState(pos, s[0], 18);
            });
        }
        forget();
    }

    private static void forget() {
        entities.clear();
        blocks.clear();
        world = null;
        prize = null;
        santa = sleigh = deer1 = deer2 = null;
    }
}
