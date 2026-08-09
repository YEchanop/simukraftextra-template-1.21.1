package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import common.cn.kafei.simukraft.building.BuildingBlockData;
import common.cn.kafei.simukraft.building.BuildingCatalog;
import common.cn.kafei.simukraft.building.BuilderConstructionService;
import common.cn.kafei.simukraft.building.BuildingPackageCatalog;
import common.cn.kafei.simukraft.building.BuildingStructure;
import common.cn.kafei.simukraft.building.BuildingStructureService;
import common.cn.kafei.simukraft.building.BuildingTaskData;
import common.cn.kafei.simukraft.building.BuildingTaskStatus;
import common.cn.kafei.simukraft.building.PlacedBuildingRecord;
import common.cn.kafei.simukraft.building.PlacedBuildingService;
import common.cn.kafei.simukraft.city.CityChunkManager;
import common.cn.kafei.simukraft.city.CityData;
import common.cn.kafei.simukraft.city.CityMemberData;
import common.cn.kafei.simukraft.city.CityPermissionLevel;
import common.cn.kafei.simukraft.city.CityService;
import common.cn.kafei.simukraft.city.group.CityGroupMessageService;
import common.cn.kafei.simukraft.city.group.CityUserGroup;
import common.cn.kafei.simukraft.city.group.CityUserGroupService;
import common.cn.kafei.simukraft.network.city.chunk.CityChunkSyncService;
import common.cn.kafei.simukraft.network.hud.HudSyncService;
import common.cn.kafei.simukraft.city.poi.CityPoiData;
import common.cn.kafei.simukraft.city.poi.CityPoiManager;
import common.cn.kafei.simukraft.citizen.CitizenData;
import common.cn.kafei.simukraft.citizen.CitizenLevelService;
import common.cn.kafei.simukraft.citizen.CitizenManager;
import common.cn.kafei.simukraft.citizen.CitizenService;
import common.cn.kafei.simukraft.citizen.CitizenSkillSnapshot;
import common.cn.kafei.simukraft.citizen.CitizenTeleportService;
import common.cn.kafei.simukraft.economy.EconomyService;
import common.cn.kafei.simukraft.entity.CitizenEntity;
import common.cn.kafei.simukraft.industrial.IndustrialControlBoxService;
import common.cn.kafei.simukraft.industrial.IndustrialDefinition;
import common.cn.kafei.simukraft.industrial.IndustrialDefinitionLoader;
import common.cn.kafei.simukraft.job.CitizenEmploymentService;
import common.cn.kafei.simukraft.job.CityJobType;
import common.cn.kafei.simukraft.material.WorkContainerService;
import common.cn.kafei.simukraft.material.WorkMaterialPolicy;
import common.cn.kafei.simukraft.material.WorkMaterialRequest;
import common.cn.kafei.simukraft.storage.SimuSqliteStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class SimuKraftCompat {

    private static final ConcurrentMap<BlockPos, CachedMaterialData> materialCache = new ConcurrentHashMap<>();
    private static final long MATERIAL_CACHE_TTL_MS = 10_000L; // 10秒TTL，用真实时间不受进/出世界gameTime重置影响

    /** 缓存 CityJobType 枚举的 toString() 结果，避免每次 extractCitizenInfo 都创建新字符串 */
    private static final ConcurrentMap<CityJobType, String> jobTypeToStringCache = new ConcurrentHashMap<>();

    private static volatile boolean initialized = false;

    public static void init() {
        if (initialized) return;
        initialized = true;

        // JIT 预热：在模组加载阶段调用高频方法，让 JIT 提前编译，避免游戏内首次调用时的 MSPT 尖峰
        warmupJit();
        SimUKraftExtra.LOGGER.info("SimuKraftCompat 预初始化完成（已在加载阶段完成JIT预热，避免游戏内MSPT尖峰）");
    }

    private static void warmupJit() {
        try {
            // 预热高频静态方法（传 null 让方法提前返回，不产生副作用）
            // 预热 100 次足以触发 JIT C2 编译
            for (int i = 0; i < 100; i++) {
                isSimuKraftLoaded();
                CityService.findPlayerCity(null, null);
                CitizenService.findCitizen(null, null);
                CityService.allCities(null);
                CitizenService.listCitizensByCity(null, null);
                EconomyService.getCityBalance(null, null);
                hasPermission(null, null, null, "MAYOR");
                findCitizenEntity(null, null);
                getCityBalance(null, null);
            }
        } catch (Exception ignored) {
            // 预热时抛异常是正常的（参数为 null），忽略即可
        }
    }

    private static class CachedMaterialData {
        final Map<Item, Integer> totalMaterials;
        final int totalBlocks;
        final long cacheTimeMs;

        CachedMaterialData(Map<Item, Integer> totalMaterials, int totalBlocks, long cacheTimeMs) {
            this.totalMaterials = totalMaterials;
            this.totalBlocks = totalBlocks;
            this.cacheTimeMs = cacheTimeMs;
        }
    }

    public static boolean isSimuKraftLoaded() {
        return true;
    }

    public static Optional<CityInfo> findPlayerCity(ServerLevel level, UUID playerId) {
        try {
            Optional<CityData> opt = CityService.findPlayerCity(level, playerId);
            if (opt.isPresent()) {
                CityData cityData = opt.get();
                return Optional.of(new CityInfo(cityData.cityId(), cityData.cityName()));
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find player city: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static Optional<CityInfo> findCity(ServerLevel level, UUID cityId) {
        try {
            Optional<CityData> opt = CityService.findCity(level, cityId);
            if (opt.isPresent()) {
                CityData cityData = opt.get();
                return Optional.of(new CityInfo(cityData.cityId(), cityData.cityName()));
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find city: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static List<UUID> getAllCityIds(ServerLevel level) {
        List<UUID> result = new ArrayList<>();
        try {
            Collection<CityData> cities = CityService.allCities(level);
            for (CityData city : cities) {
                result.add(city.cityId());
            }
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] getAllCityIds: found {} cities", result.size());
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("getAllCityIds failed: {}", e.getMessage());
        }
        return result;
    }

    public static Optional<UUID> getCityOwnerId(ServerLevel level, UUID cityId) {
        try {
            Optional<CityData> opt = CityService.findCity(level, cityId);
            if (opt.isPresent()) {
                CityData cityData = opt.get();
                for (CityMemberData member : cityData.members()) {
                    if (member.permissionLevel() == CityPermissionLevel.MAYOR) {
                        return Optional.of(member.playerId());
                    }
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get city owner: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static boolean hasPermission(ServerLevel level, UUID cityId, UUID playerId, String requiredLevel) {
        try {
            CityPermissionLevel required = CityPermissionLevel.valueOf(requiredLevel);
            return CityService.hasPermission(level, cityId, playerId, required);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to check permission: {}", e.getMessage());
            return false;
        }
    }

    public static boolean hasMemberPermission(ServerLevel level, UUID cityId, UUID playerId) {
        try {
            if (CityService.hasPermission(level, cityId, playerId, CityPermissionLevel.CITIZEN)) {
                return true;
            }
            if (CityService.hasPermission(level, cityId, playerId, CityPermissionLevel.OFFICIAL)) {
                return true;
            }
            if (CityService.hasPermission(level, cityId, playerId, CityPermissionLevel.MAYOR)) {
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to check member permission: {}", e.getMessage());
        }
        return false;
    }

    // ========== 城市操作方法（退出/删除/按名查找） ==========

    public static Optional<CityInfo> findCityByName(ServerLevel level, String cityName) {
        try {
            Optional<CityData> opt = CityService.findCityByName(level, cityName);
            if (opt.isPresent()) {
                CityData cityData = opt.get();
                return Optional.of(new CityInfo(cityData.cityId(), cityData.cityName()));
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find city by name: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static boolean isMayor(ServerLevel level, UUID cityId, UUID playerId) {
        try {
            return CityService.hasPermission(level, cityId, playerId, CityPermissionLevel.MAYOR);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to check mayor status: {}", e.getMessage());
            return false;
        }
    }

    public static boolean removePlayerFromCity(ServerLevel level, UUID cityId, UUID playerId) {
        try {
            return CityService.removePlayer(level, cityId, playerId, playerId);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to remove player from city: {}", e.getMessage());
            return false;
        }
    }

    public static boolean deleteCity(ServerLevel level, UUID cityId, UUID operatorId) {
        try {
            return CityService.deleteCity(level, cityId, operatorId,
                    CityChunkManager.get(level), CityPoiManager.get(level));
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to delete city: {}", e.getMessage());
            return false;
        }
    }

    public static List<CityMemberInfo> getCityMembers(ServerLevel level, UUID cityId) {
        List<CityMemberInfo> result = new ArrayList<>();
        try {
            Collection<CityMemberData> members = CityService.getMembers(level, cityId);
            for (CityMemberData member : members) {
                result.add(new CityMemberInfo(member.playerId(), member.playerName(), member.permissionLevel().name()));
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get city members: {}", e.getMessage());
        }
        return result;
    }

    public static void syncHudToPlayer(net.minecraft.server.level.ServerPlayer player) {
        try {
            HudSyncService.syncToPlayer(player, true);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to sync HUD to player: {}", e.getMessage());
        }
    }

    public static void syncHudToCityGroup(ServerLevel level, UUID cityId, java.util.Collection<net.minecraft.server.level.ServerPlayer> players) {
        try {
            HudSyncService.syncResolvedGroup(players, true);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to sync HUD to city group: {}", e.getMessage());
        }
    }

    public static void notifyCityGroup(java.util.Collection<net.minecraft.server.level.ServerPlayer> players, net.minecraft.network.chat.Component message) {
        try {
            CityGroupMessageService.sendResolved(players, message, message, "info", null);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to notify city group: {}", e.getMessage());
        }
    }

    public static void syncChunksToAll(ServerLevel level) {
        try {
            CityChunkSyncService.syncToAll(level);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to sync chunks: {}", e.getMessage());
        }
    }

    public static java.util.List<net.minecraft.server.level.ServerPlayer> getOnlineCityMembers(ServerLevel level, UUID cityId) {
        try {
            return CityUserGroupService.onlinePlayers(level, CityUserGroup.members(cityId));
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get online city members: {}", e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    public static List<CitizenInfo> listCitizensByCity(ServerLevel level, UUID cityId) {
        List<CitizenInfo> result = new ArrayList<>();
        try {
            List<CitizenData> citizenDataList = CitizenService.listCitizensByCity(level, cityId);
            SimUKraftExtra.LOGGER.debug("listCitizensByCity: cityId={}, citizen count={}", cityId, citizenDataList.size());
            for (CitizenData citizenData : citizenDataList) {
                try {
                    if (citizenData.dead()) {
                        SimUKraftExtra.LOGGER.debug("Citizen is dead, skipping");
                        continue;
                    }
                    CitizenInfo info = extractCitizenInfo(citizenData, level);
                    if (info != null) {
                        result.add(info);
                        SimUKraftExtra.LOGGER.debug("Added citizen: {}", info.name());
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("Failed to process citizen: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to list citizens by city: {}", e.getMessage());
        }
        return result;
    }

    public static Optional<CitizenInfo> findCitizen(ServerLevel level, UUID citizenId) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                if (citizenData.dead()) {
                    return Optional.empty();
                }
                CitizenInfo info = extractCitizenInfo(citizenData, level);
                if (info != null) {
                    return Optional.of(info);
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find citizen: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private static CitizenInfo extractCitizenInfo(CitizenData citizenData, ServerLevel level) {
        try {
            UUID uuid = citizenData.uuid();
            String name = citizenData.name();
            CityJobType jobTypeObj = citizenData.jobType();
            String jobType = jobTypeObj != null ? jobTypeToStringCache.computeIfAbsent(jobTypeObj, k -> k.toString()) : "UNEMPLOYED";
            String jobId = citizenData.jobId();
            if (jobId == null) jobId = jobType;
            double health = citizenData.health();
            double happiness = citizenData.happiness();
            String workStatus = citizenData.workStatus();
            UUID cityId = citizenData.cityId();
            String gender = citizenData.gender();
            int age = citizenData.age();
            int lifespan = citizenData.lifespan();

            int skillLevel = 1;
            int xp = 0;
            int maxLevel = 50;
            try {
                CitizenSkillSnapshot snapshot = CitizenLevelService.snapshot(citizenData, jobTypeObj);
                skillLevel = snapshot.level();
                xp = snapshot.xp();
                maxLevel = snapshot.maxLevel();
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("Failed to extract citizen level: {}", e.getMessage());
            }

            UUID homeId = citizenData.homeId();
            UUID workplaceId = citizenData.workplaceId();
            BlockPos workplacePos = citizenData.workplacePos();

            String homeInfo = "";
            if (homeId != null) {
                try {
                    CityPoiData poi = CityPoiManager.lookupPoi(homeId);
                    if (poi != null) {
                        homeInfo = formatPoiInfo(poi.type().toString(), poi.pos().toString());
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract home info: {}", e.getMessage());
                }
            }

            String workplaceInfo = "";
            String jobName = "";
            if (workplaceId != null) {
                try {
                    CityPoiData poi = CityPoiManager.lookupPoi(workplaceId);
                    if (poi != null) {
                        workplaceInfo = formatPoiInfo(poi.type().toString(), poi.pos().toString());
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract workplace info: {}", e.getMessage());
                }
            }

            if (workplacePos != null) {
                try {
                    PlacedBuildingRecord building = IndustrialControlBoxService.resolveBuilding(level, workplacePos);
                    if (building != null) {
                        IndustrialDefinitionLoader.LoadResult loadResult = IndustrialDefinitionLoader.loadForBuilding(building);
                        IndustrialDefinition definition = loadResult.definition();
                        if (definition != null) {
                            jobName = definition.jobName();
                        }
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract job name: {}", e.getMessage());
                }
            }

            int bedCount = 0;
            int unitCount = 0;
            if (homeId != null) {
                try {
                    PlacedBuildingRecord buildingRecord = PlacedBuildingService.findByPoi(level, homeId);
                    if (buildingRecord != null) {
                        bedCount = (int) buildingRecord.poiInstances().stream()
                                .filter(poi -> poi.poiType() == common.cn.kafei.simukraft.city.poi.CityPoiType.RESIDENTIAL)
                                .mapToInt(poi -> poi.capacity())
                                .sum();
                        unitCount = buildingRecord.unitInstances().size();
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract housing info: {}", e.getMessage());
                }
            }

            boolean pregnant = citizenData.pregnant();
            int pregnancyDays = 0;

            boolean married = false;
            String spouseName = "";
            String familyName = "";
            String clanName = "";

            return new CitizenInfo(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, skillLevel, xp, maxLevel, homeInfo, workplaceInfo, workplacePos, bedCount, unitCount, pregnant, pregnancyDays, married, spouseName, familyName, clanName);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to extract citizen info: {}", e.getMessage());
            return null;
        }
    }

    public static Mob findCitizenEntity(ServerLevel level, UUID citizenId) {
        try {
            CitizenEntity entity = CitizenTeleportService.findCitizenEntity(level, citizenId);
            return entity;
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to find citizen entity: {}", e.getMessage());
        }
        return null;
    }

    public static boolean teleportCitizen(ServerLevel level, UUID citizenId, Vec3 target) {
        try {
            return CitizenTeleportService.teleportCitizen(level, citizenId, target);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to teleport citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean renameCitizen(ServerLevel level, UUID citizenId, String newName) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setName(newName);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to rename citizen: {}", e.getMessage());
        }
        return false;
    }

    public static double getHungerValue(Mob mob) {
        if (!(mob instanceof CitizenEntity citizenEntity)) {
            return mob.getHealth();
        }
        try {
            return citizenEntity.getHungerValue();
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get hunger value: {}", e.getMessage());
            return mob.getHealth();
        }
    }

    public static void setHungerAndSync(ServerLevel level, Mob mob, double hunger) {
        if (!(mob instanceof CitizenEntity citizenEntity)) {
            mob.setHealth((float) Math.min(hunger, mob.getMaxHealth()));
            return;
        }
        try {
            citizenEntity.setHunger(hunger);
            CitizenService.syncEntity(level, citizenEntity);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set hunger and sync: {}", e.getMessage());
            mob.setHealth((float) Math.min(hunger, mob.getMaxHealth()));
        }
    }

    private static String formatPoiInfo(String type, String pos) {
        String displayType = switch (type) {
            case "RESIDENTIAL" -> "住宅";
            case "WORKPLACE" -> "工作点";
            case "FARM" -> "农场";
            case "FACTORY" -> "工厂";
            case "STORAGE" -> "仓库";
            case "COMMERCIAL" -> "商店";
            case "GUARD_TOWER" -> "守卫塔";
            case "COLLECTOR" -> "采集站";
            case "OTHER" -> "其他";
            default -> type;
        };

        String displayPos = pos;
        if (pos.startsWith("BlockPos{x=")) {
            int xStart = pos.indexOf("x=") + 2;
            int xEnd = pos.indexOf(",", xStart);
            int yStart = pos.indexOf("y=") + 2;
            int yEnd = pos.indexOf(",", yStart);
            int zStart = pos.indexOf("z=") + 2;
            int zEnd = pos.indexOf("}", zStart);

            try {
                int x = Integer.parseInt(pos.substring(xStart, xEnd).trim());
                int y = Integer.parseInt(pos.substring(yStart, yEnd).trim());
                int z = Integer.parseInt(pos.substring(zStart, zEnd).trim());
                displayPos = String.format("(%d,%d,%d)", x, y, z);
            } catch (Exception e) {
                displayPos = pos.substring(0, Math.min(pos.length(), 20));
            }
        }

        return displayType + " " + displayPos;
    }

    public static boolean isCitizenEntity(Entity entity) {
        return entity instanceof CitizenEntity;
    }

    public static double getCityBalance(ServerLevel level, UUID cityId) {
        try {
            return EconomyService.getCityBalance(level, cityId);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get city balance: {}", e.getMessage());
            return 0.0;
        }
    }

    public static boolean withdrawCityFunds(ServerLevel level, UUID cityId, net.minecraft.server.level.ServerPlayer actor, double amount, String reason) {
        try {
            return EconomyService.withdrawCityFunds(level, cityId, actor, amount, reason);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to withdraw city funds: {}", e.getMessage());
            return false;
        }
    }

    public static boolean depositCityFunds(ServerLevel level, UUID cityId, net.minecraft.server.level.ServerPlayer actor, double amount, String reason) {
        try {
            return EconomyService.depositCityFunds(level, cityId, actor, amount, reason);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to deposit city funds: {}", e.getMessage());
            return false;
        }
    }

    public static List<String> getBuildingCategories() {
        try {
            List<String> categories = new ArrayList<>(BuildingPackageCatalog.categories());
            if (!categories.contains("direct_give")) {
                categories.add(0, "direct_give");
            }
            return categories;
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building categories: {}", e.getMessage());
            return List.of();
        }
    }

    public static Optional<String> getBuildingCategory(ServerLevel level, UUID buildingId) {
        try {
            for (PlacedBuildingRecord record : PlacedBuildingService.getBuildings(level)) {
                if (record.buildingId().equals(buildingId)) {
                    return Optional.ofNullable(record.category());
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building category: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static Optional<BuildingInfo> getBuildingInfo(ServerLevel level, UUID buildingId) {
        try {
            for (PlacedBuildingRecord record : PlacedBuildingService.getBuildings(level)) {
                if (record.buildingId().equals(buildingId)) {
                    UUID bId = record.buildingId();
                    UUID cId = record.cityId();
                    String category = record.category();
                    int bedCount = (int) record.poiInstances().stream()
                            .filter(poi -> poi.poiType() == common.cn.kafei.simukraft.city.poi.CityPoiType.RESIDENTIAL)
                            .mapToInt(poi -> poi.capacity())
                            .sum();
                    int unitCount = record.unitInstances().size();
                    return Optional.of(new BuildingInfo(bId, cId, category, bedCount, unitCount));
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building info: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static List<Object> listBuildings(String category) {
        try {
            return new ArrayList<>(BuildingCatalog.listBuildings(category));
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to list buildings: {}", e.getMessage());
            return List.of();
        }
    }

    public static boolean fireCitizen(ServerLevel level, UUID citizenId) {
        try {
            Optional<CitizenData> result = CitizenEmploymentService.fire(level, citizenId, null, null, null, "citizen_manage_dismiss");
            return result.isPresent();
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to fire citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean exileCitizen(ServerLevel level, UUID citizenId) {
        try {
            CitizenManager.get(level).removeCitizen(citizenId);
            return true;
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to exile citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean reviveCitizen(ServerLevel level, UUID citizenId) {
        try {
            CitizenManager manager = CitizenManager.get(level);
            Optional<CitizenData> opt = manager.getCitizen(citizenId);
            if (opt.isPresent()) {
                CitizenData data = opt.get();
                if (data.dead()) {
                    data.setHealth(20.0D);
                    data.setWorkStatus(common.cn.kafei.simukraft.citizen.CitizenWorkStatus.IDLE);
                    CitizenService.save(level, citizenId);
                }
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to revive citizen: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenCityId(ServerLevel level, UUID citizenId, UUID cityId) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setCityId(cityId);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen cityId: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenName(ServerLevel level, UUID citizenId, String name) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setName(name);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen name: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenAge(ServerLevel level, UUID citizenId, int age) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setAge(age);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen age: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenGender(ServerLevel level, UUID citizenId, String gender) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setGender(gender);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen gender: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenSkinPath(ServerLevel level, UUID citizenId, String skinPath) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setSkinPath(skinPath);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen skinPath: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenHealth(ServerLevel level, UUID citizenId, double health) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                citizenData.setHealth(health);
                CitizenService.save(level, citizenId);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen health: {}", e.getMessage());
        }
        return false;
    }

    public static String getCitizenSkinPath(ServerLevel level, UUID citizenId) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                return opt.get().skinPath();
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get citizen skinPath: {}", e.getMessage());
        }
        return "";
    }

    public static int getCitizenLevel(ServerLevel level, UUID citizenId) {
        try {
            Optional<CitizenData> opt = CitizenService.findCitizen(level, citizenId);
            if (opt.isPresent()) {
                CitizenData citizenData = opt.get();
                CityJobType jobTypeObj = citizenData.jobType();
                CitizenSkillSnapshot snapshot = CitizenLevelService.snapshot(citizenData, jobTypeObj);
                return snapshot.level();
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.debug("Failed to get citizen level: {}", e.getMessage());
        }
        return 1;
    }

    public static void saveCitizenNow(ServerLevel level, UUID citizenId) {
        try {
            CitizenService.save(level, citizenId);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to save citizen: {}", e.getMessage());
        }
    }

    public static void markCitizenManagerChanged(ServerLevel level) {
        try {
            CitizenService.save(level, null);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.debug("Failed to mark citizen manager changed: {}", e.getMessage());
        }
    }

    public static void refreshEmploymentForCitizen(ServerLevel level, UUID citizenId, UUID workplaceId) {
        try {
            SimUKraftExtra.LOGGER.debug("Refreshed employment for citizen: {}", citizenId);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.debug("Failed to refresh employment: {}", e.getMessage());
        }
    }

    public static Object getCitizenManager(ServerLevel level) {
        try {
            return CitizenManager.get(level);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get citizen manager: {}", e.getMessage());
            return null;
        }
    }

    public static boolean syncCitizenEntity(ServerLevel level, Object citizenEntity) {
        try {
            if (citizenEntity instanceof CitizenEntity entity) {
                CitizenService.syncEntity(level, entity);
                return true;
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to sync citizen entity: {}", e.getMessage());
        }
        return false;
    }

    public static Class<?> getCitizenEntityClass() {
        return CitizenEntity.class;
    }

    public static Class<?> getCitizenDataClass() {
        return CitizenData.class;
    }

    public static class CityInfo {
        private final UUID cityId;
        private final String cityName;

        public CityInfo(UUID cityId, String cityName) {
            this.cityId = cityId;
            this.cityName = cityName;
        }

        public UUID cityId() {
            return cityId;
        }

        public String cityName() {
            return cityName;
        }
    }

    public static class CityMemberInfo {
        private final UUID playerId;
        private final String playerName;
        private final String permissionLevel;

        public CityMemberInfo(UUID playerId, String playerName, String permissionLevel) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.permissionLevel = permissionLevel;
        }

        public UUID playerId() { return playerId; }
        public String playerName() { return playerName; }
        public String permissionLevel() { return permissionLevel; }
    }

    public static class BuildingInfo {
        private final UUID buildingId;
        private final UUID cityId;
        private final String category;
        private final int bedCount;
        private final int unitCount;

        public BuildingInfo(UUID buildingId, UUID cityId, String category, int bedCount, int unitCount) {
            this.buildingId = buildingId;
            this.cityId = cityId;
            this.category = category;
            this.bedCount = bedCount;
            this.unitCount = unitCount;
        }

        public UUID buildingId() { return buildingId; }
        public UUID cityId() { return cityId; }
        public String category() { return category; }
        public int bedCount() { return bedCount; }
        public int unitCount() { return unitCount; }
    }

    public static class CitizenInfo {
        private final UUID uuid;
        private final String name;
        private final String jobType;
        private final String jobId;
        private final String jobName;
        private final double health;
        private final double happiness;
        private final String workStatus;
        private final UUID cityId;
        private final String gender;
        private final int age;
        private final int lifespan;
        private final int level;
        private final int xp;
        private final int maxLevel;
        private final String homeInfo;
        private final String workplaceInfo;
        private final BlockPos workplacePos;
        private final int bedCount;
        private final int unitCount;
        private final boolean pregnant;
        private final int pregnancyDays;
        private final boolean married;
        private final String spouseName;
        private final String familyName;
        private final String clanName;

        public CitizenInfo(UUID uuid, String name, String jobType, String jobId, String jobName, double health, double happiness, String workStatus, UUID cityId, String gender, int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo) {
            this(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, level, xp, maxLevel, homeInfo, workplaceInfo, null, 0, 0, false, 0, false, "", "", "");
        }

        public CitizenInfo(UUID uuid, String name, String jobType, String jobId, String jobName, double health, double happiness, String workStatus, UUID cityId, String gender, int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo, int bedCount, int unitCount) {
            this(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, level, xp, maxLevel, homeInfo, workplaceInfo, null, bedCount, unitCount, false, 0, false, "", "", "");
        }

        public CitizenInfo(UUID uuid, String name, String jobType, String jobId, String jobName, double health, double happiness, String workStatus, UUID cityId, String gender, int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo, int bedCount, int unitCount, boolean pregnant, int pregnancyDays) {
            this(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, level, xp, maxLevel, homeInfo, workplaceInfo, null, bedCount, unitCount, pregnant, pregnancyDays, false, "", "", "");
        }

        public CitizenInfo(UUID uuid, String name, String jobType, String jobId, String jobName, double health, double happiness, String workStatus, UUID cityId, String gender, int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo, int bedCount, int unitCount, boolean pregnant, int pregnancyDays, boolean married, String spouseName) {
            this(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, level, xp, maxLevel, homeInfo, workplaceInfo, null, bedCount, unitCount, pregnant, pregnancyDays, married, spouseName, "", "");
        }

        public CitizenInfo(UUID uuid, String name, String jobType, String jobId, String jobName, double health, double happiness, String workStatus, UUID cityId, String gender, int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo, BlockPos workplacePos, int bedCount, int unitCount, boolean pregnant, int pregnancyDays, boolean married, String spouseName, String familyName, String clanName) {
            this.uuid = uuid;
            this.name = name;
            this.jobType = jobType;
            this.jobId = jobId;
            this.jobName = jobName;
            this.health = health;
            this.happiness = happiness;
            this.workStatus = workStatus;
            this.cityId = cityId;
            this.gender = gender;
            this.age = age;
            this.lifespan = lifespan;
            this.level = level;
            this.xp = xp;
            this.maxLevel = maxLevel;
            this.homeInfo = homeInfo;
            this.workplaceInfo = workplaceInfo;
            this.workplacePos = workplacePos;
            this.bedCount = bedCount;
            this.unitCount = unitCount;
            this.pregnant = pregnant;
            this.pregnancyDays = pregnancyDays;
            this.married = married;
            this.spouseName = spouseName;
            this.familyName = familyName;
            this.clanName = clanName;
        }

        public UUID uuid() { return uuid; }
        public String name() { return name; }
        public String gender() { return gender; }
        public int age() { return age; }
        public int lifespan() { return lifespan; }
        public int level() { return level; }
        public int xp() { return xp; }
        public int maxLevel() { return maxLevel; }
        public String homeInfo() { return homeInfo; }
        public String workplaceInfo() { return workplaceInfo; }
        public BlockPos workplacePos() { return workplacePos; }
        public String jobType() { return jobType; }
        public String jobId() { return jobId; }
        public String jobName() { return jobName; }
        public double health() { return health; }
        public double happiness() { return happiness; }
        public String workStatus() { return workStatus; }
        public UUID cityId() { return cityId; }
        public int bedCount() { return bedCount; }
        public int unitCount() { return unitCount; }
        public boolean pregnant() { return pregnant; }
        public int pregnancyDays() { return pregnancyDays; }
        public boolean married() { return married; }
        public String spouseName() { return spouseName; }
        public String familyName() { return familyName; }
        public String clanName() { return clanName; }
    }

    public static class ActiveBuildTask {
        private final BlockPos position;
        private final UUID buildingId;
        private final UUID cityId;
        private final Map<Item, Integer> requiredMaterials;

        public ActiveBuildTask(BlockPos position, UUID buildingId, UUID cityId, Map<Item, Integer> requiredMaterials) {
            this.position = position;
            this.buildingId = buildingId;
            this.cityId = cityId;
            this.requiredMaterials = requiredMaterials != null ? requiredMaterials : new HashMap<>();
        }

        public BlockPos position() { return position; }
        public UUID buildingId() { return buildingId; }
        public UUID cityId() { return cityId; }
        public Map<Item, Integer> requiredMaterials() { return requiredMaterials; }
    }

    public static List<ActiveBuildTask> getActiveBuildTasks(ServerLevel level) {
        return getActiveBuildTasks(level, java.util.Collections.emptySet());
    }

    public static List<ActiveBuildTask> getActiveBuildTasks(ServerLevel level, Set<Item> shopItems) {
        List<ActiveBuildTask> result = new ArrayList<>();
        List<ActiveBuildTask> precise = getActiveBuildTasksPrecise(level, shopItems);
        if (!precise.isEmpty()) {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式获取到{}个活跃建造任务", precise.size());
            return precise;
        }
        return result;
    }

    private static List<ActiveBuildTask> getActiveBuildTasksPrecise(ServerLevel level, Set<Item> shopItems) {
        long totalStart = System.nanoTime();
        List<ActiveBuildTask> result = new ArrayList<>();
        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式开始扫描, level={}, 商店物品{}种", level.dimension().location(), shopItems.size());

        try {
            List<BuildingTaskData> allTasks = SimuSqliteStorage.loadBuildingTasks(level);
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 从 SQLite 加载到{}个建造任务", allTasks.size());

            for (BuildingTaskData taskData : allTasks) {
                try {
                    if (taskData == null) continue;

                    UUID citizenId = taskData.citizenId();
                    if (citizenId == null) continue;

                    if (!BuilderConstructionService.hasActiveBuildTask(level, citizenId)) {
                        continue;
                    }

                    BlockPos buildBoxPos = taskData.buildBoxPos();
                    UUID cityId = taskData.cityId();
                    int currentBlockIndex = taskData.currentBlockIndex();
                    String status = taskData.status();

                    if (buildBoxPos == null) {
                        SimUKraftExtra.LOGGER.warn("[BuilderSupply] 任务 buildBoxPos 为 null，跳过");
                        continue;
                    }

                    BuildingTaskStatus taskStatus = BuildingTaskStatus.from(status);
                    if (taskStatus == BuildingTaskStatus.COMPLETED
                            || taskStatus == BuildingTaskStatus.INTERRUPTED
                            || taskStatus.isPaused()) {
                        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 任务已暂停或完成: {}", status);
                        continue;
                    }

                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 正在计算材料: buildBox={}, 进度={}, 状态={}", buildBoxPos, currentBlockIndex, status);
                    Map<Item, Integer> materials = calculateRemainingMaterials(buildBoxPos, taskData, currentBlockIndex, shopItems, level.getGameTime());

                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 任务: buildBox={}, 进度={}, 状态={}, 需{}种材料",
                            buildBoxPos, currentBlockIndex, status, materials.size());

                    result.add(new ActiveBuildTask(buildBoxPos, citizenId, cityId, materials));
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 处理单个任务失败: {}", e.toString());
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 精确模式获取任务失败: {}", e.getMessage());
        }
        long totalTime = System.nanoTime() - totalStart;
        SimUKraftExtra.LOGGER.info("[BuilderSupply-Timing] 精确模式总耗时: {}ms, 返回任务数: {}",
                totalTime / 1_000_000, result.size());
        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式扫描完成, 返回{}个任务", result.size());
        return result;
    }

    private static Map<Item, Integer> calculateRemainingMaterials(BlockPos buildBoxPos, BuildingTaskData taskObj,
                                                                     int currentBlockIndex, Set<Item> shopItems,
                                                                     long gameTime) {
        Map<Item, Integer> result = new HashMap<>();
        try {
            // 先加载结构（获取 totalBlocks 用于缓存验证，第二次进世界时同一位置可能换了建筑）
            Optional<BuildingStructure> structureOpt = BuildingStructureService.loadStructure(taskObj);
            if (structureOpt.isEmpty()) {
                SimUKraftExtra.LOGGER.debug("[BuilderSupply] 无法加载建筑结构: {}", taskObj.buildingFileName());
                return result;
            }
            BuildingStructure structure = structureOpt.get();
            List<BuildingBlockData> blocks = BuildingStructureService.resolvePlacedBlocks(
                    structure, taskObj.origin(), taskObj.rotationDegrees());

            if (blocks == null || blocks.isEmpty()) return result;

            int totalBlocks = blocks.size();
            int safeIndex = Math.max(0, Math.min(currentBlockIndex, totalBlocks));

            // 用 totalBlocks + 真实时间TTL 双重验证缓存（totalBlocks不同说明建筑换了，真实时间不受进/出世界gameTime重置影响）
            CachedMaterialData cached = materialCache.get(buildBoxPos);
            long nowMs = System.currentTimeMillis();
            boolean cacheValid = cached != null
                    && cached.totalBlocks == totalBlocks
                    && (nowMs - cached.cacheTimeMs) < MATERIAL_CACHE_TTL_MS;

            Map<Item, Integer> totalMaterials;

            if (cacheValid) {
                totalMaterials = cached.totalMaterials;
            } else {
                totalMaterials = new HashMap<>();
                int[] stats = {0, 0, 0, 0, 0};
                Map<String, Integer> skippedStates = new HashMap<>();

                for (BuildingBlockData blockData : blocks) {
                    processBlockData(blockData, totalMaterials, shopItems, stats, skippedStates);
                }

                materialCache.put(buildBoxPos, new CachedMaterialData(
                        new HashMap<>(totalMaterials), totalBlocks, nowMs));
            }

            // 建筑还没开始：直接返回
            if (safeIndex <= 0) {
                result.putAll(totalMaterials);
                return result;
            }

            result.putAll(totalMaterials);
            int[] stats = {0, 0, 0, 0, 0};
            Map<String, Integer> skipped = new HashMap<>();

            for (int i = 0; i < safeIndex && i < blocks.size(); i++) {
                subtractBlockMaterial(blocks.get(i), result, shopItems, stats, skipped);
            }

            result.values().removeIf(c -> c <= 0);

        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 计算材料需求失败: {}", e.toString());
        }
        return result;
    }

    private static void subtractBlockMaterial(BuildingBlockData blockData, Map<Item, Integer> remaining,
                                                Set<Item> shopItems, int[] stats, Map<String, Integer> skipped) {
        if (blockData == null) { stats[0]++; return; }
        try {
            net.minecraft.world.level.block.state.BlockState state = blockData.state();
            if (state == null) { stats[1]++; return; }
            String stateName = state.toString();

            if (stateName.contains("minecraft:air") || stateName.contains("minecraft:cave_air")
                    || stateName.contains("minecraft:void_air")) {
                return;
            }

            WorkMaterialRequest request = WorkMaterialPolicy.requestForBlock(state);
            if (request == null) { stats[2]++; recordSkipped(skipped, stateName); return; }

            boolean isEmpty = request.isEmpty();
            if (isEmpty) { stats[3]++; recordSkipped(skipped, stateName); return; }

            Set<Item> acceptedItems = request.acceptedItems();
            if (acceptedItems == null || acceptedItems.isEmpty()) { stats[4]++; recordSkipped(skipped, stateName); return; }

            String statePrefix = extractWoodPrefix(stateName);
            Item chosenItem = null;

            if (shopItems != null && !shopItems.isEmpty() && statePrefix != null) {
                for (Item item : acceptedItems) {
                    if (shopItems.contains(item)) {
                        String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                        if (itemKey.contains("minecraft:" + statePrefix)) {
                            chosenItem = item;
                            break;
                        }
                    }
                }
            }
            if (chosenItem == null && shopItems != null && !shopItems.isEmpty()) {
                for (Item item : acceptedItems) {
                    if (shopItems.contains(item)) {
                        chosenItem = item;
                        break;
                    }
                }
            }
            if (chosenItem == null && statePrefix != null) {
                for (Item item : acceptedItems) {
                    String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                    if (itemKey.contains("minecraft:" + statePrefix)) {
                        chosenItem = item;
                        break;
                    }
                }
            }
            if (chosenItem == null) {
                chosenItem = acceptedItems.iterator().next();
            }
            if (chosenItem != null) {
                remaining.merge(chosenItem, -1, Integer::sum);
            } else {
                stats[4]++; recordSkipped(skipped, stateName);
            }
        } catch (Exception e) {
            stats[4]++;
        }
    }

    private static void processBlockData(BuildingBlockData blockData, Map<Item, Integer> materials, Set<Item> shopItems,
                                          int[] stats, Map<String, Integer> skippedStates) {
        if (blockData == null) { stats[0]++; return; }
        try {
            net.minecraft.world.level.block.state.BlockState state = blockData.state();
            if (state == null) { stats[1]++; return; }
            String stateName = state.toString();

            if (stateName.contains("minecraft:air") || stateName.contains("minecraft:cave_air")
                    || stateName.contains("minecraft:void_air")) {
                return;
            }

            WorkMaterialRequest request = WorkMaterialPolicy.requestForBlock(state);
            if (request == null) { stats[2]++; recordSkipped(skippedStates, stateName); return; }

            boolean isEmpty = request.isEmpty();
            if (isEmpty) { stats[3]++; recordSkipped(skippedStates, stateName); return; }

            Set<Item> acceptedItems = request.acceptedItems();
            if (acceptedItems == null || acceptedItems.isEmpty()) { stats[4]++; recordSkipped(skippedStates, stateName); return; }

            String statePrefix = extractWoodPrefix(stateName);
            Item chosenItem = null;

            if (shopItems != null && !shopItems.isEmpty() && statePrefix != null) {
                for (Item item : acceptedItems) {
                    if (shopItems.contains(item)) {
                        String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                        if (itemKey.contains("minecraft:" + statePrefix)) {
                            chosenItem = item;
                            break;
                        }
                    }
                }
            }
            if (chosenItem == null && shopItems != null && !shopItems.isEmpty()) {
                for (Item item : acceptedItems) {
                    if (shopItems.contains(item)) {
                        chosenItem = item;
                        break;
                    }
                }
            }
            if (chosenItem == null && statePrefix != null) {
                for (Item item : acceptedItems) {
                    String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                    if (itemKey.contains("minecraft:" + statePrefix)) {
                        chosenItem = item;
                        break;
                    }
                }
            }
            if (chosenItem == null) {
                chosenItem = acceptedItems.iterator().next();
            }
            if (chosenItem != null) {
                materials.merge(chosenItem, 1, Integer::sum);
            } else {
                stats[4]++; recordSkipped(skippedStates, stateName);
            }
        } catch (Exception e) {
            stats[4]++;
        }
    }

    private static void recordSkipped(Map<String, Integer> skippedStates, String stateName) {
        if (skippedStates.size() >= 50) return;
        skippedStates.merge(stateName, 1, Integer::sum);
    }

    private static String extractWoodPrefix(String stateName) {
        if (stateName == null) return null;
        int idx = stateName.indexOf("minecraft:");
        if (idx < 0) return null;
        String sub = stateName.substring(idx + 10);
        int end = 0;
        for (int i = 0; i < sub.length(); i++) {
            char c = sub.charAt(i);
            if (c == '_' || Character.isLetter(c)) {
                end = i + 1;
            } else {
                break;
            }
        }
        String fullName = sub.substring(0, end);
        String[] suffixes = {"_stairs", "_slab", "_fence", "_fence_gate", "_door", "_trapdoor", "_button", "_pressure_plate", "_sign", "_wall", "_leaves", "_log", "_wood", "_planks"};
        for (String suffix : suffixes) {
            if (fullName.endsWith(suffix)) {
                return fullName.substring(0, fullName.length() - suffix.length());
            }
        }
        return fullName;
    }

    public static List<BlockPos> getAdjacentContainers(ServerLevel level, BlockPos workBlockPos) {
        List<BlockPos> result = new ArrayList<>();
        if (level == null || workBlockPos == null) return result;
        try {
            List<BlockPos> containers = WorkContainerService.adjacentContainers(level, workBlockPos);
            result.addAll(containers);
        } catch (Exception ignored) {
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                BlockPos candidate = workBlockPos.relative(dir);
                if (level.getBlockEntity(candidate) instanceof net.minecraft.world.Container) {
                    result.add(candidate);
                }
            }
        }
        return result;
    }

    public static void markMaterialCacheDirty(ServerLevel level, BlockPos buildBoxPos) {
        if (level == null || buildBoxPos == null) return;
        materialCache.remove(buildBoxPos);
        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 已清除建筑材料需求缓存 (建造盒{})，主模组 WorkMaterialCache 将在下次材料检查时自动刷新", buildBoxPos);
    }

    // ===== 道路建造任务 =====

    /**
     * 创建道路建造任务。
     * 通过反射调用主模组的 BuilderConstructionService.startTask() 创建建造任务。
     * 道路被当作一个特殊的建筑任务处理，使用 "road" 分类。
     */
    public static boolean createRoadBuildTask(ServerPlayer player, com.sim.u.kraft.road.RoadTemplate template,
                                               BlockPos origin, Direction direction, int length,
                                               com.sim.u.kraft.road.SlopeMode slopeMode, double slopeAngle,
                                               com.sim.u.kraft.road.CurveMode curveMode, double curvature, double arcRadius) {
        try {
            ServerLevel level = player.serverLevel();

            java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> blocks =
                    com.sim.u.kraft.road.RoadStretchService.generateBlocks(
                            template, origin, direction, length,
                            slopeMode, slopeAngle, curveMode, curvature, arcRadius, level);

            if (blocks.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[RoadBuild] 生成的道路方块为空");
                return false;
            }

            UUID cityId = null;
            double baseCost = 0;
            double materialCost = 0;
            java.util.Map<Item, Integer> playerMaterialsConsumed = new java.util.HashMap<>();

            // 模板基础价格扣款
            baseCost = template.amount() * length;
            if (baseCost > 0) {
                Optional<CityInfo> cityOpt = findPlayerCity(level, player.getUUID());
                if (cityOpt.isEmpty()) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.simukraftextra.road.no_city")
                            .withStyle(net.minecraft.ChatFormatting.RED));
                    return false;
                }
                CityInfo city = cityOpt.get();
                cityId = city.cityId();
                boolean deducted = SimuKraftCompat.withdrawCityFunds(level, city.cityId(), player, baseCost, "道路建造(基础价)");
                if (!deducted) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.simukraftextra.road.insufficient_funds", baseCost)
                            .withStyle(net.minecraft.ChatFormatting.RED));
                    return false;
                }
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a扣除基础费用: ￥" + String.format("%.1f", baseCost)));
            }

            // 材料需求检查
            if (com.sim.u.kraft.extra.Config.ENABLE_ROAD_MATERIAL.get()) {
                java.util.Map<Item, Integer> materials =
                        com.sim.u.kraft.road.RoadStretchService.calculateItemMaterials(template, length);

                if (com.sim.u.kraft.extra.Config.ENABLE_ROAD_AUTO_BUY.get()) {
                    // 自动从商店购买
                    Optional<CityInfo> cityOpt = findPlayerCity(level, player.getUUID());
                    if (cityOpt.isEmpty()) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.simukraftextra.road.no_city")
                                .withStyle(net.minecraft.ChatFormatting.RED));
                        return false;
                    }
                    CityInfo city = cityOpt.get();
                    if (cityId == null) cityId = city.cityId();
                    PurchaseResult pr = purchaseRoadMaterials(level, city.cityId(), city.cityName(), materials);
                    if (!pr.success) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.simukraftextra.road.material_purchase_failed")
                                .withStyle(net.minecraft.ChatFormatting.RED));
                        return false;
                    }
                    materialCost = pr.totalCost;
                    if (materialCost > 0) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                                "§a扣除材料购买费用: ￥" + String.format("%.1f", materialCost)));
                    }
                } else {
                    // 检查玩家背包是否有足够材料
                    String missing = checkPlayerMaterials(player, materials);
                    if (missing != null) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.simukraftextra.road.missing_materials", missing)
                                .withStyle(net.minecraft.ChatFormatting.RED));
                        return false;
                    }
                    playerMaterialsConsumed = consumePlayerMaterials(player, materials);
                }
            }

            Map<BlockPos, net.minecraft.world.level.block.state.BlockState> originalStates =
                    com.sim.u.kraft.road.RoadUndoStack.captureOriginalStates(level, blocks.keySet());

            for (java.util.Map.Entry<BlockPos, net.minecraft.world.level.block.state.BlockState> entry : blocks.entrySet()) {
                level.setBlock(entry.getKey(), entry.getValue(), 3);
            }

            String desc = String.format("道路生成: %s %d格 (%d方块)", template.displayName(), length, blocks.size());
            com.sim.u.kraft.road.RoadUndoStack.push(player, desc, blocks, originalStates,
                    cityId, baseCost, materialCost, playerMaterialsConsumed);

            // 同步撤销状态给客户端
            boolean canUndo = com.sim.u.kraft.road.RoadUndoStack.canUndo(player);
            String undoDesc = com.sim.u.kraft.road.RoadUndoStack.getUndoDescription(player);
            player.connection.send(new com.sim.u.kraft.road.network.RoadUndoStatePacket(canUndo, undoDesc));

            SimUKraftExtra.LOGGER.info("[RoadBuild] 道路建造完成: 模板={}, 方向={}, 长度={}, 方块数={}, 基础费={}, 材料费={}",
                    template.id(), direction.getName(), length, blocks.size(), baseCost, materialCost);
            return true;

        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[RoadBuild] 创建道路任务失败: {}", e.getMessage());
            return false;
        }
    }

    private static class PurchaseResult {
        final boolean success;
        final double totalCost;
        PurchaseResult(boolean success, double totalCost) {
            this.success = success;
            this.totalCost = totalCost;
        }
    }

    private static PurchaseResult purchaseRoadMaterials(ServerLevel level, java.util.UUID cityId, String cityName,
                                                   java.util.Map<Item, Integer> materials) {
        if (materials == null || materials.isEmpty()) return new PurchaseResult(true, 0);
        double totalCost = 0;
        try {
            java.util.List<com.sim.u.kraft.shop.ShopItem> shopItems = com.sim.u.kraft.shop.ShopConfig.loadShop("default");
            java.util.Map<String, com.sim.u.kraft.shop.ShopItem> shopItemMap = new java.util.HashMap<>();
            for (com.sim.u.kraft.shop.ShopItem si : shopItems) {
                shopItemMap.put(si.itemKey(), si);
            }

            for (java.util.Map.Entry<Item, Integer> entry : materials.entrySet()) {
                String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(entry.getKey()).toString();
                com.sim.u.kraft.shop.ShopItem shopItem = shopItemMap.get(itemKey);
                if (shopItem == null || shopItem.buyPrice() <= 0) {
                    SimUKraftExtra.LOGGER.warn("[RoadBuild] 商店中未找到材料: {}", itemKey);
                    continue;
                }
                com.sim.u.kraft.shop.ShopService.BuyResult result =
                        com.sim.u.kraft.shop.ShopService.buyItemForCity(level, cityId, cityName, shopItem, entry.getValue());
                if (!result.success()) {
                    SimUKraftExtra.LOGGER.warn("[RoadBuild] 购买材料失败: {} x {}, 原因: {}",
                            itemKey, entry.getValue(), result.errorMessage());
                    return new PurchaseResult(false, totalCost);
                }
                totalCost += shopItem.buyPrice() * entry.getValue();
            }
            return new PurchaseResult(true, totalCost);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[RoadBuild] 购买道路材料异常: {}", e.getMessage());
            return new PurchaseResult(false, totalCost);
        }
    }

    private static String checkPlayerMaterials(ServerPlayer player, java.util.Map<Item, Integer> materials) {
        if (materials == null || materials.isEmpty()) return null;
        for (java.util.Map.Entry<Item, Integer> entry : materials.entrySet()) {
            int available = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(entry.getKey())) {
                    available += stack.getCount();
                }
            }
            if (available < entry.getValue()) {
                String itemName = entry.getKey().getDescription().getString();
                return itemName + " (需要" + entry.getValue() + ", 拥有" + available + ")";
            }
        }
        return null;
    }

    private static java.util.Map<Item, Integer> consumePlayerMaterials(ServerPlayer player, java.util.Map<Item, Integer> materials) {
        java.util.Map<Item, Integer> consumed = new java.util.HashMap<>();
        if (materials == null || materials.isEmpty()) return consumed;
        for (java.util.Map.Entry<Item, Integer> entry : materials.entrySet()) {
            int remaining = entry.getValue();
            int startedRemaining = remaining;
            for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(entry.getKey())) {
                    int take = Math.min(stack.getCount(), remaining);
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            int actuallyConsumed = startedRemaining - remaining;
            if (actuallyConsumed > 0) {
                consumed.put(entry.getKey(), actuallyConsumed);
            }
        }
        return consumed;
    }
}
