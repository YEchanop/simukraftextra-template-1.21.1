package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.network.TradeRequestNotificationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FeedingService {
    public static final double FULL_HUNGER = 20.0D;
    public static final int FEED_RANGE = 64;

    public static FeedResult feedAllNearbyNpcs(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return new FeedResult(0, 0, 0, 0);
        }
        
        UUID cityId = cityOpt.get().cityId();
        List<SimuKraftCompat.CitizenInfo> citizens = SimuKraftCompat.listCitizensByCity(level, cityId);
        
        List<MobWithHunger> mobList = new ArrayList<>();
        int totalMobs = 0;
        
        for (SimuKraftCompat.CitizenInfo citizen : citizens) {
            Mob mob = SimuKraftCompat.findCitizenEntity(level, citizen.uuid());
            if (mob != null && mob.isAlive()) {
                totalMobs++;
                double currentHunger = SimuKraftCompat.getHungerValue(mob);
                double maxHunger = getMaxHunger(mob);
                mobList.add(new MobWithHunger(mob, currentHunger, maxHunger));
            }
        }
        
        mobList.sort(Comparator.comparingDouble(MobWithHunger::currentHunger));
        
        int foodCount = 0;
        int npcCount = 0;
        int alreadyFullCount = 0;
        Inventory playerInventory = player.getInventory();

        for (MobWithHunger entry : mobList) {
            Mob mob = entry.mob();
            double currentHunger = entry.currentHunger();
            double maxHunger = entry.maxHunger();
            
            if (currentHunger >= maxHunger) {
                alreadyFullCount++;
                continue;
            }

            ItemStack foodStack = findFoodInInventory(playerInventory);
            if (foodStack.isEmpty()) {
                break;
            }

            FoodProperties foodProperties = getFoodProperties(mob, foodStack);
            if (foodProperties != null && foodProperties.nutrition() > 0) {
                int nutrition = foodProperties.nutrition();
                double newHunger = Math.min(maxHunger, currentHunger + nutrition);
                if (newHunger > currentHunger) {
                    setMobHunger(level, mob, newHunger, foodStack);
                    foodStack.shrink(1);
                    foodCount++;
                    npcCount++;
                }
            }
        }

        return new FeedResult(foodCount, npcCount, alreadyFullCount, totalMobs);
    }
    
    private record MobWithHunger(Mob mob, double currentHunger, double maxHunger) {}
    
    private static FoodProperties getFoodProperties(Mob mob, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        try {
            return stack.getFoodProperties(mob);
        } catch (RuntimeException e) {
            SimUKraftExtra.LOGGER.warn("Failed to read food properties from {}", stack.getItem().toString(), e);
            return null;
        }
    }

    private static ItemStack findFoodInInventory(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                FoodProperties foodProperties = getFoodProperties(null, stack);
                if (foodProperties != null && foodProperties.nutrition() > 0) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static double getMaxHunger(Mob mob) {
        try {
            java.lang.reflect.Field defaultHunger = mob.getClass().getDeclaredField("DEFAULT_HUNGER");
            defaultHunger.setAccessible(true);
            return defaultHunger.getDouble(null);
        } catch (Exception e) {
            try {
                return mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            } catch (Exception ex) {
                return FULL_HUNGER;
            }
        }
    }

    private static void setMobHunger(ServerLevel level, Mob mob, double hunger, ItemStack foodStack) {
        SimuKraftCompat.setHungerAndSync(level, mob, hunger);
        level.playSound(null, mob.blockPosition(), 
            net.minecraft.sounds.SoundEvents.GENERIC_EAT, 
            net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, 1.0F);
    }

    public static class FeedResult {
        private final int foodCount;
        private final int npcCount;
        private final int alreadyFullCount;
        private final int totalMobs;

        public FeedResult(int foodCount, int npcCount, int alreadyFullCount, int totalMobs) {
            this.foodCount = foodCount;
            this.npcCount = npcCount;
            this.alreadyFullCount = alreadyFullCount;
            this.totalMobs = totalMobs;
        }

        public int getFoodCount() {
            return foodCount;
        }

        public int getNpcCount() {
            return npcCount;
        }

        public int getAlreadyFullCount() {
            return alreadyFullCount;
        }

        public int getTotalMobs() {
            return totalMobs;
        }

        public boolean allAlreadyFull() {
            return totalMobs > 0 && alreadyFullCount == totalMobs;
        }
    }

    public static NpcListResult getNpcListInCity(ServerPlayer player) {
        List<NpcListPacket.NpcInfo> npcList = new ArrayList<>();
        String cityName = "";
        int totalCitizens = 0;
        boolean hasPermission = false;
        
        ServerLevel level = player.serverLevel();
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        
        if (cityOpt.isPresent()) {
            SimuKraftCompat.CityInfo city = cityOpt.get();
            cityName = city.cityName();
            
            hasPermission = SimuKraftCompat.hasMemberPermission(level, city.cityId(), player.getUUID());
            
            List<SimuKraftCompat.CitizenInfo> citizens = SimuKraftCompat.listCitizensByCity(level, city.cityId());
            totalCitizens = citizens.size();
            
            for (SimuKraftCompat.CitizenInfo citizen : citizens) {
                Mob mob = SimuKraftCompat.findCitizenEntity(level, citizen.uuid());
                if (mob != null && mob.isAlive()) {
                    double currentHunger = SimuKraftCompat.getHungerValue(mob);
                    double maxHunger = getMaxHunger(mob);
                    
                    npcList.add(new NpcListPacket.NpcInfo(
                        citizen.uuid(),
                        citizen.name(),
                        currentHunger,
                        maxHunger,
                        citizen.jobType(),
                        citizen.jobId(),
                        citizen.jobName(),
                        citizen.health(),
                        citizen.happiness(),
                        citizen.workStatus(),
                        citizen.gender(),
                        citizen.age(),
                        citizen.lifespan(),
                        citizen.level(),
                        citizen.xp(),
                        citizen.maxLevel(),
                        citizen.homeInfo(),
                        citizen.workplaceInfo(),
                        citizen.bedCount(),
                        citizen.unitCount(),
                        citizen.pregnant(),
                        citizen.pregnancyDays(),
                        citizen.married(),
                        citizen.spouseName(),
                        citizen.familyName(),
                        citizen.clanName()
                    ));
                }
            }
        }
        
        return new NpcListResult(npcList, cityName, totalCitizens, hasPermission);
    }

    public static class NpcListResult {
        private final List<NpcListPacket.NpcInfo> npcs;
        private final String cityName;
        private final int totalCitizens;
        private final boolean hasPermission;

        public NpcListResult(List<NpcListPacket.NpcInfo> npcs, String cityName, int totalCitizens, boolean hasPermission) {
            this.npcs = npcs;
            this.cityName = cityName;
            this.totalCitizens = totalCitizens;
            this.hasPermission = hasPermission;
        }

        public List<NpcListPacket.NpcInfo> npcs() {
            return npcs;
        }

        public String cityName() {
            return cityName;
        }

        public int totalCitizens() {
            return totalCitizens;
        }

        public boolean hasPermission() {
            return hasPermission;
        }
    }

    public static boolean feedSingleNpc(ServerPlayer player, UUID npcUuid) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        Mob mob = SimuKraftCompat.findCitizenEntity(level, npcUuid);
        if (mob == null || !mob.isAlive()) {
            return false;
        }
        
        double maxHunger = getMaxHunger(mob);
        double currentHunger = SimuKraftCompat.getHungerValue(mob);
        
        if (currentHunger >= maxHunger) {
            return false;
        }
        
        Inventory playerInventory = player.getInventory();
        ItemStack foodStack = findFoodInInventory(playerInventory);
        
        if (foodStack.isEmpty()) {
            return false;
        }
        
        FoodProperties foodProperties = getFoodProperties(mob, foodStack);
        if (foodProperties == null || foodProperties.nutrition() <= 0) {
            return false;
        }
        
        int nutrition = foodProperties.nutrition();
        double newHunger = Math.min(maxHunger, currentHunger + nutrition);
        if (newHunger <= currentHunger) {
            return false;
        }
        
        setMobHunger(level, mob, newHunger, foodStack);
        
        foodStack.shrink(1);
        return true;
    }

    public static boolean teleportToNpc(ServerPlayer player, UUID npcUuid) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        Mob mob = SimuKraftCompat.findCitizenEntity(level, npcUuid);
        if (mob == null || !mob.isAlive()) {
            return false;
        }
        
        Vec3 safePos = findSafePositionNear(level, mob.position());
        if (safePos == null) {
            return false;
        }
        
        player.teleportTo(safePos.x, safePos.y, safePos.z);
        player.serverLevel().playSound(null, player.blockPosition(), 
            net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 
            net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, 1.0F);
        
        return true;
    }

    public static boolean teleportNpcToPlayer(ServerPlayer player, UUID npcUuid) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        Vec3 safePos = findSafePositionNear(level, player.position());
        if (safePos == null) {
            return false;
        }
        
        boolean success = SimuKraftCompat.teleportCitizen(level, npcUuid, safePos);
        
        if (success) {
            player.serverLevel().playSound(null, player.blockPosition(), 
                net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        
        return success;
    }

    public static boolean renameNpc(ServerPlayer player, UUID npcUuid, String newName) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        if (newName == null || newName.trim().isEmpty()) {
            return false;
        }
        
        Mob mob = SimuKraftCompat.findCitizenEntity(level, npcUuid);
        if (mob != null && mob.isAlive()) {
            mob.setCustomName(Component.literal(newName.trim()));
            mob.setCustomNameVisible(true);
        }
        
        return SimuKraftCompat.renameCitizen(level, npcUuid, newName.trim());
    }

    public static boolean fireCitizen(ServerPlayer player, UUID npcUuid) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        return SimuKraftCompat.fireCitizen(level, npcUuid);
    }

    public static boolean exileCitizen(ServerPlayer player, UUID npcUuid) {
        ServerLevel level = player.serverLevel();
        
        Optional<SimuKraftCompat.CitizenInfo> citizenOpt = SimuKraftCompat.findCitizen(level, npcUuid);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        
        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return false;
        }
        
        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, player.getUUID())) {
            return false;
        }
        
        SimuKraftCompat.CitizenInfo citizen = citizenOpt.get();
        if (citizen.cityId() == null || !citizen.cityId().equals(cityId)) {
            return false;
        }
        
        return SimuKraftCompat.exileCitizen(level, npcUuid);
    }
    
    private static Vec3 findSafePositionNear(ServerLevel level, Vec3 center) {
        double[][] offsets = {
            {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
            {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {2, 0, 0}, {-2, 0, 0}, {0, 0, 2}, {0, 0, -2},
            {0, 1, 0}, {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}
        };
        
        for (double[] offset : offsets) {
            double x = center.x + offset[0];
            double y = center.y + offset[1];
            double z = center.z + offset[2];
            
            if (isSafePosition(level, x, y, z)) {
                return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        
        return null;
    }
    
    private static boolean isSafePosition(ServerLevel level, double x, double y, double z) {
        if (y < -64 || y > 320) {
            return false;
        }
        
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockPos feetPos = pos;
        BlockPos headPos = pos.above();
        BlockPos groundPos = pos.below();
        
        BlockState feetState = level.getBlockState(feetPos);
        BlockState headState = level.getBlockState(headPos);
        BlockState groundState = level.getBlockState(groundPos);
        
        boolean feetClear = feetState.isAir() || !feetState.getFluidState().isEmpty() || feetState.getCollisionShape(level, feetPos).isEmpty();
        boolean headClear = headState.isAir() || !headState.getFluidState().isEmpty() || headState.getCollisionShape(level, headPos).isEmpty();
        boolean groundSolid = !groundState.isAir() && groundState.getFluidState().isEmpty() && !groundState.getCollisionShape(level, groundPos).isEmpty();
        
        if (!feetClear || !headClear) {
            return false;
        }
        
        if (!groundSolid) {
            for (int dy = 0; dy < 3; dy++) {
                BlockPos checkPos = pos.below(dy);
                BlockState checkState = level.getBlockState(checkPos);
                if (!checkState.isAir() && checkState.getFluidState().isEmpty() && !checkState.getCollisionShape(level, checkPos).isEmpty()) {
                    return true;
                }
            }
            return false;
        }
        
        return true;
    }

    private static final Map<UUID, TransferVerification> transferVerifications = new ConcurrentHashMap<>();
    private static final Map<UUID, TradeVerification> tradeVerifications = new ConcurrentHashMap<>();
    private static final Random random = new Random();
    private static final long VERIFICATION_EXPIRE_MS = 300000L;

    private static void cleanupExpiredVerifications() {
        long now = System.currentTimeMillis();
        transferVerifications.entrySet().removeIf(entry -> now - entry.getValue().timestamp > VERIFICATION_EXPIRE_MS);
        tradeVerifications.entrySet().removeIf(entry -> now - entry.getValue().timestamp > VERIFICATION_EXPIRE_MS);
    }

    public static class TransferVerification {
        public final UUID targetPlayerUuid;
        public final double amount;
        public final String verificationCode;
        public final long timestamp;

        public TransferVerification(UUID targetPlayerUuid, double amount, String verificationCode) {
            this.targetPlayerUuid = targetPlayerUuid;
            this.amount = amount;
            this.verificationCode = verificationCode;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static class TradeVerification {
        public final UUID targetPlayerUuid;
        public final double amount;
        public final ItemStack itemStack;
        public final String verificationCode;
        public final long timestamp;
        public boolean buyerConfirmed;

        public TradeVerification(UUID targetPlayerUuid, double amount, ItemStack itemStack, String verificationCode) {
            this.targetPlayerUuid = targetPlayerUuid;
            this.amount = amount;
            this.itemStack = itemStack;
            this.verificationCode = verificationCode;
            this.timestamp = System.currentTimeMillis();
            this.buyerConfirmed = false;
        }
    }

    public static String generateTransferVerificationCode(ServerPlayer player, UUID targetPlayerUuid, double amount) {
        if (amount <= 0) {
            return null;
        }

        ServerLevel level = player.serverLevel();
        ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(targetPlayerUuid);
        if (targetPlayer == null) {
            return null;
        }

        Optional<SimuKraftCompat.CityInfo> senderCityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (senderCityOpt.isEmpty()) {
            return null;
        }

        Optional<SimuKraftCompat.CityInfo> targetCityOpt = SimuKraftCompat.findPlayerCity(level, targetPlayerUuid);
        if (targetCityOpt.isEmpty()) {
            return null;
        }

        String code = String.format("%06d", random.nextInt(1000000));

        transferVerifications.put(player.getUUID(), new TransferVerification(targetPlayerUuid, amount, code));

        return code;
    }

    public static class TransferResult {
        private final boolean success;
        private final String errorMessage;

        public TransferResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() {
            return success;
        }

        public String errorMessage() {
            return errorMessage;
        }
    }

    public static TransferResult confirmTransfer(ServerPlayer player, UUID targetPlayerUuid, double amount, String verificationCode) {
        cleanupExpiredVerifications();

        TransferVerification verification = transferVerifications.remove(player.getUUID());

        if (verification == null) {
            return new TransferResult(false, "未找到转账请求，请重新发起");
        }

        if (System.currentTimeMillis() - verification.timestamp > VERIFICATION_EXPIRE_MS) {
            return new TransferResult(false, "验证码已过期，请重新发起");
        }

        if (!verification.targetPlayerUuid.equals(targetPlayerUuid)) {
            return new TransferResult(false, "目标玩家不一致");
        }

        if (verification.amount != amount) {
            return new TransferResult(false, "转账金额不一致");
        }

        if (!verification.verificationCode.equals(verificationCode)) {
            return new TransferResult(false, "验证码错误");
        }

        ServerLevel level = player.serverLevel();
        ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(targetPlayerUuid);
        if (targetPlayer == null) {
            return new TransferResult(false, "目标玩家不在线");
        }

        Optional<SimuKraftCompat.CityInfo> senderCityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (senderCityOpt.isEmpty()) {
            return new TransferResult(false, "您未加入任何城市");
        }

        Optional<SimuKraftCompat.CityInfo> targetCityOpt = SimuKraftCompat.findPlayerCity(level, targetPlayerUuid);
        if (targetCityOpt.isEmpty()) {
            return new TransferResult(false, "目标玩家未加入任何城市");
        }

        SimuKraftCompat.CityInfo senderCity = senderCityOpt.get();
        SimuKraftCompat.CityInfo targetCity = targetCityOpt.get();

        double senderBalance = SimuKraftCompat.getCityBalance(level, senderCity.cityId());
        if (senderBalance < amount) {
            return new TransferResult(false, "您的城市资金不足");
        }

        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, senderCity.cityId(), player, amount, "转账给玩家 " + targetPlayer.getName().getString());
        if (!withdrawSuccess) {
            return new TransferResult(false, "扣款失败");
        }

        boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, targetCity.cityId(), player, amount, "从玩家 " + player.getName().getString() + " 收到转账");
        if (!depositSuccess) {
            SimuKraftCompat.depositCityFunds(level, senderCity.cityId(), player, amount, "转账失败回滚");
            return new TransferResult(false, "转入失败，已回滚");
        }

        SimUKraftExtra.LOGGER.info("转账成功: {} ({}) -> {} ({}), 金额: {}", 
            player.getName().getString(), senderCity.cityName(), 
            targetPlayer.getName().getString(), targetCity.cityName(), amount);

        return new TransferResult(true, null);
    }

    public static String generateTradeVerificationCode(ServerPlayer player, UUID targetPlayerUuid, double amount, ItemStack itemStack) {
        if (amount <= 0) {
            return null;
        }

        if (itemStack == null || itemStack.isEmpty()) {
            return null;
        }

        ServerLevel level = player.serverLevel();
        ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(targetPlayerUuid);
        if (targetPlayer == null) {
            return null;
        }

        Optional<SimuKraftCompat.CityInfo> sellerCityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (sellerCityOpt.isEmpty()) {
            return null;
        }

        Optional<SimuKraftCompat.CityInfo> buyerCityOpt = SimuKraftCompat.findPlayerCity(level, targetPlayerUuid);
        if (buyerCityOpt.isEmpty()) {
            return null;
        }

        Inventory playerInventory = player.getInventory();
        boolean hasItem = false;
        for (int i = 0; i < playerInventory.getContainerSize(); i++) {
            ItemStack stack = playerInventory.getItem(i);
            if (!stack.isEmpty() && stack.is(itemStack.getItem()) && stack.getCount() >= itemStack.getCount()) {
                hasItem = true;
                break;
            }
        }
        if (!hasItem) {
            return null;
        }

        String code = String.format("%06d", random.nextInt(1000000));

        tradeVerifications.put(player.getUUID(), new TradeVerification(targetPlayerUuid, amount, itemStack, code));

        return code;
    }

    public static class TradeResult {
        private final boolean success;
        private final String errorMessage;

        public TradeResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() {
            return success;
        }

        public String errorMessage() {
            return errorMessage;
        }
    }

    public static TradeResult confirmTrade(ServerPlayer player, UUID targetPlayerUuid, double amount, ItemStack itemStack, String verificationCode) {
        cleanupExpiredVerifications();

        TradeVerification verification = tradeVerifications.get(player.getUUID());

        if (verification == null) {
            return new TradeResult(false, "未找到交易请求，请重新发起");
        }

        if (System.currentTimeMillis() - verification.timestamp > VERIFICATION_EXPIRE_MS) {
            tradeVerifications.remove(player.getUUID());
            return new TradeResult(false, "验证码已过期，请重新发起");
        }

        if (!verification.targetPlayerUuid.equals(targetPlayerUuid)) {
            return new TradeResult(false, "目标玩家不一致");
        }

        if (!verification.itemStack.is(itemStack.getItem()) || verification.itemStack.getCount() != itemStack.getCount()) {
            return new TradeResult(false, "交易物品不一致");
        }

        if (!verification.verificationCode.equals(verificationCode)) {
            return new TradeResult(false, "验证码错误");
        }

        ServerLevel level = player.serverLevel();
        ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(targetPlayerUuid);
        if (targetPlayer == null) {
            return new TradeResult(false, "目标玩家不在线");
        }

        Optional<SimuKraftCompat.CityInfo> sellerCityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (sellerCityOpt.isEmpty()) {
            return new TradeResult(false, "您未加入任何城市");
        }

        Optional<SimuKraftCompat.CityInfo> buyerCityOpt = SimuKraftCompat.findPlayerCity(level, targetPlayerUuid);
        if (buyerCityOpt.isEmpty()) {
            return new TradeResult(false, "目标玩家未加入任何城市");
        }

        SimuKraftCompat.CityInfo sellerCity = sellerCityOpt.get();
        SimuKraftCompat.CityInfo buyerCity = buyerCityOpt.get();

        Inventory sellerInventory = player.getInventory();
        int itemCount = itemStack.getCount();
        boolean hasItem = false;
        for (int i = 0; i < sellerInventory.getContainerSize(); i++) {
            ItemStack stack = sellerInventory.getItem(i);
            if (!stack.isEmpty() && stack.is(itemStack.getItem()) && stack.getCount() >= itemCount) {
                hasItem = true;
                break;
            }
        }
        if (!hasItem) {
            return new TradeResult(false, "交易物品不存在于您的背包中");
        }

        double buyerBalance = SimuKraftCompat.getCityBalance(level, buyerCity.cityId());
        if (buyerBalance < amount) {
            return new TradeResult(false, "买家城市资金不足");
        }

        if (!verification.buyerConfirmed) {
            verification.buyerConfirmed = true;
            TradeRequestNotificationPacket.send(targetPlayer, player, itemStack);
            return new TradeResult(true, "等待买家确认");
        }

        boolean buyerWithdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, buyerCity.cityId(), targetPlayer, amount, "购买物品支付");
        if (!buyerWithdrawSuccess) {
            tradeVerifications.remove(player.getUUID());
            return new TradeResult(false, "买家扣款失败");
        }

        boolean sellerDepositSuccess = SimuKraftCompat.depositCityFunds(level, sellerCity.cityId(), player, amount, "出售物品收入");
        if (!sellerDepositSuccess) {
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), targetPlayer, amount, "交易失败回滚");
            tradeVerifications.remove(player.getUUID());
            return new TradeResult(false, "卖家收款失败，已回滚");
        }

        ItemStack transferStack = itemStack.copy();
        boolean itemRemoved = false;
        for (int i = 0; i < sellerInventory.getContainerSize(); i++) {
            ItemStack stack = sellerInventory.getItem(i);
            if (!stack.isEmpty() && stack.is(transferStack.getItem()) && stack.getCount() >= transferStack.getCount()) {
                stack.shrink(transferStack.getCount());
                itemRemoved = true;
                break;
            }
        }
        if (!itemRemoved) {
            SimuKraftCompat.withdrawCityFunds(level, sellerCity.cityId(), player, amount, "物品转移失败回滚");
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), targetPlayer, amount, "交易失败回滚");
            tradeVerifications.remove(player.getUUID());
            return new TradeResult(false, "物品转移失败，已回滚");
        }

        Inventory buyerInventory = targetPlayer.getInventory();
        if (!buyerInventory.add(transferStack)) {
            player.getInventory().add(transferStack);
            SimuKraftCompat.withdrawCityFunds(level, sellerCity.cityId(), player, amount, "买家背包已满回滚");
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), targetPlayer, amount, "交易失败回滚");
            tradeVerifications.remove(player.getUUID());
            return new TradeResult(false, "买家背包已满，交易已取消");
        }

        tradeVerifications.remove(player.getUUID());

        SimUKraftExtra.LOGGER.info("交易成功: {} ({}) 出售 {} x {} -> {} ({}), 金额: {}", 
            player.getName().getString(), sellerCity.cityName(), 
            transferStack.getCount(), transferStack.getItem().getDescriptionId(),
            targetPlayer.getName().getString(), buyerCity.cityName(), amount);

        return new TradeResult(true, null);
    }

    public static TradeResult processBuyerAccept(ServerPlayer buyer, UUID sellerUuid, double amount, ItemStack itemStack) {
        cleanupExpiredVerifications();

        TradeVerification verification = tradeVerifications.get(sellerUuid);

        if (verification == null) {
            return new TradeResult(false, "未找到交易请求");
        }

        if (System.currentTimeMillis() - verification.timestamp > VERIFICATION_EXPIRE_MS) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "交易请求已过期");
        }

        if (!verification.targetPlayerUuid.equals(buyer.getUUID())) {
            return new TradeResult(false, "交易目标不一致");
        }

        if (amount <= 0) {
            return new TradeResult(false, "交易金额必须大于0");
        }

        if (!verification.itemStack.is(itemStack.getItem()) || verification.itemStack.getCount() != itemStack.getCount()) {
            return new TradeResult(false, "交易物品不一致");
        }

        if (!verification.buyerConfirmed) {
            return new TradeResult(false, "卖家尚未确认交易");
        }

        ServerLevel level = buyer.serverLevel();
        ServerPlayer seller = level.getServer().getPlayerList().getPlayer(sellerUuid);
        if (seller == null) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "卖家已离线");
        }

        Optional<SimuKraftCompat.CityInfo> sellerCityOpt = SimuKraftCompat.findPlayerCity(level, sellerUuid);
        if (sellerCityOpt.isEmpty()) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "卖家未加入任何城市");
        }

        Optional<SimuKraftCompat.CityInfo> buyerCityOpt = SimuKraftCompat.findPlayerCity(level, buyer.getUUID());
        if (buyerCityOpt.isEmpty()) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "您未加入任何城市");
        }

        SimuKraftCompat.CityInfo sellerCity = sellerCityOpt.get();
        SimuKraftCompat.CityInfo buyerCity = buyerCityOpt.get();

        Inventory sellerInventory = seller.getInventory();
        int itemCount = itemStack.getCount();
        boolean hasItem = false;
        for (int i = 0; i < sellerInventory.getContainerSize(); i++) {
            ItemStack stack = sellerInventory.getItem(i);
            if (!stack.isEmpty() && stack.is(itemStack.getItem()) && stack.getCount() >= itemCount) {
                hasItem = true;
                break;
            }
        }
        if (!hasItem) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "卖家物品已不存在");
        }

        double buyerBalance = SimuKraftCompat.getCityBalance(level, buyerCity.cityId());
        if (buyerBalance < amount) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "您的城市资金不足");
        }

        boolean buyerWithdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, buyerCity.cityId(), buyer, amount, "购买物品支付");
        if (!buyerWithdrawSuccess) {
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "扣款失败");
        }

        boolean sellerDepositSuccess = SimuKraftCompat.depositCityFunds(level, sellerCity.cityId(), seller, amount, "出售物品收入");
        if (!sellerDepositSuccess) {
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), buyer, amount, "交易失败回滚");
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "卖家收款失败，已回滚");
        }

        ItemStack transferStack = itemStack.copy();
        boolean itemRemoved = false;
        for (int i = 0; i < sellerInventory.getContainerSize(); i++) {
            ItemStack stack = sellerInventory.getItem(i);
            if (!stack.isEmpty() && stack.is(transferStack.getItem()) && stack.getCount() >= transferStack.getCount()) {
                stack.shrink(transferStack.getCount());
                itemRemoved = true;
                break;
            }
        }
        if (!itemRemoved) {
            SimuKraftCompat.withdrawCityFunds(level, sellerCity.cityId(), seller, amount, "物品转移失败回滚");
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), buyer, amount, "交易失败回滚");
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "物品转移失败，已回滚");
        }

        Inventory buyerInventory = buyer.getInventory();
        if (!buyerInventory.add(transferStack)) {
            seller.getInventory().add(transferStack);
            SimuKraftCompat.withdrawCityFunds(level, sellerCity.cityId(), seller, amount, "买家背包已满回滚");
            SimuKraftCompat.depositCityFunds(level, buyerCity.cityId(), buyer, amount, "交易失败回滚");
            tradeVerifications.remove(sellerUuid);
            return new TradeResult(false, "您的背包已满，交易已取消");
        }

        tradeVerifications.remove(sellerUuid);

        SimUKraftExtra.LOGGER.info("交易成功: {} ({}) 出售 {} x {} -> {} ({}), 金额: {}", 
            seller.getName().getString(), sellerCity.cityName(), 
            transferStack.getCount(), transferStack.getItem().getDescriptionId(),
            buyer.getName().getString(), buyerCity.cityName(), amount);

        return new TradeResult(true, null);
    }
}
