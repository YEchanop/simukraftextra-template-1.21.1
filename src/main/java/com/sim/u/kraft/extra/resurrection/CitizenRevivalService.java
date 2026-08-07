package com.sim.u.kraft.extra.resurrection;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class CitizenRevivalService {
    private CitizenRevivalService() {
    }

    private static final Set<UUID> processedDeadCitizens = Collections.synchronizedSet(new HashSet<>());

    public static boolean isDeathChestCreated(UUID citizenUuid) {
        return processedDeadCitizens.contains(citizenUuid);
    }

    public static void markDeathChestCreated(UUID citizenUuid) {
        if (citizenUuid != null) {
            processedDeadCitizens.add(citizenUuid);
        }
    }

    public static void createDeathChest(ServerLevel level, Mob citizenEntity, Object citizenData) {
        if (level == null || citizenEntity == null || citizenData == null) {
            return;
        }
        BlockPos chestPos = citizenEntity.blockPosition();
        chestPos = findSafePosition(level, chestPos);
        if (chestPos == null) {
            return;
        }
        level.setBlockAndUpdate(chestPos, SimUKraftExtra.DEATH_CHEST.get().defaultBlockState());
        BlockEntity blockEntity = level.getBlockEntity(chestPos);
        if (!(blockEntity instanceof DeathChestBlockEntity chest)) {
            return;
        }

        try {
            Method getInventoryMethod = citizenEntity.getClass().getMethod("getCitizenInventory");
            Object inventory = getInventoryMethod.invoke(citizenEntity);
            if (inventory != null) {
                Method getContainerSizeMethod = inventory.getClass().getMethod("getContainerSize");
                int totalSize = (Integer) getContainerSizeMethod.invoke(inventory);
                Method removeItemNoUpdateMethod = inventory.getClass().getMethod("removeItemNoUpdate", int.class);
                Method setChangedMethod = inventory.getClass().getMethod("setChanged");
                synchronized (inventory) {
                    for (int slot = 0; slot < totalSize; slot++) {
                        ItemStack stack = (ItemStack) removeItemNoUpdateMethod.invoke(inventory, slot);
                        if (stack != null && !stack.isEmpty()) {
                            chest.addItem(stack);
                        }
                    }
                    setChangedMethod.invoke(inventory);
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to transfer citizen inventory to death chest: {}", e.getMessage());
        }

        ItemStack dollStack = createDollItem(level, citizenData);
        chest.addItem(dollStack);
        chest.setChanged();

        try {
            Method uuidMethod = citizenData.getClass().getMethod("uuid");
            UUID uuid = (UUID) uuidMethod.invoke(citizenData);
            markDeathChestCreated(uuid);
        } catch (Exception ignored) {}

        notifyDeath(level, citizenData, chestPos);
    }

    public static void createDeathChestForDeadCitizen(ServerLevel level, Object citizenData) {
        if (level == null || citizenData == null) {
            return;
        }
        UUID citizenUuid = null;
        try {
            Method uuidMethod = citizenData.getClass().getMethod("uuid");
            citizenUuid = (UUID) uuidMethod.invoke(citizenData);
        } catch (Exception e) {
            return;
        }
        if (citizenUuid == null || isDeathChestCreated(citizenUuid)) {
            return;
        }

        BlockPos chestPos = null;
        try {
            Method lastPosMethod = citizenData.getClass().getMethod("lastSeenPosition");
            BlockPos lastPos = (BlockPos) lastPosMethod.invoke(citizenData);
            if (lastPos != null) {
                chestPos = lastPos;
            }
        } catch (Exception ignored) {}

        if (chestPos == null) {
            try {
                Method homePosMethod = citizenData.getClass().getMethod("homePos");
                BlockPos homePos = (BlockPos) homePosMethod.invoke(citizenData);
                if (homePos != null) {
                    chestPos = homePos;
                }
            } catch (Exception ignored) {}
        }

        if (chestPos == null) {
            try {
                Method workplacePosMethod = citizenData.getClass().getMethod("workplacePos");
                BlockPos wpPos = (BlockPos) workplacePosMethod.invoke(citizenData);
                if (wpPos != null) {
                    chestPos = wpPos;
                }
            } catch (Exception ignored) {}
        }

        if (chestPos == null) {
            chestPos = level.getSharedSpawnPos();
        }

        chestPos = findSafePosition(level, chestPos);
        if (chestPos == null) {
            return;
        }

        level.setBlockAndUpdate(chestPos, SimUKraftExtra.DEATH_CHEST.get().defaultBlockState());
        BlockEntity blockEntity = level.getBlockEntity(chestPos);
        if (!(blockEntity instanceof DeathChestBlockEntity chest)) {
            return;
        }

        ItemStack dollStack = createDollItem(level, citizenData);
        chest.addItem(dollStack);
        chest.setChanged();

        markDeathChestCreated(citizenUuid);
        notifyDeath(level, citizenData, chestPos);
    }

    public static boolean reviveFromDoll(ServerLevel level, BlockPos pos, Player player, ItemStack wandStack) {
        if (level == null || pos == null) {
            return false;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ResurrectionDollBlockEntity dollEntity)) {
            return false;
        }
        UUID citizenUuid = dollEntity.citizenUuid();
        if (citizenUuid == null) {
            return false;
        }

        SimuKraftCompat.findCitizen(level, citizenUuid);
        
        Object citizenData = null;
        try {
            Class<?> citizenServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenService");
            Method findCitizenMethod = citizenServiceClass.getMethod("findCitizen", ServerLevel.class, UUID.class);
            Object optionalCitizen = findCitizenMethod.invoke(null, level, citizenUuid);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                citizenData = opt.get();
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find citizen data for revival: {}", e.getMessage());
        }
        
        if (citizenData == null) {
            return false;
        }
        
        boolean isDead = false;
        try {
            Method deadMethod = citizenData.getClass().getMethod("dead");
            isDead = (Boolean) deadMethod.invoke(citizenData);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to check if citizen is dead: {}", e.getMessage());
        }
        
        if (!isDead) {
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.simukraftextra.resurrection.not_dead"));
            }
            return false;
        }

        SimuKraftCompat.reviveCitizen(level, citizenUuid);

        if (dollEntity.citizenCityId() != null) {
            try {
                Method cityIdMethod = citizenData.getClass().getMethod("cityId");
                Object currentCityId = cityIdMethod.invoke(citizenData);
                if (currentCityId == null) {
                    SimuKraftCompat.setCitizenCityId(level, citizenUuid, dollEntity.citizenCityId());
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("Failed to restore citizen cityId: {}", e.getMessage());
            }
        }

        Mob citizenEntity = null;
        try {
            Class<?> modEntitiesClass = Class.forName("common.cn.kafei.simukraft.registry.ModEntities");
            java.lang.reflect.Field citizenField = modEntitiesClass.getField("CITIZEN");
            Object citizenHolder = citizenField.get(null);
            Method getMethod = citizenHolder.getClass().getMethod("get");
            EntityType<?> citizenType = (EntityType<?>) getMethod.invoke(citizenHolder);
            Entity entity = citizenType.create(level);
            if (entity instanceof Mob mob) {
                citizenEntity = mob;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to create citizen entity for revival: {}", e.getMessage());
        }

        if (citizenEntity == null) {
            return false;
        }

        citizenEntity.setUUID(citizenUuid);
        citizenEntity.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        citizenEntity.setPersistenceRequired();

        SimuKraftCompat.setCitizenName(level, citizenUuid, dollEntity.citizenName());
        SimuKraftCompat.setCitizenAge(level, citizenUuid, dollEntity.citizenAge());
        SimuKraftCompat.setCitizenGender(level, citizenUuid, dollEntity.citizenGender());
        SimuKraftCompat.setCitizenSkinPath(level, citizenUuid, dollEntity.citizenSkinPath());
        SimuKraftCompat.setCitizenHealth(level, citizenUuid, 20.0D);

        restoreWorkAndFamilyData(level, citizenUuid, dollEntity.savedData());

        resetWorkStatusAfterRevival(level, citizenUuid);

        SimuKraftCompat.syncCitizenEntity(level, citizenEntity);
        SimuKraftCompat.saveCitizenNow(level, citizenUuid);
        SimuKraftCompat.markCitizenManagerChanged(level);
        level.addFreshEntity(citizenEntity);

        UUID workplaceId = null;
        if (dollEntity.savedData() != null && dollEntity.savedData().contains("WorkplaceId")) {
            workplaceId = dollEntity.savedData().getUUID("WorkplaceId");
        }
        SimuKraftCompat.refreshEmploymentForCitizen(level, citizenUuid, workplaceId);

        if (player != null) {
            player.sendSystemMessage(Component.translatable(
                    "message.simukraftextra.resurrection.success", dollEntity.citizenName()));
        }

        notifyCityMembers(level, dollEntity.citizenCityId());

        return true;
    }

    private static void notifyCityMembers(ServerLevel level, UUID cityId) {
        if (cityId == null) {
            return;
        }
        // NPC 列表通知功能已随 feeding 模块移除，仅记录日志
        SimUKraftExtra.LOGGER.debug("Citizen resurrected in city {}, NPC list refresh skipped (feeding module removed)", cityId);
    }

    private static ItemStack createDollItem(ServerLevel level, Object citizenData) {
        ItemStack stack = new ItemStack(SimUKraftExtra.RESURRECTION_DOLL_ITEM.get());
        CompoundTag tag = new CompoundTag();
        try {
            Method uuidMethod = citizenData.getClass().getMethod("uuid");
            UUID uuid = (UUID) uuidMethod.invoke(citizenData);
            tag.putUUID("CitizenUuid", uuid);

            Method nameMethod = citizenData.getClass().getMethod("name");
            String name = (String) nameMethod.invoke(citizenData);
            tag.putString("CitizenName", name);

            try {
                Method ageMethod = citizenData.getClass().getMethod("age");
                int age = (Integer) ageMethod.invoke(citizenData);
                tag.putInt("CitizenAge", age);
            } catch (Exception e) {
                tag.putInt("CitizenAge", 0);
            }

            try {
                Method genderMethod = citizenData.getClass().getMethod("gender");
                String gender = (String) genderMethod.invoke(citizenData);
                tag.putString("CitizenGender", gender);
            } catch (Exception e) {
                tag.putString("CitizenGender", "male");
            }

            try {
                Method skinPathMethod = citizenData.getClass().getMethod("skinPath");
                String skinPath = (String) skinPathMethod.invoke(citizenData);
                tag.putString("CitizenSkinPath", skinPath != null ? skinPath : "");
            } catch (Exception e) {
                tag.putString("CitizenSkinPath", "");
            }

            try {
                Method cityIdMethod = citizenData.getClass().getMethod("cityId");
                UUID cityId = (UUID) cityIdMethod.invoke(citizenData);
                if (cityId != null) {
                    tag.putUUID("CitizenCityId", cityId);
                }
            } catch (Exception e) {
            }

            int citizenLevel = 1;
            try {
                Method uuidMethod2 = citizenData.getClass().getMethod("uuid");
                UUID uuid2 = (UUID) uuidMethod2.invoke(citizenData);
                citizenLevel = SimuKraftCompat.getCitizenLevel(level, uuid2);
            } catch (Exception e) {
            }
            tag.putInt("CitizenLevel", citizenLevel);

            saveWorkData(tag, citizenData);
            saveFamilyData(tag, citizenData);

            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

            String genderKey = "female".equalsIgnoreCase(tag.getString("CitizenGender"))
                    ? "gui.npc.gender.female"
                    : "gui.npc.gender.male";
            stack.set(DataComponents.CUSTOM_NAME, Component.translatable(
                    "item.simukraftextra.resurrection_doll.named",
                    name, Component.translatable(genderKey), citizenLevel));
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to create doll item: {}", e.getMessage());
        }
        return stack;
    }

    private static BlockPos findSafePosition(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 5; i++) {
            BlockPos check = pos.above(i);
            if (level.getBlockState(check).canBeReplaced() &&
                    level.getBlockState(check.above()).canBeReplaced()) {
                return check;
            }
        }
        return null;
    }

    private static void notifyDeath(ServerLevel level, Object citizenData, BlockPos chestPos) {
        String citizenName = "Unknown";
        try {
            Method nameMethod = citizenData.getClass().getMethod("name");
            citizenName = (String) nameMethod.invoke(citizenData);
        } catch (Exception e) {
        }
        Component message = Component.translatable(
                "message.simukraftextra.citizen.death_chest",
                citizenName,
                chestPos.getX(), chestPos.getY(), chestPos.getZ());
        level.getServer().getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(message));
        level.playSound(null, chestPos, SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 0.5F, 0.8F);
    }

    private static void saveWorkData(CompoundTag tag, Object citizenData) {
        try {
            Method jobTypeMethod = citizenData.getClass().getMethod("jobType");
            Object jobType = jobTypeMethod.invoke(citizenData);
            if (jobType != null) {
                tag.putString("JobType", jobType.toString());
            }
        } catch (Exception e) {
        }
        try {
            Method jobIdMethod = citizenData.getClass().getMethod("jobId");
            String jobId = (String) jobIdMethod.invoke(citizenData);
            if (jobId != null) {
                tag.putString("JobId", jobId);
            }
        } catch (Exception e) {
        }
        try {
            Method workStatusMethod = citizenData.getClass().getMethod("workStatus");
            String workStatus = (String) workStatusMethod.invoke(citizenData);
            if (workStatus != null && !workStatus.isEmpty()) {
                boolean isDeadStatus = workStatus.contains("死亡") ||
                        workStatus.toLowerCase().contains("dead") ||
                        workStatus.toLowerCase().contains("died");
                if (!isDeadStatus) {
                    tag.putString("WorkStatus", workStatus);
                }
            }
        } catch (Exception e) {
        }
        try {
            Method workplaceIdMethod = citizenData.getClass().getMethod("workplaceId");
            UUID workplaceId = (UUID) workplaceIdMethod.invoke(citizenData);
            if (workplaceId != null) {
                tag.putUUID("WorkplaceId", workplaceId);
            }
        } catch (Exception e) {
        }
        try {
            Method homeIdMethod = citizenData.getClass().getMethod("homeId");
            UUID homeId = (UUID) homeIdMethod.invoke(citizenData);
            if (homeId != null) {
                tag.putUUID("HomeId", homeId);
            }
        } catch (Exception e) {
        }
    }

    private static void saveFamilyData(CompoundTag tag, Object citizenData) {
        try {
            Method pregnantMethod;
            try {
                pregnantMethod = citizenData.getClass().getMethod("isPregnant");
            } catch (NoSuchMethodException e) {
                pregnantMethod = citizenData.getClass().getMethod("pregnant");
            }
            boolean pregnant = (Boolean) pregnantMethod.invoke(citizenData);
            tag.putBoolean("Pregnant", pregnant);
            if (pregnant) {
                try {
                    Method pregnancyDaysMethod = citizenData.getClass().getMethod("pregnancyDays");
                    int pregnancyDays = (Integer) pregnancyDaysMethod.invoke(citizenData);
                    tag.putInt("PregnancyDays", pregnancyDays);
                } catch (Exception e) {
                }
            }
        } catch (Exception e) {
        }
        try {
            Method marriedMethod;
            try {
                marriedMethod = citizenData.getClass().getMethod("isMarried");
            } catch (NoSuchMethodException e) {
                marriedMethod = citizenData.getClass().getMethod("married");
            }
            boolean married = (Boolean) marriedMethod.invoke(citizenData);
            tag.putBoolean("Married", married);
            if (married) {
                try {
                    Method spouseIdMethod = citizenData.getClass().getMethod("spouseId");
                    UUID spouseId = (UUID) spouseIdMethod.invoke(citizenData);
                    if (spouseId != null) {
                        tag.putUUID("SpouseId", spouseId);
                    }
                } catch (Exception e) {
                }
                try {
                    Method spouseNameMethod = citizenData.getClass().getMethod("spouseName");
                    String spouseName = (String) spouseNameMethod.invoke(citizenData);
                    if (spouseName != null) {
                        tag.putString("SpouseName", spouseName);
                    }
                } catch (Exception e) {
                }
            }
        } catch (Exception e) {
        }
        try {
            Method familyNameMethod;
            try {
                familyNameMethod = citizenData.getClass().getMethod("getFamilyName");
            } catch (NoSuchMethodException e1) {
                try {
                    familyNameMethod = citizenData.getClass().getMethod("familyName");
                } catch (NoSuchMethodException e2) {
                    familyNameMethod = citizenData.getClass().getMethod("family");
                }
            }
            Object familyName = familyNameMethod.invoke(citizenData);
            if (familyName != null) {
                tag.putString("FamilyName", familyName.toString());
            }
        } catch (Exception e) {
        }
        try {
            Method clanNameMethod;
            try {
                clanNameMethod = citizenData.getClass().getMethod("getClanName");
            } catch (NoSuchMethodException e1) {
                try {
                    clanNameMethod = citizenData.getClass().getMethod("clanName");
                } catch (NoSuchMethodException e2) {
                    clanNameMethod = citizenData.getClass().getMethod("clan");
                }
            }
            Object clanName = clanNameMethod.invoke(citizenData);
            if (clanName != null) {
                tag.putString("ClanName", clanName.toString());
            }
        } catch (Exception e) {
        }
    }

    private static void restoreWorkAndFamilyData(ServerLevel level, UUID citizenUuid, CompoundTag tag) {
        if (tag == null) {
            return;
        }
        try {
            Class<?> citizenServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenService");
            Method findCitizenMethod = citizenServiceClass.getMethod("findCitizen", ServerLevel.class, UUID.class);
            Object optionalCitizen = findCitizenMethod.invoke(null, level, citizenUuid);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (!opt.isPresent()) {
                return;
            }
            Object citizenData = opt.get();

            if (tag.contains("JobType")) {
                trySetField(citizenData, "jobType", tag.getString("JobType"));
            }
            if (tag.contains("JobId")) {
                trySetField(citizenData, "jobId", tag.getString("JobId"));
            }
            if (tag.contains("WorkStatus")) {
                String savedStatus = tag.getString("WorkStatus");
                boolean isDeadStatus = savedStatus.contains("死亡") ||
                        savedStatus.toLowerCase().contains("dead") ||
                        savedStatus.toLowerCase().contains("died");
                if (!isDeadStatus) {
                    trySetField(citizenData, "workStatus", savedStatus);
                }
            }
            if (tag.contains("WorkplaceId")) {
                trySetField(citizenData, "workplaceId", tag.getUUID("WorkplaceId"));
            }
            if (tag.contains("HomeId")) {
                trySetField(citizenData, "homeId", tag.getUUID("HomeId"));
            }
            if (tag.contains("Pregnant")) {
                trySetField(citizenData, "pregnant", tag.getBoolean("Pregnant"));
                if (tag.getBoolean("Pregnant") && tag.contains("PregnancyDays")) {
                    trySetField(citizenData, "pregnancyDays", tag.getInt("PregnancyDays"));
                }
            }
            if (tag.contains("Married")) {
                trySetField(citizenData, "married", tag.getBoolean("Married"));
                if (tag.getBoolean("Married")) {
                    if (tag.contains("SpouseId")) {
                        trySetField(citizenData, "spouseId", tag.getUUID("SpouseId"));
                    }
                    if (tag.contains("SpouseName")) {
                        trySetField(citizenData, "spouseName", tag.getString("SpouseName"));
                    }
                }
            }
            if (tag.contains("FamilyName")) {
                trySetField(citizenData, "familyName", tag.getString("FamilyName"));
            }
            if (tag.contains("ClanName")) {
                trySetField(citizenData, "clanName", tag.getString("ClanName"));
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.debug("Failed to restore work/family data: {}", e.getMessage());
        }
    }

    private static void trySetField(Object citizenData, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = citizenData.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(citizenData, value);
        } catch (Exception e) {
            try {
                String setterName = "set" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                Method setter = findMethod(citizenData.getClass(), setterName);
                if (setter != null) {
                    setter.setAccessible(true);
                    setter.invoke(citizenData, value);
                }
            } catch (Exception e2) {
            }
        }
    }

    private static Method findMethod(Class<?> clazz, String name) {
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return method;
            }
        }
        Class<?> superclass = clazz.getSuperclass();
        if (superclass != null && superclass != Object.class) {
            return findMethod(superclass, name);
        }
        return null;
    }

    private static void resetWorkStatusAfterRevival(ServerLevel level, UUID citizenUuid) {
        try {
            Class<?> citizenServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenService");
            Method findCitizenMethod = citizenServiceClass.getMethod("findCitizen", ServerLevel.class, UUID.class);
            Object optionalCitizen = findCitizenMethod.invoke(null, level, citizenUuid);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (!opt.isPresent()) {
                SimUKraftExtra.LOGGER.warn("resetWorkStatus: citizen not found for {}", citizenUuid);
                return;
            }
            Object citizenData = opt.get();

            String currentWorkStatus = "";
            try {
                Method workStatusMethod = citizenData.getClass().getMethod("workStatus");
                currentWorkStatus = (String) workStatusMethod.invoke(citizenData);
            } catch (Exception e) {
            }

            SimUKraftExtra.LOGGER.info("resetWorkStatus: current status='{}' for citizen {}", currentWorkStatus, citizenUuid);

            if (currentWorkStatus == null) {
                currentWorkStatus = "";
            }

            boolean isDeadStatus = currentWorkStatus.contains("死亡") ||
                    currentWorkStatus.toLowerCase().contains("dead") ||
                    currentWorkStatus.toLowerCase().contains("died");

            if (!isDeadStatus && !currentWorkStatus.isEmpty()) {
                return;
            }

            String newStatus = "空闲中";
            String[] fieldNames = {"workStatus", "status", "work_state", "workState", "currentStatus", "state"};
            boolean setSuccess = false;
            for (String fieldName : fieldNames) {
                if (trySetFieldWithLog(citizenData, fieldName, newStatus)) {
                    setSuccess = true;
                    SimUKraftExtra.LOGGER.info("resetWorkStatus: set field '{}' to '{}'", fieldName, newStatus);
                    break;
                }
            }

            if (!setSuccess) {
                String[] setterNames = {"setWorkStatus", "setStatus", "setWorkState", "setCurrentStatus", "setState"};
                for (String setterName : setterNames) {
                    try {
                        Method setter = findMethod(citizenData.getClass(), setterName);
                        if (setter != null) {
                            setter.setAccessible(true);
                            setter.invoke(citizenData, newStatus);
                            setSuccess = true;
                            SimUKraftExtra.LOGGER.info("resetWorkStatus: called setter '{}' with '{}'", setterName, newStatus);
                            break;
                        }
                    } catch (Exception e) {
                    }
                }
            }

            if (!setSuccess) {
                SimUKraftExtra.LOGGER.warn("resetWorkStatus: FAILED to set work status for {}", citizenUuid);
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to reset work status after revival: {}", e.getMessage());
        }
    }

    private static boolean trySetFieldWithLog(Object citizenData, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = citizenData.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(citizenData, value);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.debug("trySetFieldWithLog: field '{}' failed: {}", fieldName, e.getMessage());
            return false;
        }
    }
}
