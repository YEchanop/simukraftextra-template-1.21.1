package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class SimuKraftCompat {
    private static volatile boolean initialized = false;
    private static boolean simuKraftLoaded = false;

    /** 缓存 CityPermissionLevel.valueOf() 的结果，避免每次 hasPermission 调用都反射 */
    private static final Map<String, Object> permissionLevelCache = new ConcurrentHashMap<>();

    /** 缓存 CityJobType 枚举的 toString() 结果，避免每次 extractCitizenInfo 都创建新字符串 */
    private static final Map<Object, String> jobTypeToStringCache = new ConcurrentHashMap<>();

    /** 缓存 CityPermissionLevel 枚举常量，避免 hasMemberPermission 每次反射 getField().get() */
    private static Object citizenPermissionLevel;
    private static Object officialPermissionLevel;
    private static Object mayorPermissionLevel;

    /** 缓存 LoadResult.definition() 方法 */
    private static Method loadResultDefinitionMethod;
    private static MethodHandle loadResultDefinitionHandle;

    /** 缓存 CitizenData.setDead() 方法 */
    private static Method citizenDataSetDeadMethod;
    private static MethodHandle citizenDataSetDeadHandle;

    private static Class<?> cityServiceClass;
    private static Class<?> citizenServiceClass;
    private static Class<?> citizenTeleportServiceClass;
    private static Class<?> citizenDataClass;
    private static Class<?> cityDataClass;
    private static Class<?> cityPermissionLevelClass;
    private static Class<?> citizenEntityClass;
    private static Class<?> economyServiceClass;

    private static Method findPlayerCityMethod;
    private static MethodHandle findPlayerCityHandle;
    private static Method findCityMethod;
    private static MethodHandle findCityHandle;
    private static Method getAllCitiesMethod;
    private static MethodHandle getAllCitiesHandle;
    private static Method hasPermissionMethod;
    private static MethodHandle hasPermissionHandle;
    private static Method listCitizensByCityMethod;
    private static MethodHandle listCitizensByCityHandle;
    private static Method findCitizenMethod;
    private static MethodHandle findCitizenHandle;
    private static Method findCitizenEntityMethod;
    private static MethodHandle findCitizenEntityHandle;
    private static Method teleportCitizenMethod;
    private static MethodHandle teleportCitizenHandle;
    private static Method syncEntityMethod;
    private static MethodHandle syncEntityHandle;
    private static Method setHungerMethod;
    private static MethodHandle setHungerHandle;
    private static Method getHungerValueMethod;
    private static MethodHandle getHungerValueHandle;
    private static Method getCityBalanceMethod;
    private static MethodHandle getCityBalanceHandle;
    private static Method withdrawCityFundsMethod;
    private static MethodHandle withdrawCityFundsHandle;
    private static Method depositCityFundsMethod;
    private static MethodHandle depositCityFundsHandle;

    private static Method cityDataCityIdMethod;
    private static MethodHandle cityDataCityIdHandle;
    private static Method cityDataCityNameMethod;
    private static MethodHandle cityDataCityNameHandle;
    private static Method cityDataOwnerIdMethod;
    private static MethodHandle cityDataOwnerIdHandle;
    private static Method citizenDataUuidMethod;
    private static MethodHandle citizenDataUuidHandle;
    private static Method citizenDataNameMethod;
    private static MethodHandle citizenDataNameHandle;
    private static Method citizenDataJobTypeMethod;
    private static MethodHandle citizenDataJobTypeHandle;
    private static Method citizenDataJobIdMethod;
    private static MethodHandle citizenDataJobIdHandle;
    private static Method citizenDataHealthMethod;
    private static MethodHandle citizenDataHealthHandle;
    private static Method citizenDataHappinessMethod;
    private static MethodHandle citizenDataHappinessHandle;
    private static Method citizenDataWorkStatusMethod;
    private static MethodHandle citizenDataWorkStatusHandle;
    private static Method citizenDataDeadMethod;
    private static MethodHandle citizenDataDeadHandle;
    private static Method citizenDataCityIdMethod;
    private static MethodHandle citizenDataCityIdHandle;
    private static Method citizenDataGenderMethod;
    private static MethodHandle citizenDataGenderHandle;
    private static Method citizenDataAgeMethod;
    private static MethodHandle citizenDataAgeHandle;
    private static Method citizenDataLifespanMethod;
    private static MethodHandle citizenDataLifespanHandle;
    private static Method citizenDataHomeIdMethod;
    private static MethodHandle citizenDataHomeIdHandle;
    private static Method citizenDataWorkplaceIdMethod;
    private static MethodHandle citizenDataWorkplaceIdHandle;
    private static Method citizenDataWorkplacePosMethod;
    private static MethodHandle citizenDataWorkplacePosHandle;
    private static Method citizenDataPregnantMethod;
    private static MethodHandle citizenDataPregnantHandle;
    private static Method citizenDataPregnancyDaysMethod;
    private static MethodHandle citizenDataPregnancyDaysHandle;
    private static Method citizenDataMarriedMethod;
    private static MethodHandle citizenDataMarriedHandle;
    private static Method citizenDataSpouseIdMethod;
    private static MethodHandle citizenDataSpouseIdHandle;
    private static Method citizenDataSpouseNameMethod;
    private static MethodHandle citizenDataSpouseNameHandle;
    private static Method citizenDataFamilyNameMethod;
    private static MethodHandle citizenDataFamilyNameHandle;
    private static Method citizenDataClanNameMethod;
    private static MethodHandle citizenDataClanNameHandle;
    private static Class<?> cityJobTypeClass;
    private static Class<?> citizenLevelServiceClass;
    private static Method levelServiceSnapshotMethod;
    private static MethodHandle levelServiceSnapshotHandle;
    private static Class<?> citizenSkillSnapshotClass;
    private static Method skillSnapshotLevelMethod;
    private static MethodHandle skillSnapshotLevelHandle;
    private static Method skillSnapshotXpMethod;
    private static MethodHandle skillSnapshotXpHandle;
    private static Method skillSnapshotMaxLevelMethod;
    private static MethodHandle skillSnapshotMaxLevelHandle;
    
    private static Class<?> citizenEmploymentServiceClass;
    private static Method employmentServiceFireMethod;
    private static MethodHandle employmentServiceFireHandle;
    private static Method employmentServiceAssignWorkplaceMethod;
    private static MethodHandle employmentServiceAssignWorkplaceHandle;
    private static Method employmentServiceRefreshCitizenMethod;
    private static MethodHandle employmentServiceRefreshCitizenHandle;
    private static Class<?> citizenManagerClass;
    private static Method citizenManagerGetMethod;
    private static MethodHandle citizenManagerGetHandle;
    private static Method citizenManagerRemoveCitizenMethod;
    private static MethodHandle citizenManagerRemoveCitizenHandle;
    private static Method citizenManagerSaveCitizenNowMethod;
    private static MethodHandle citizenManagerSaveCitizenNowHandle;
    private static Method citizenManagerReviveCitizenMethod;
    private static MethodHandle citizenManagerReviveCitizenHandle;
    private static Method citizenManagerMarkChangedMethod;
    private static MethodHandle citizenManagerMarkChangedHandle;
    private static Method citizenDataSetCityIdMethod;
    private static MethodHandle citizenDataSetCityIdHandle;
    private static Method citizenDataSetNameMethod;
    private static MethodHandle citizenDataSetNameHandle;
    private static Method citizenDataSetAgeMethod;
    private static MethodHandle citizenDataSetAgeHandle;
    private static Method citizenDataSetGenderMethod;
    private static MethodHandle citizenDataSetGenderHandle;
    private static Method citizenDataSetSkinPathMethod;
    private static MethodHandle citizenDataSetSkinPathHandle;
    private static Method citizenDataSetHealthMethod;
    private static MethodHandle citizenDataSetHealthHandle;
    private static Method citizenDataSkinPathMethod;
    private static MethodHandle citizenDataSkinPathHandle;
    private static Class<?> cityPoiManagerClass;
    private static Method cityPoiLookupMethod;
    private static MethodHandle cityPoiLookupHandle;
    private static Class<?> cityPoiDataClass;
    private static Method cityPoiTypeMethod;
    private static MethodHandle cityPoiTypeHandle;
    private static Method cityPoiPosMethod;
    private static MethodHandle cityPoiPosHandle;
    
    private static Class<?> industrialDefinitionLoaderClass;
    private static Method industrialDefinitionLoaderLoadMethod;
    private static MethodHandle industrialDefinitionLoaderLoadHandle;
    private static Class<?> industrialControlBoxServiceClass;
    private static Method industrialControlBoxResolveBuildingMethod;
    private static MethodHandle industrialControlBoxResolveBuildingHandle;
    private static Class<?> industrialDefinitionClass;
    private static Method industrialDefinitionJobNameMethod;
    private static MethodHandle industrialDefinitionJobNameHandle;
    
    private static Class<?> placedBuildingServiceClass;
    private static Method placedBuildingServiceGetMethod;
    private static MethodHandle placedBuildingServiceGetHandle;
    private static Class<?> placedBuildingRecordClass;
    private static Method placedBuildingRecordBedCountMethod;
    private static MethodHandle placedBuildingRecordBedCountHandle;
    private static Method placedBuildingRecordUnitCountMethod;
    private static MethodHandle placedBuildingRecordUnitCountHandle;
    private static Method placedBuildingRecordCategoryMethod;
    private static MethodHandle placedBuildingRecordCategoryHandle;
    private static Method placedBuildingRecordBuildingIdMethod;
    private static MethodHandle placedBuildingRecordBuildingIdHandle;
    private static Method placedBuildingRecordCityIdMethod;
    private static MethodHandle placedBuildingRecordCityIdHandle;

    private static Class<?> buildingPackageCatalogClass;
    private static Method buildingPackageCatalogCategoriesMethod;

    private static Class<?> buildingCatalogClass;
    private static Method buildingCatalogListBuildingsMethod;

    private static Class<?> builderConstructionServiceClass;
    private static Method builderConstructionServiceGetActiveTasksMethod;
    private static java.lang.reflect.Field builderConstructionServiceLevelRuntimesField;
    private static Method builderConstructionServiceRuntimeMethod;
    private static java.lang.reflect.Field levelRuntimeTasksByCitizenField;
    private static java.lang.reflect.Field taskRuntimeTaskField;
    private static java.lang.reflect.Field taskRuntimeMissingMaterialNameField;
    private static Method builderConstructionServiceResolveCachedMethod;
    private static Method cachedStructureBlocksMethod;
    private static Method buildingBlockDataStateMethod;
    private static Class<?> workMaterialPolicyClass;
    private static Method workMaterialPolicyRequestForBlockMethod;
    private static Class<?> workMaterialRequestClass;
    private static Method workMaterialRequestAcceptedItemsMethod;
    private static Method workMaterialRequestIsEmptyMethod;
    private static Method workContainerServiceAdjacentContainersMethod;

    private static Class<?> buildingTaskDataClass;
    private static java.lang.reflect.Field buildingTaskDataPosField;
    private static java.lang.reflect.Field buildingTaskDataBuildingIdField;
    private static java.lang.reflect.Field buildingTaskDataCityIdField;
    private static java.lang.reflect.Method buildingTaskDataGetMaterialsMethod;
    private static MethodHandle buildingTaskDataGetMaterialsHandle;

    /**
     * 建筑材料需求缓存。
     * key: 建造盒子位置 (BlockPos)
     * value: 缓存的完整材料需求（遍历整个建筑算出的总需求）
     * 作用：避免每次都重新遍历整个建筑的所有方块（大型建筑可能有上千个方块，每次遍历造成 max MSPT 峰值）
     */
    private static final ConcurrentMap<BlockPos, CachedMaterialData> materialCache = new ConcurrentHashMap<>();

    /** 材料缓存有效期（游戏 tick）：10 分钟，建筑重新开始时会自动失效 */
    private static final long MATERIAL_CACHE_TTL = 12000L;

    private static class CachedMaterialData {
        final Map<Item, Integer> totalMaterials; // 完整的总材料需求
        final int totalBlocks;                    // 建筑总方块数
        final long cacheTime;                     // 缓存时间（游戏 tick）

        CachedMaterialData(Map<Item, Integer> totalMaterials, int totalBlocks, long cacheTime) {
            this.totalMaterials = totalMaterials;
            this.totalBlocks = totalBlocks;
            this.cacheTime = cacheTime;
        }
    }

    public static void init() {
        if (initialized) return;
        synchronized (SimuKraftCompat.class) {
            if (initialized) return;
        try {
            cityServiceClass = Class.forName("common.cn.kafei.simukraft.city.CityService");
            citizenServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenService");
            citizenTeleportServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenTeleportService");
            citizenDataClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenData");
            cityDataClass = Class.forName("common.cn.kafei.simukraft.city.CityData");
            cityPermissionLevelClass = Class.forName("common.cn.kafei.simukraft.city.CityPermissionLevel");
            // 缓存 CityPermissionLevel 枚举值，避免 hasMemberPermission 每次反射获取
            try {
                citizenPermissionLevel = cityPermissionLevelClass.getField("CITIZEN").get(null);
                officialPermissionLevel = cityPermissionLevelClass.getField("OFFICIAL").get(null);
                mayorPermissionLevel = cityPermissionLevelClass.getField("MAYOR").get(null);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("Failed to cache CityPermissionLevel enum values: {}", e.getMessage());
            }
            citizenEntityClass = Class.forName("common.cn.kafei.simukraft.entity.CitizenEntity");
            cityJobTypeClass = Class.forName("common.cn.kafei.simukraft.job.CityJobType");

            economyServiceClass = Class.forName("common.cn.kafei.simukraft.economy.EconomyService");
            getCityBalanceMethod = economyServiceClass.getMethod("getCityBalance", ServerLevel.class, UUID.class);
            getCityBalanceMethod.setAccessible(true);
            getCityBalanceHandle = MethodHandles.lookup().unreflect(getCityBalanceMethod);
            withdrawCityFundsMethod = economyServiceClass.getMethod("withdrawCityFunds", ServerLevel.class, UUID.class, net.minecraft.server.level.ServerPlayer.class, double.class, String.class);
            withdrawCityFundsMethod.setAccessible(true);
            withdrawCityFundsHandle = MethodHandles.lookup().unreflect(withdrawCityFundsMethod);
            depositCityFundsMethod = economyServiceClass.getMethod("depositCityFunds", ServerLevel.class, UUID.class, net.minecraft.server.level.ServerPlayer.class, double.class, String.class);
            depositCityFundsMethod.setAccessible(true);
            depositCityFundsHandle = MethodHandles.lookup().unreflect(depositCityFundsMethod);

            findPlayerCityMethod = cityServiceClass.getMethod("findPlayerCity", ServerLevel.class, UUID.class);
            findPlayerCityMethod.setAccessible(true);
            findPlayerCityHandle = MethodHandles.lookup().unreflect(findPlayerCityMethod);
            try {
                findCityMethod = cityServiceClass.getMethod("findCity", ServerLevel.class, UUID.class);
                findCityMethod.setAccessible(true);
                findCityHandle = MethodHandles.lookup().unreflect(findCityMethod);
            } catch (NoSuchMethodException e) {
                try {
                    findCityMethod = cityServiceClass.getMethod("getCity", ServerLevel.class, UUID.class);
                    findCityMethod.setAccessible(true);
                    findCityHandle = MethodHandles.lookup().unreflect(findCityMethod);
                } catch (NoSuchMethodException e2) {
                    SimUKraftExtra.LOGGER.warn("CityService has no findCity or getCity method");
                }
            }
            for (Method m : cityServiceClass.getMethods()) {
                String name = m.getName().toLowerCase();
                if (m.getParameterCount() <= 1 && (name.contains("listcities") || name.contains("getallcities")
                        || name.contains("getcities") || name.contains("allcities")
                        || name.contains("listall") || name.contains("getall"))) {
                    Class<?> ret = m.getReturnType();
                    if (Collection.class.isAssignableFrom(ret) || ret == List.class) {
                        getAllCitiesMethod = m;
                        getAllCitiesMethod.setAccessible(true);
                        getAllCitiesHandle = MethodHandles.lookup().unreflect(getAllCitiesMethod);
                        SimUKraftExtra.LOGGER.info("Found getAllCities method: {}", m.getName());
                        break;
                    }
                }
            }
            hasPermissionMethod = cityServiceClass.getMethod("hasPermission", ServerLevel.class, UUID.class, UUID.class, cityPermissionLevelClass);
            hasPermissionMethod.setAccessible(true);
            hasPermissionHandle = MethodHandles.lookup().unreflect(hasPermissionMethod);
            listCitizensByCityMethod = citizenServiceClass.getMethod("listCitizensByCity", ServerLevel.class, UUID.class);
            listCitizensByCityMethod.setAccessible(true);
            listCitizensByCityHandle = MethodHandles.lookup().unreflect(listCitizensByCityMethod);
            findCitizenMethod = citizenServiceClass.getMethod("findCitizen", ServerLevel.class, UUID.class);
            findCitizenMethod.setAccessible(true);
            findCitizenHandle = MethodHandles.lookup().unreflect(findCitizenMethod);
            findCitizenEntityMethod = citizenTeleportServiceClass.getMethod("findCitizenEntity", ServerLevel.class, UUID.class);
            findCitizenEntityMethod.setAccessible(true);
            findCitizenEntityHandle = MethodHandles.lookup().unreflect(findCitizenEntityMethod);
            teleportCitizenMethod = citizenTeleportServiceClass.getMethod("teleportCitizen", ServerLevel.class, UUID.class, Vec3.class);
            teleportCitizenMethod.setAccessible(true);
            teleportCitizenHandle = MethodHandles.lookup().unreflect(teleportCitizenMethod);
            syncEntityMethod = citizenServiceClass.getMethod("syncEntity", ServerLevel.class, citizenEntityClass);
            syncEntityMethod.setAccessible(true);
            syncEntityHandle = MethodHandles.lookup().unreflect(syncEntityMethod);

            setHungerMethod = citizenEntityClass.getMethod("setHunger", double.class);
            setHungerMethod.setAccessible(true);
            setHungerHandle = MethodHandles.lookup().unreflect(setHungerMethod);
            getHungerValueMethod = citizenEntityClass.getMethod("getHungerValue");
            getHungerValueMethod.setAccessible(true);
            getHungerValueHandle = MethodHandles.lookup().unreflect(getHungerValueMethod);

            cityDataCityIdMethod = cityDataClass.getMethod("cityId");
            cityDataCityIdMethod.setAccessible(true);
            cityDataCityIdHandle = MethodHandles.lookup().unreflect(cityDataCityIdMethod);
            cityDataCityNameMethod = cityDataClass.getMethod("cityName");
            cityDataCityNameMethod.setAccessible(true);
            cityDataCityNameHandle = MethodHandles.lookup().unreflect(cityDataCityNameMethod);
            try {
                cityDataOwnerIdMethod = cityDataClass.getMethod("ownerId");
                cityDataOwnerIdMethod.setAccessible(true);
                cityDataOwnerIdHandle = MethodHandles.lookup().unreflect(cityDataOwnerIdMethod);
            } catch (NoSuchMethodException e) {
                try {
                    cityDataOwnerIdMethod = cityDataClass.getMethod("owner");
                    cityDataOwnerIdMethod.setAccessible(true);
                    cityDataOwnerIdHandle = MethodHandles.lookup().unreflect(cityDataOwnerIdMethod);
                } catch (NoSuchMethodException e2) {
                    SimUKraftExtra.LOGGER.warn("CityData has no ownerId or owner method");
                }
            }
            citizenDataUuidMethod = citizenDataClass.getMethod("uuid");
            citizenDataUuidMethod.setAccessible(true);
            citizenDataUuidHandle = MethodHandles.lookup().unreflect(citizenDataUuidMethod);
            citizenDataNameMethod = citizenDataClass.getMethod("name");
            citizenDataNameMethod.setAccessible(true);
            citizenDataNameHandle = MethodHandles.lookup().unreflect(citizenDataNameMethod);
            citizenDataJobTypeMethod = citizenDataClass.getMethod("jobType");
            citizenDataJobTypeMethod.setAccessible(true);
            citizenDataJobTypeHandle = MethodHandles.lookup().unreflect(citizenDataJobTypeMethod);
            citizenDataJobIdMethod = citizenDataClass.getMethod("jobId");
            citizenDataJobIdMethod.setAccessible(true);
            citizenDataJobIdHandle = MethodHandles.lookup().unreflect(citizenDataJobIdMethod);
            citizenDataHealthMethod = citizenDataClass.getMethod("health");
            citizenDataHealthMethod.setAccessible(true);
            citizenDataHealthHandle = MethodHandles.lookup().unreflect(citizenDataHealthMethod);
            citizenDataHappinessMethod = citizenDataClass.getMethod("happiness");
            citizenDataHappinessMethod.setAccessible(true);
            citizenDataHappinessHandle = MethodHandles.lookup().unreflect(citizenDataHappinessMethod);
            citizenDataWorkStatusMethod = citizenDataClass.getMethod("workStatus");
            citizenDataWorkStatusMethod.setAccessible(true);
            citizenDataWorkStatusHandle = MethodHandles.lookup().unreflect(citizenDataWorkStatusMethod);
            citizenDataDeadMethod = citizenDataClass.getMethod("dead");
            citizenDataDeadMethod.setAccessible(true);
            citizenDataDeadHandle = MethodHandles.lookup().unreflect(citizenDataDeadMethod);
            citizenDataCityIdMethod = citizenDataClass.getMethod("cityId");
            citizenDataCityIdMethod.setAccessible(true);
            citizenDataCityIdHandle = MethodHandles.lookup().unreflect(citizenDataCityIdMethod);
            citizenDataGenderMethod = citizenDataClass.getMethod("gender");
            citizenDataGenderMethod.setAccessible(true);
            citizenDataGenderHandle = MethodHandles.lookup().unreflect(citizenDataGenderMethod);
            citizenDataAgeMethod = citizenDataClass.getMethod("age");
            citizenDataAgeMethod.setAccessible(true);
            citizenDataAgeHandle = MethodHandles.lookup().unreflect(citizenDataAgeMethod);
            citizenDataLifespanMethod = citizenDataClass.getMethod("lifespan");
            citizenDataLifespanMethod.setAccessible(true);
            citizenDataLifespanHandle = MethodHandles.lookup().unreflect(citizenDataLifespanMethod);
            citizenDataHomeIdMethod = citizenDataClass.getMethod("homeId");
            citizenDataHomeIdMethod.setAccessible(true);
            citizenDataHomeIdHandle = MethodHandles.lookup().unreflect(citizenDataHomeIdMethod);
            citizenDataWorkplaceIdMethod = citizenDataClass.getMethod("workplaceId");
            citizenDataWorkplaceIdMethod.setAccessible(true);
            citizenDataWorkplaceIdHandle = MethodHandles.lookup().unreflect(citizenDataWorkplaceIdMethod);
            citizenDataWorkplacePosMethod = citizenDataClass.getMethod("workplacePos");
            citizenDataWorkplacePosMethod.setAccessible(true);
            citizenDataWorkplacePosHandle = MethodHandles.lookup().unreflect(citizenDataWorkplacePosMethod);
            
            try {
                citizenDataSkinPathMethod = citizenDataClass.getMethod("skinPath");
                citizenDataSkinPathMethod.setAccessible(true);
                if (citizenDataSkinPathMethod != null) {
                    citizenDataSkinPathHandle = MethodHandles.lookup().unreflect(citizenDataSkinPathMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("skinPath method not found in CitizenData");
            }
            try {
                citizenDataSetCityIdMethod = citizenDataClass.getMethod("setCityId", UUID.class);
                citizenDataSetCityIdMethod.setAccessible(true);
                if (citizenDataSetCityIdMethod != null) {
                    citizenDataSetCityIdHandle = MethodHandles.lookup().unreflect(citizenDataSetCityIdMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setCityId method not found in CitizenData");
            }
            try {
                citizenDataSetNameMethod = citizenDataClass.getMethod("setName", String.class);
                citizenDataSetNameMethod.setAccessible(true);
                if (citizenDataSetNameMethod != null) {
                    citizenDataSetNameHandle = MethodHandles.lookup().unreflect(citizenDataSetNameMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setName method not found in CitizenData");
            }
            try {
                citizenDataSetAgeMethod = citizenDataClass.getMethod("setAge", int.class);
                citizenDataSetAgeMethod.setAccessible(true);
                if (citizenDataSetAgeMethod != null) {
                    citizenDataSetAgeHandle = MethodHandles.lookup().unreflect(citizenDataSetAgeMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setAge method not found in CitizenData");
            }
            try {
                citizenDataSetGenderMethod = citizenDataClass.getMethod("setGender", String.class);
                citizenDataSetGenderMethod.setAccessible(true);
                if (citizenDataSetGenderMethod != null) {
                    citizenDataSetGenderHandle = MethodHandles.lookup().unreflect(citizenDataSetGenderMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setGender method not found in CitizenData");
            }
            try {
                citizenDataSetSkinPathMethod = citizenDataClass.getMethod("setSkinPath", String.class);
                citizenDataSetSkinPathMethod.setAccessible(true);
                if (citizenDataSetSkinPathMethod != null) {
                    citizenDataSetSkinPathHandle = MethodHandles.lookup().unreflect(citizenDataSetSkinPathMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setSkinPath method not found in CitizenData");
            }
            try {
                citizenDataSetHealthMethod = citizenDataClass.getMethod("setHealth", double.class);
                citizenDataSetHealthMethod.setAccessible(true);
                if (citizenDataSetHealthMethod != null) {
                    citizenDataSetHealthHandle = MethodHandles.lookup().unreflect(citizenDataSetHealthMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setHealth method not found in CitizenData");
            }
            try {
                citizenDataSetDeadMethod = citizenDataClass.getMethod("setDead", boolean.class);
                citizenDataSetDeadMethod.setAccessible(true);
                if (citizenDataSetDeadMethod != null) {
                    citizenDataSetDeadHandle = MethodHandles.lookup().unreflect(citizenDataSetDeadMethod);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("setDead method not found in CitizenData");
            }
            
            try {
                citizenDataPregnantMethod = citizenDataClass.getMethod("pregnant");
                citizenDataPregnantMethod.setAccessible(true);
            } catch (Exception e) {
                try {
                    citizenDataPregnantMethod = citizenDataClass.getMethod("isPregnant");
                    citizenDataPregnantMethod.setAccessible(true);
                } catch (Exception e2) {
                    SimUKraftExtra.LOGGER.debug("Pregnant method not found in CitizenData");
                }
            }
            if (citizenDataPregnantMethod != null) {
                citizenDataPregnantHandle = MethodHandles.lookup().unreflect(citizenDataPregnantMethod);
            }
            try {
                citizenDataPregnancyDaysMethod = citizenDataClass.getMethod("pregnancyDays");
                citizenDataPregnancyDaysMethod.setAccessible(true);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("PregnancyDays method not found in CitizenData");
            }
            if (citizenDataPregnancyDaysMethod != null) {
                citizenDataPregnancyDaysHandle = MethodHandles.lookup().unreflect(citizenDataPregnancyDaysMethod);
            }
            
            try {
                citizenDataMarriedMethod = citizenDataClass.getMethod("married");
                citizenDataMarriedMethod.setAccessible(true);
            } catch (Exception e) {
                try {
                    citizenDataMarriedMethod = citizenDataClass.getMethod("isMarried");
                    citizenDataMarriedMethod.setAccessible(true);
                } catch (Exception e2) {
                    SimUKraftExtra.LOGGER.debug("Married method not found in CitizenData");
                }
            }
            if (citizenDataMarriedMethod != null) {
                citizenDataMarriedHandle = MethodHandles.lookup().unreflect(citizenDataMarriedMethod);
            }
            try {
                citizenDataSpouseIdMethod = citizenDataClass.getMethod("spouseId");
                citizenDataSpouseIdMethod.setAccessible(true);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("SpouseId method not found in CitizenData");
            }
            if (citizenDataSpouseIdMethod != null) {
                citizenDataSpouseIdHandle = MethodHandles.lookup().unreflect(citizenDataSpouseIdMethod);
            }
            try {
                citizenDataSpouseNameMethod = citizenDataClass.getMethod("spouseName");
                citizenDataSpouseNameMethod.setAccessible(true);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("SpouseName method not found in CitizenData");
            }
            if (citizenDataSpouseNameMethod != null) {
                citizenDataSpouseNameHandle = MethodHandles.lookup().unreflect(citizenDataSpouseNameMethod);
            }
            
            try {
                citizenDataFamilyNameMethod = citizenDataClass.getMethod("familyName");
                citizenDataFamilyNameMethod.setAccessible(true);
            } catch (Exception e) {
                try {
                    citizenDataFamilyNameMethod = citizenDataClass.getMethod("getFamilyName");
                    citizenDataFamilyNameMethod.setAccessible(true);
                } catch (Exception e2) {
                    try {
                        citizenDataFamilyNameMethod = citizenDataClass.getMethod("family");
                        citizenDataFamilyNameMethod.setAccessible(true);
                    } catch (Exception e3) {
                        SimUKraftExtra.LOGGER.debug("FamilyName method not found in CitizenData");
                    }
                }
            }
            if (citizenDataFamilyNameMethod != null) {
                citizenDataFamilyNameHandle = MethodHandles.lookup().unreflect(citizenDataFamilyNameMethod);
            }
            try {
                citizenDataClanNameMethod = citizenDataClass.getMethod("clanName");
                citizenDataClanNameMethod.setAccessible(true);
            } catch (Exception e) {
                try {
                    citizenDataClanNameMethod = citizenDataClass.getMethod("getClanName");
                    citizenDataClanNameMethod.setAccessible(true);
                } catch (Exception e2) {
                    try {
                        citizenDataClanNameMethod = citizenDataClass.getMethod("clan");
                        citizenDataClanNameMethod.setAccessible(true);
                    } catch (Exception e3) {
                        SimUKraftExtra.LOGGER.debug("ClanName method not found in CitizenData");
                    }
                }
            }
            if (citizenDataClanNameMethod != null) {
                citizenDataClanNameHandle = MethodHandles.lookup().unreflect(citizenDataClanNameMethod);
            }

            citizenLevelServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenLevelService");
            levelServiceSnapshotMethod = citizenLevelServiceClass.getMethod("snapshot", citizenDataClass, cityJobTypeClass);
            levelServiceSnapshotMethod.setAccessible(true);
            levelServiceSnapshotHandle = MethodHandles.lookup().unreflect(levelServiceSnapshotMethod);

            citizenSkillSnapshotClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenSkillSnapshot");
            skillSnapshotLevelMethod = citizenSkillSnapshotClass.getMethod("level");
            skillSnapshotLevelMethod.setAccessible(true);
            skillSnapshotLevelHandle = MethodHandles.lookup().unreflect(skillSnapshotLevelMethod);
            skillSnapshotXpMethod = citizenSkillSnapshotClass.getMethod("xp");
            skillSnapshotXpMethod.setAccessible(true);
            skillSnapshotXpHandle = MethodHandles.lookup().unreflect(skillSnapshotXpMethod);
            skillSnapshotMaxLevelMethod = citizenSkillSnapshotClass.getMethod("maxLevel");
            skillSnapshotMaxLevelMethod.setAccessible(true);
            skillSnapshotMaxLevelHandle = MethodHandles.lookup().unreflect(skillSnapshotMaxLevelMethod);
            
            cityPoiManagerClass = Class.forName("common.cn.kafei.simukraft.city.poi.CityPoiManager");
            cityPoiLookupMethod = cityPoiManagerClass.getMethod("lookupPoi", UUID.class);
            cityPoiLookupMethod.setAccessible(true);
            cityPoiLookupHandle = MethodHandles.lookup().unreflect(cityPoiLookupMethod);
            cityPoiDataClass = Class.forName("common.cn.kafei.simukraft.city.poi.CityPoiData");
            cityPoiTypeMethod = cityPoiDataClass.getMethod("type");
            cityPoiTypeMethod.setAccessible(true);
            cityPoiTypeHandle = MethodHandles.lookup().unreflect(cityPoiTypeMethod);
            cityPoiPosMethod = cityPoiDataClass.getMethod("pos");
            cityPoiPosMethod.setAccessible(true);
            cityPoiPosHandle = MethodHandles.lookup().unreflect(cityPoiPosMethod);
            
            try {
                industrialDefinitionLoaderClass = Class.forName("common.cn.kafei.simukraft.industrial.IndustrialDefinitionLoader");
                industrialDefinitionLoaderLoadMethod = industrialDefinitionLoaderClass.getMethod("loadForBuilding", Class.forName("common.cn.kafei.simukraft.building.PlacedBuildingRecord"));
                industrialDefinitionLoaderLoadMethod.setAccessible(true);
                industrialDefinitionLoaderLoadHandle = MethodHandles.lookup().unreflect(industrialDefinitionLoaderLoadMethod);
                industrialControlBoxServiceClass = Class.forName("common.cn.kafei.simukraft.industrial.IndustrialControlBoxService");
                industrialControlBoxResolveBuildingMethod = industrialControlBoxServiceClass.getMethod("resolveBuilding", ServerLevel.class, BlockPos.class);
                industrialControlBoxResolveBuildingMethod.setAccessible(true);
                industrialControlBoxResolveBuildingHandle = MethodHandles.lookup().unreflect(industrialControlBoxResolveBuildingMethod);
                industrialDefinitionClass = Class.forName("common.cn.kafei.simukraft.industrial.IndustrialDefinition");
                industrialDefinitionJobNameMethod = industrialDefinitionClass.getMethod("jobName");
                industrialDefinitionJobNameMethod.setAccessible(true);
                industrialDefinitionJobNameHandle = MethodHandles.lookup().unreflect(industrialDefinitionJobNameMethod);
                try {
                    Class<?> loadResultClass = Class.forName("common.cn.kafei.simukraft.industrial.IndustrialDefinitionLoader$LoadResult");
                    loadResultDefinitionMethod = loadResultClass.getMethod("definition");
                    loadResultDefinitionMethod.setAccessible(true);
                    if (loadResultDefinitionMethod != null) {
                        loadResultDefinitionHandle = MethodHandles.lookup().unreflect(loadResultDefinitionMethod);
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.debug("LoadResult.definition method not found");
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("IndustrialDefinition classes not found, job name lookup disabled");
            }
            
            try {
                placedBuildingServiceClass = Class.forName("common.cn.kafei.simukraft.building.PlacedBuildingService");
                placedBuildingServiceGetMethod = placedBuildingServiceClass.getMethod("get", ServerLevel.class, UUID.class);
                placedBuildingServiceGetMethod.setAccessible(true);
                placedBuildingServiceGetHandle = MethodHandles.lookup().unreflect(placedBuildingServiceGetMethod);
                placedBuildingRecordClass = Class.forName("common.cn.kafei.simukraft.building.PlacedBuildingRecord");
                placedBuildingRecordBedCountMethod = placedBuildingRecordClass.getMethod("bedCount");
                placedBuildingRecordBedCountMethod.setAccessible(true);
                placedBuildingRecordBedCountHandle = MethodHandles.lookup().unreflect(placedBuildingRecordBedCountMethod);
                placedBuildingRecordUnitCountMethod = placedBuildingRecordClass.getMethod("unitCount");
                placedBuildingRecordUnitCountMethod.setAccessible(true);
                placedBuildingRecordUnitCountHandle = MethodHandles.lookup().unreflect(placedBuildingRecordUnitCountMethod);
                placedBuildingRecordCategoryMethod = placedBuildingRecordClass.getMethod("category");
                placedBuildingRecordCategoryMethod.setAccessible(true);
                placedBuildingRecordCategoryHandle = MethodHandles.lookup().unreflect(placedBuildingRecordCategoryMethod);
                placedBuildingRecordBuildingIdMethod = placedBuildingRecordClass.getMethod("buildingId");
                placedBuildingRecordBuildingIdMethod.setAccessible(true);
                placedBuildingRecordBuildingIdHandle = MethodHandles.lookup().unreflect(placedBuildingRecordBuildingIdMethod);
                placedBuildingRecordCityIdMethod = placedBuildingRecordClass.getMethod("cityId");
                placedBuildingRecordCityIdMethod.setAccessible(true);
                placedBuildingRecordCityIdHandle = MethodHandles.lookup().unreflect(placedBuildingRecordCityIdMethod);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("PlacedBuildingService not found, housing info disabled");
            }

            try {
                buildingPackageCatalogClass = Class.forName("common.cn.kafei.simukraft.building.BuildingPackageCatalog");
                buildingPackageCatalogCategoriesMethod = buildingPackageCatalogClass.getMethod("categories");
                buildingPackageCatalogCategoriesMethod.setAccessible(true);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("BuildingPackageCatalog not found");
            }

            try {
                buildingCatalogClass = Class.forName("common.cn.kafei.simukraft.building.BuildingCatalog");
                buildingCatalogListBuildingsMethod = buildingCatalogClass.getMethod("listBuildings", String.class);
                buildingCatalogListBuildingsMethod.setAccessible(true);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("BuildingCatalog not found");
            }

            try {
                builderConstructionServiceClass = Class.forName("common.cn.kafei.simukraft.building.BuilderConstructionService");
                buildingTaskDataClass = Class.forName("common.cn.kafei.simukraft.building.BuildingTaskData");

                SimUKraftExtra.LOGGER.debug("=== BuilderConstructionService methods ===");
                for (Method m : builderConstructionServiceClass.getMethods()) {
                    SimUKraftExtra.LOGGER.debug("  {}({}) -> {}", m.getName(),
                            java.util.Arrays.stream(m.getParameterTypes()).map(Class::getSimpleName).reduce((a,b)->a+","+b).orElse(""),
                            m.getReturnType().getSimpleName());
                }
                SimUKraftExtra.LOGGER.debug("=== BuildingTaskData fields ===");
                for (java.lang.reflect.Field f : buildingTaskDataClass.getDeclaredFields()) {
                    f.setAccessible(true);
                    SimUKraftExtra.LOGGER.debug("  {}: {}", f.getName(), f.getType().getSimpleName());
                }
                SimUKraftExtra.LOGGER.debug("=== BuildingTaskData methods ===");
                for (Method m : buildingTaskDataClass.getMethods()) {
                    if (m.getParameterCount() == 0 && !m.getName().startsWith("getClass")) {
                        SimUKraftExtra.LOGGER.debug("  {}() -> {}", m.getName(), m.getReturnType().getSimpleName());
                    }
                }

                for (Method m : builderConstructionServiceClass.getMethods()) {
                    String name = m.getName();
                    if ((name.contains("getActive") || name.contains("listActive") || name.contains("getTasks")
                            || name.contains("listTasks") || name.contains("activeTasks") || name.contains("allTasks")
                            || name.contains("getBuild") || name.contains("getAll") || name.contains("listAll"))
                            && m.getParameterCount() <= 1) {
                        builderConstructionServiceGetActiveTasksMethod = m;
                        builderConstructionServiceGetActiveTasksMethod.setAccessible(true);
                        break;
                    }
                }
                if (builderConstructionServiceGetActiveTasksMethod == null) {
                    try {
                        builderConstructionServiceGetActiveTasksMethod = builderConstructionServiceClass.getMethod("getActiveTasks");
                    } catch (NoSuchMethodException ignored) {
                        try {
                            builderConstructionServiceGetActiveTasksMethod = builderConstructionServiceClass.getMethod("listActiveTasks");
                        } catch (NoSuchMethodException ignored2) {
                            try {
                                builderConstructionServiceGetActiveTasksMethod = builderConstructionServiceClass.getMethod("getAllTasks");
                            } catch (NoSuchMethodException ignored3) {}
                        }
                    }
                }

                for (java.lang.reflect.Field f : buildingTaskDataClass.getDeclaredFields()) {
                    String fname = f.getName().toLowerCase();
                    f.setAccessible(true);
                    if (buildingTaskDataPosField == null && (fname.contains("pos") || fname.contains("position") || fname.contains("buildpos") || fname.contains("boxpos") || fname.contains("buildbox"))) {
                        buildingTaskDataPosField = f;
                    } else if (buildingTaskDataBuildingIdField == null && (fname.contains("buildingid") || fname.contains("building_id") || fname.contains("placedbuilding"))) {
                        buildingTaskDataBuildingIdField = f;
                    } else if (buildingTaskDataCityIdField == null && (fname.contains("cityid") || fname.contains("city_id"))) {
                        buildingTaskDataCityIdField = f;
                    }
                }

                for (Method m : buildingTaskDataClass.getMethods()) {
                    String name = m.getName().toLowerCase();
                    if (m.getParameterCount() == 0 && (name.contains("getmaterial") || name.contains("requiredmaterial")
                            || name.contains("neededmaterial") || name.contains("materials") || name.contains("items")
                            || name.contains("required") || name.contains("needed") || name.contains("recipe"))) {
                        Class<?> retType = m.getReturnType();
                        if (retType == Map.class || List.class.isAssignableFrom(retType)) {
                            buildingTaskDataGetMaterialsMethod = m;
                            buildingTaskDataGetMaterialsMethod.setAccessible(true);
                            buildingTaskDataGetMaterialsHandle = MethodHandles.lookup().unreflect(buildingTaskDataGetMaterialsMethod);
                            break;
                        }
                    }
                }

                SimUKraftExtra.LOGGER.debug("BuilderConstructionService probes - getActiveTasks: {}, posField: {}, materialsMethod: {}",
                        builderConstructionServiceGetActiveTasksMethod != null,
                        buildingTaskDataPosField != null,
                        buildingTaskDataGetMaterialsMethod != null);

                try {
                    builderConstructionServiceLevelRuntimesField = builderConstructionServiceClass.getDeclaredField("LEVEL_RUNTIMES");
                    builderConstructionServiceLevelRuntimesField.setAccessible(true);
                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 找到 LEVEL_RUNTIMES 字段");
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 LEVEL_RUNTIMES: {}", e.getMessage());
                }

                try {
                    builderConstructionServiceRuntimeMethod = builderConstructionServiceClass.getDeclaredMethod("runtime", ServerLevel.class);
                    builderConstructionServiceRuntimeMethod.setAccessible(true);
                } catch (Exception ignored) {}

                try {
                    builderConstructionServiceResolveCachedMethod = builderConstructionServiceClass.getDeclaredMethod("resolveCached", buildingTaskDataClass);
                    builderConstructionServiceResolveCachedMethod.setAccessible(true);
                } catch (Exception ignored) {}

                try {
                    Class<?> levelRuntimeClass = Class.forName("common.cn.kafei.simukraft.building.BuilderConstructionService$LevelRuntime");
                    levelRuntimeTasksByCitizenField = levelRuntimeClass.getDeclaredField("tasksByCitizen");
                    levelRuntimeTasksByCitizenField.setAccessible(true);
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 tasksByCitizen: {}", e.getMessage());
                }

                try {
                    Class<?> taskRuntimeClass = Class.forName("common.cn.kafei.simukraft.building.BuilderConstructionService$TaskRuntime");
                    taskRuntimeTaskField = taskRuntimeClass.getDeclaredField("task");
                    taskRuntimeTaskField.setAccessible(true);
                    taskRuntimeMissingMaterialNameField = taskRuntimeClass.getDeclaredField("missingMaterialName");
                    taskRuntimeMissingMaterialNameField.setAccessible(true);
                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 找到 TaskRuntime.task 和 missingMaterialName 字段");
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 taskRuntime 字段: {}", e.getMessage());
                }

                try {
                    Class<?> cachedStructureClass = Class.forName("common.cn.kafei.simukraft.building.BuilderConstructionService$CachedStructure");
                    cachedStructureBlocksMethod = cachedStructureClass.getDeclaredMethod("blocks");
                    cachedStructureBlocksMethod.setAccessible(true);
                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 找到 CachedStructure.blocks 方法");
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 CachedStructure.blocks: {}", e.getMessage());
                }

                try {
                    Class<?> buildingBlockDataClass = Class.forName("common.cn.kafei.simukraft.building.BuildingBlockData");
                    buildingBlockDataStateMethod = buildingBlockDataClass.getMethod("state");
                    buildingBlockDataStateMethod.setAccessible(true);
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 BuildingBlockData.state: {}", e.getMessage());
                }

                try {
                    workMaterialPolicyClass = Class.forName("common.cn.kafei.simukraft.material.WorkMaterialPolicy");
                    workMaterialPolicyRequestForBlockMethod = workMaterialPolicyClass.getMethod("requestForBlock", net.minecraft.world.level.block.state.BlockState.class);
                    workMaterialPolicyRequestForBlockMethod.setAccessible(true);
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 WorkMaterialPolicy.requestForBlock: {}", e.getMessage());
                }

                try {
                    workMaterialRequestClass = Class.forName("common.cn.kafei.simukraft.material.WorkMaterialRequest");
                    workMaterialRequestAcceptedItemsMethod = workMaterialRequestClass.getMethod("acceptedItems");
                    workMaterialRequestAcceptedItemsMethod.setAccessible(true);
                    workMaterialRequestIsEmptyMethod = workMaterialRequestClass.getMethod("isEmpty");
                    workMaterialRequestIsEmptyMethod.setAccessible(true);
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 WorkMaterialRequest 方法: {}", e.getMessage());
                }

                try {
                    Class<?> workContainerServiceClass = Class.forName("common.cn.kafei.simukraft.material.WorkContainerService");
                    workContainerServiceAdjacentContainersMethod = workContainerServiceClass.getMethod("adjacentContainers", ServerLevel.class, BlockPos.class);
                    workContainerServiceAdjacentContainersMethod.setAccessible(true);
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 未找到 WorkContainerService.adjacentContainers: {}", e.getMessage());
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("BuilderConstructionService init failed: {}", e.getMessage());
            }
            
            try {
                citizenEmploymentServiceClass = Class.forName("common.cn.kafei.simukraft.job.CitizenEmploymentService");
                employmentServiceFireMethod = citizenEmploymentServiceClass.getMethod("fire", ServerLevel.class, UUID.class, Object.class, Object.class, Object.class, String.class);
                employmentServiceFireMethod.setAccessible(true);
                employmentServiceFireHandle = MethodHandles.lookup().unreflect(employmentServiceFireMethod);
                try {
                    employmentServiceAssignWorkplaceMethod = citizenEmploymentServiceClass.getMethod("assignWorkplace", ServerLevel.class, UUID.class, UUID.class);
                    employmentServiceAssignWorkplaceMethod.setAccessible(true);
                    employmentServiceAssignWorkplaceHandle = MethodHandles.lookup().unreflect(employmentServiceAssignWorkplaceMethod);
                } catch (NoSuchMethodException e) {
                    SimUKraftExtra.LOGGER.debug("CitizenEmploymentService.assignWorkplace not found");
                }
                try {
                    employmentServiceRefreshCitizenMethod = citizenEmploymentServiceClass.getMethod("refreshCitizen", ServerLevel.class, UUID.class);
                    employmentServiceRefreshCitizenMethod.setAccessible(true);
                    employmentServiceRefreshCitizenHandle = MethodHandles.lookup().unreflect(employmentServiceRefreshCitizenMethod);
                } catch (NoSuchMethodException e) {
                    try {
                        employmentServiceRefreshCitizenMethod = citizenEmploymentServiceClass.getMethod("syncCitizen", ServerLevel.class, UUID.class);
                        employmentServiceRefreshCitizenMethod.setAccessible(true);
                        employmentServiceRefreshCitizenHandle = MethodHandles.lookup().unreflect(employmentServiceRefreshCitizenMethod);
                    } catch (NoSuchMethodException e2) {
                        SimUKraftExtra.LOGGER.debug("CitizenEmploymentService refresh/sync method not found");
                    }
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("CitizenEmploymentService not found, dismiss function disabled");
            }
            
            try {
                citizenManagerClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenManager");
                citizenManagerGetMethod = citizenManagerClass.getMethod("get", ServerLevel.class);
                citizenManagerGetMethod.setAccessible(true);
                citizenManagerGetHandle = MethodHandles.lookup().unreflect(citizenManagerGetMethod);
                citizenManagerRemoveCitizenMethod = citizenManagerClass.getMethod("removeCitizen", UUID.class);
                citizenManagerRemoveCitizenMethod.setAccessible(true);
                citizenManagerRemoveCitizenHandle = MethodHandles.lookup().unreflect(citizenManagerRemoveCitizenMethod);
                citizenManagerSaveCitizenNowMethod = citizenManagerClass.getMethod("saveCitizenNow", UUID.class);
                citizenManagerSaveCitizenNowMethod.setAccessible(true);
                citizenManagerSaveCitizenNowHandle = MethodHandles.lookup().unreflect(citizenManagerSaveCitizenNowMethod);
                try {
                    citizenManagerReviveCitizenMethod = citizenManagerClass.getMethod("reviveCitizen", UUID.class);
                    citizenManagerReviveCitizenMethod.setAccessible(true);
                    citizenManagerReviveCitizenHandle = MethodHandles.lookup().unreflect(citizenManagerReviveCitizenMethod);
                } catch (NoSuchMethodException e) {
                    SimUKraftExtra.LOGGER.debug("CitizenManager.reviveCitizen not found, will use manual revival");
                }
                try {
                    citizenManagerMarkChangedMethod = citizenManagerClass.getMethod("markChanged");
                    citizenManagerMarkChangedMethod.setAccessible(true);
                    citizenManagerMarkChangedHandle = MethodHandles.lookup().unreflect(citizenManagerMarkChangedMethod);
                } catch (NoSuchMethodException e) {
                    SimUKraftExtra.LOGGER.debug("CitizenManager.markChanged not found");
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.debug("CitizenManager not found, exile and save functions disabled");
            }

            simuKraftLoaded = true;
            initialized = true;
            SimUKraftExtra.LOGGER.info("SimuKraft compat initialized successfully");

            warmupJit();
        } catch (Exception e) {
            simuKraftLoaded = false;
            initialized = true;
            SimUKraftExtra.LOGGER.warn("SimuKraft not found, compat disabled: {}", e.getMessage());
        }
        } // synchronized
    }

    private static void warmupJit() {
        try {
            for (int i = 0; i < 100; i++) {
                isSimuKraftLoaded();
                findPlayerCityHandle.invokeExact((ServerLevel) null, (UUID) null);
                findCitizenHandle.invokeExact((ServerLevel) null, (UUID) null);
                hasPermissionHandle.invokeExact((ServerLevel) null, (UUID) null, (UUID) null, citizenPermissionLevel);
                getCityBalanceHandle.invokeExact((ServerLevel) null, (UUID) null);
                findCitizenEntityHandle.invokeExact((ServerLevel) null, (UUID) null);
                getAllCitiesHandle.invokeExact((ServerLevel) null);
                listCitizensByCityHandle.invokeExact((ServerLevel) null, (UUID) null);
            }
            SimUKraftExtra.LOGGER.debug("SimuKraftCompat JIT warmup completed");
        } catch (Throwable ignored) {
        }
    }

    public static boolean isSimuKraftLoaded() {
        init();
        return simuKraftLoaded;
    }

    public static Optional<CityInfo> findPlayerCity(ServerLevel level, UUID playerId) {
        init();
        if (!simuKraftLoaded) {
            return Optional.empty();
        }
        try {
            Object optionalCity = (Object) findPlayerCityHandle.invokeExact(level, playerId);
            Optional<?> opt = (Optional<?>) optionalCity;
            if (opt.isPresent()) {
                Object cityData = opt.get();
                UUID cityId = (UUID) cityDataCityIdHandle.invokeExact(cityData);
                String cityName = (String) cityDataCityNameHandle.invokeExact(cityData);
                return Optional.of(new CityInfo(cityId, cityName));
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to find player city with UUID: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static Optional<CityInfo> findCity(ServerLevel level, UUID cityId) {
        init();
        if (!simuKraftLoaded || findCityMethod == null) {
            return Optional.empty();
        }
        try {
            Object optionalCity = (Object) findCityHandle.invokeExact(level, cityId);
            Optional<?> opt = (Optional<?>) optionalCity;
            if (opt.isPresent()) {
                Object cityData = opt.get();
                UUID cId = (UUID) cityDataCityIdHandle.invokeExact(cityData);
                String cName = (String) cityDataCityNameHandle.invokeExact(cityData);
                return Optional.of(new CityInfo(cId, cName));
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to find city: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static List<UUID> getAllCityIds(ServerLevel level) {
        init();
        List<UUID> result = new ArrayList<>();
        if (!simuKraftLoaded) return result;

        if (getAllCitiesMethod != null) {
            try {
                Object raw;
                if (getAllCitiesMethod.getParameterCount() == 0) {
                    raw = (Object) getAllCitiesHandle.invokeExact();
                } else {
                    raw = (Object) getAllCitiesHandle.invokeExact(level);
                }
                if (raw instanceof Collection<?> coll) {
                    for (Object o : coll) {
                        try {
                            if (o instanceof UUID) {
                                result.add((UUID) o);
                            } else if (cityDataClass != null && cityDataClass.isInstance(o)) {
                                UUID cid = (UUID) cityDataCityIdHandle.invokeExact(o);
                                if (cid != null) result.add(cid);
                            }
                        } catch (Throwable ignored) {}
                    }
                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] getAllCityIds: found {} cities via getAllCitiesMethod", result.size());
                    return result;
                }
            } catch (Throwable e) {
                SimUKraftExtra.LOGGER.warn("getAllCityIds via method failed: {}", e.getMessage());
            }
        }

        return result;
    }

    public static Optional<UUID> getCityOwnerId(ServerLevel level, UUID cityId) {
        init();
        if (!simuKraftLoaded || cityDataOwnerIdMethod == null || findCityMethod == null) {
            return Optional.empty();
        }
        try {
            Object optionalCity = (Object) findCityHandle.invokeExact(level, cityId);
            Optional<?> opt = (Optional<?>) optionalCity;
            if (opt.isPresent()) {
                Object cityData = opt.get();
                Object ownerId = (Object) cityDataOwnerIdHandle.invokeExact(cityData);
                if (ownerId instanceof UUID) {
                    return Optional.of((UUID) ownerId);
                }
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get city owner: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static boolean hasPermission(ServerLevel level, UUID cityId, UUID playerId, String requiredLevel) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            Object required = permissionLevelCache.computeIfAbsent(requiredLevel, k -> {
                try {
                    return cityPermissionLevelClass.getMethod("valueOf", String.class).invoke(null, k);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            return (boolean) hasPermissionHandle.invokeExact(level, cityId, playerId, required);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to check permission: {}", e.getMessage());
            return false;
        }
    }

    public static boolean hasMemberPermission(ServerLevel level, UUID cityId, UUID playerId) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            if (citizenPermissionLevel != null && (boolean) hasPermissionHandle.invokeExact(level, cityId, playerId, citizenPermissionLevel)) {
                return true;
            }
            if (officialPermissionLevel != null && (boolean) hasPermissionHandle.invokeExact(level, cityId, playerId, officialPermissionLevel)) {
                return true;
            }
            if (mayorPermissionLevel != null && (boolean) hasPermissionHandle.invokeExact(level, cityId, playerId, mayorPermissionLevel)) {
                return true;
            }
            return false;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to check member permission: {}", e.getMessage());
            return false;
        }
    }

    public static List<CitizenInfo> listCitizensByCity(ServerLevel level, UUID cityId) {
        init();
        if (!simuKraftLoaded) {
            return Collections.emptyList();
        }
        List<CitizenInfo> result = new ArrayList<>();
        try {
            List<?> citizenDataList = (List<?>) listCitizensByCityHandle.invokeExact(level, cityId);
            SimUKraftExtra.LOGGER.debug("listCitizensByCity: cityId={}, citizen count={}", cityId, citizenDataList.size());
            for (Object citizenData : citizenDataList) {
                try {
                    boolean isDead = (boolean) citizenDataDeadHandle.invokeExact(citizenData);
                    if (isDead) {
                        continue;
                    }

                    CitizenInfo info = extractCitizenInfo(citizenData, level);
                    if (info != null) {
                        result.add(info);
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.warn("Failed to process citizen: {}", e.getMessage());
                }
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to list citizens by city: {}", e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    public static Optional<CitizenInfo> findCitizen(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded) {
            return Optional.empty();
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                boolean isDead = (boolean) citizenDataDeadHandle.invokeExact(citizenData);
                if (isDead) {
                    return Optional.empty();
                }
                CitizenInfo info = extractCitizenInfo(citizenData, level);
                if (info != null) {
                    return Optional.of(info);
                }
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to find citizen: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private static CitizenInfo extractCitizenInfo(Object citizenData, ServerLevel level) {
        try {
            UUID uuid = (UUID) citizenDataUuidHandle.invokeExact(citizenData);
            String name = (String) citizenDataNameHandle.invokeExact(citizenData);
            Object jobTypeObj = (Object) citizenDataJobTypeHandle.invokeExact(citizenData);
            String jobType;
            if (jobTypeObj != null) {
                jobType = jobTypeToStringCache.computeIfAbsent(jobTypeObj, Object::toString);
            } else {
                jobType = "UNEMPLOYED";
            }
            String jobId;
            try {
                jobId = (String) citizenDataJobIdHandle.invokeExact(citizenData);
            } catch (Throwable e) {
                jobId = jobType;
            }
            double health = (double) citizenDataHealthHandle.invokeExact(citizenData);
            double happiness = (double) citizenDataHappinessHandle.invokeExact(citizenData);
            String workStatus = (String) citizenDataWorkStatusHandle.invokeExact(citizenData);
            UUID cityId = (UUID) citizenDataCityIdHandle.invokeExact(citizenData);
            String gender = (String) citizenDataGenderHandle.invokeExact(citizenData);
            int age = (int) citizenDataAgeHandle.invokeExact(citizenData);
            int lifespan = (int) citizenDataLifespanHandle.invokeExact(citizenData);
            
            int skillLevel = 1;
            int xp = 0;
            int maxLevel = 50;
            try {
                Object snapshot = (Object) levelServiceSnapshotHandle.invokeExact(citizenData, jobTypeObj);
                skillLevel = (int) skillSnapshotLevelHandle.invokeExact(snapshot);
                xp = (int) skillSnapshotXpHandle.invokeExact(snapshot);
                maxLevel = (int) skillSnapshotMaxLevelHandle.invokeExact(snapshot);
            } catch (Throwable e) {
                SimUKraftExtra.LOGGER.debug("Failed to extract citizen level: {}", e.getMessage());
            }
            
            UUID homeId = (UUID) citizenDataHomeIdHandle.invokeExact(citizenData);
            UUID workplaceId = (UUID) citizenDataWorkplaceIdHandle.invokeExact(citizenData);
            Object workplacePos = (Object) citizenDataWorkplacePosHandle.invokeExact(citizenData);
            
            String homeInfo = "";
            String workplaceInfo = "";
            if ((homeId != null || workplaceId != null) && cityPoiLookupHandle != null) {
                try {
                    if (homeId != null) {
                        Object poi = (Object) cityPoiLookupHandle.invokeExact(homeId);
                        if (poi != null) {
                            Object type = (Object) cityPoiTypeHandle.invokeExact(poi);
                            Object pos = (Object) cityPoiPosHandle.invokeExact(poi);
                            homeInfo = formatPoiInfo(type.toString(), pos.toString());
                        }
                    }
                    if (workplaceId != null) {
                        Object poi = (Object) cityPoiLookupHandle.invokeExact(workplaceId);
                        if (poi != null) {
                            Object type = (Object) cityPoiTypeHandle.invokeExact(poi);
                            Object pos = (Object) cityPoiPosHandle.invokeExact(poi);
                            workplaceInfo = formatPoiInfo(type.toString(), pos.toString());
                        }
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract poi info: {}", e.getMessage());
                }
            }
            
            String jobName = "";
            if (industrialControlBoxResolveBuildingMethod != null && industrialDefinitionLoaderLoadMethod != null && workplacePos != null) {
                try {
                    Object building = (Object) industrialControlBoxResolveBuildingHandle.invokeExact(level, workplacePos);
                    if (building != null) {
                        Object loadResult = (Object) industrialDefinitionLoaderLoadHandle.invokeExact(building);
                        Object definition = loadResultDefinitionHandle != null ? (Object) loadResultDefinitionHandle.invokeExact(loadResult) : null;
                        if (definition != null) {
                            jobName = (String) industrialDefinitionJobNameHandle.invokeExact(definition);
                        }
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract job name: {}", e.getMessage());
                }
            }
            
            int bedCount = 0;
            int unitCount = 0;
            if (placedBuildingServiceGetMethod != null && homeId != null) {
                try {
                    Object optionalBuilding = (Object) placedBuildingServiceGetHandle.invokeExact(level, homeId);
                    Optional<?> opt = (Optional<?>) optionalBuilding;
                    if (opt.isPresent()) {
                        Object buildingRecord = opt.get();
                        bedCount = (int) placedBuildingRecordBedCountHandle.invokeExact(buildingRecord);
                        unitCount = (int) placedBuildingRecordUnitCountHandle.invokeExact(buildingRecord);
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract housing info: {}", e.getMessage());
                }
            }
            
            boolean pregnant = false;
            int pregnancyDays = 0;
            boolean married = false;
            String spouseName = "";
            if (citizenDataPregnantMethod != null || citizenDataMarriedMethod != null) {
                try {
                    if (citizenDataPregnantMethod != null) {
                        pregnant = (boolean) citizenDataPregnantHandle.invokeExact(citizenData);
                    }
                    if (citizenDataPregnancyDaysMethod != null && pregnant) {
                        pregnancyDays = (int) citizenDataPregnancyDaysHandle.invokeExact(citizenData);
                    }
                    if (citizenDataMarriedMethod != null) {
                        married = (boolean) citizenDataMarriedHandle.invokeExact(citizenData);
                    }
                    if (married && citizenDataSpouseNameMethod != null) {
                        Object result = (Object) citizenDataSpouseNameHandle.invokeExact(citizenData);
                        if (result != null) {
                            spouseName = result.toString();
                        }
                    }
                    if (married && spouseName.isEmpty() && citizenDataSpouseIdMethod != null) {
                        UUID spouseId = (UUID) citizenDataSpouseIdHandle.invokeExact(citizenData);
                        if (spouseId != null) {
                            Object spouseData = (Object) findCitizenHandle.invokeExact(level, spouseId);
                            if (spouseData != null) {
                                spouseName = (String) citizenDataNameHandle.invokeExact(spouseData);
                            }
                        }
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract family status: {}", e.getMessage());
                }
            }
            
            String familyName = "";
            String clanName = "";
            if (citizenDataFamilyNameMethod != null || citizenDataClanNameMethod != null) {
                try {
                    if (citizenDataFamilyNameMethod != null) {
                        Object result = (Object) citizenDataFamilyNameHandle.invokeExact(citizenData);
                        if (result != null) {
                            familyName = result.toString();
                        }
                    }
                    if (citizenDataClanNameMethod != null) {
                        Object result = (Object) citizenDataClanNameHandle.invokeExact(citizenData);
                        if (result != null) {
                            clanName = result.toString();
                        }
                    }
                } catch (Throwable e) {
                    SimUKraftExtra.LOGGER.debug("Failed to extract family/clan name: {}", e.getMessage());
                }
            }
            
            BlockPos pos = workplacePos instanceof BlockPos ? (BlockPos) workplacePos : null;
            return new CitizenInfo(uuid, name, jobType, jobId, jobName, health, happiness, workStatus, cityId, gender, age, lifespan, skillLevel, xp, maxLevel, homeInfo, workplaceInfo, pos, bedCount, unitCount, pregnant, pregnancyDays, married, spouseName, familyName, clanName);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to extract citizen info: {}", e.getMessage());
            return null;
        }
    }

    public static Mob findCitizenEntity(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded) {
            return null;
        }
        try {
            Object entity = (Object) findCitizenEntityHandle.invokeExact(level, citizenId);
            if (entity instanceof Mob mob) {
                return mob;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to find citizen entity: {}", e.getMessage());
        }
        return null;
    }

    public static boolean teleportCitizen(ServerLevel level, UUID citizenId, Vec3 target) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            return (boolean) teleportCitizenHandle.invokeExact(level, citizenId, target);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to teleport citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean renameCitizen(ServerLevel level, UUID citizenId, String newName) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                boolean renamed = false;
                if (citizenDataSetNameMethod != null) {
                    try {
                        citizenDataSetNameHandle.invokeExact(citizenData, newName);
                        renamed = true;
                    } catch (Throwable e) {
                        SimUKraftExtra.LOGGER.warn("Failed to rename citizen via setName: {}", e.getMessage());
                    }
                }
                if (!renamed) {
                    try {
                        Method setDisplayNameMethod = citizenDataClass.getMethod("setDisplayName", String.class);
                        setDisplayNameMethod.setAccessible(true);
                        setDisplayNameMethod.invoke(citizenData, newName);
                        renamed = true;
                    } catch (NoSuchMethodException e2) {
                        SimUKraftExtra.LOGGER.warn("Citizen data has no setName or setDisplayName method");
                    }
                }
                
                if (renamed && citizenManagerSaveCitizenNowMethod != null) {
                    try {
                        citizenManagerSaveCitizenNowHandle.invokeExact(citizenId);
                    } catch (Throwable e) {
                        SimUKraftExtra.LOGGER.warn("Failed to save citizen after rename: {}", e.getMessage());
                    }
                }
                
                return renamed;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to rename citizen: {}", e.getMessage());
        }
        return false;
    }

    public static double getHungerValue(Mob mob) {
        init();
        if (!simuKraftLoaded || !citizenEntityClass.isInstance(mob)) {
            return mob.getHealth();
        }
        try {
            return (double) getHungerValueHandle.invokeExact(mob);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get hunger value: {}", e.getMessage());
            return mob.getHealth();
        }
    }

    public static void setHungerAndSync(ServerLevel level, Mob mob, double hunger) {
        init();
        if (!simuKraftLoaded || !citizenEntityClass.isInstance(mob)) {
            mob.setHealth((float) Math.min(hunger, mob.getMaxHealth()));
            return;
        }
        try {
            setHungerHandle.invokeExact(mob, hunger);
            syncEntityHandle.invokeExact(level, mob);
        } catch (Throwable e) {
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
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        return citizenEntityClass.isInstance(entity);
    }

    public static double getCityBalance(ServerLevel level, UUID cityId) {
        init();
        if (!simuKraftLoaded) {
            return 0.0;
        }
        try {
            return (double) getCityBalanceHandle.invokeExact(level, cityId);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get city balance: {}", e.getMessage());
            return 0.0;
        }
    }

    public static boolean withdrawCityFunds(ServerLevel level, UUID cityId, net.minecraft.server.level.ServerPlayer actor, double amount, String reason) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            return (boolean) withdrawCityFundsHandle.invokeExact(level, cityId, actor, amount, reason);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to withdraw city funds: {}", e.getMessage());
            return false;
        }
    }

    public static boolean depositCityFunds(ServerLevel level, UUID cityId, net.minecraft.server.level.ServerPlayer actor, double amount, String reason) {
        init();
        if (!simuKraftLoaded) {
            return false;
        }
        try {
            return (boolean) depositCityFundsHandle.invokeExact(level, cityId, actor, amount, reason);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to deposit city funds: {}", e.getMessage());
            return false;
        }
    }

    public static List<String> getBuildingCategories() {
        init();
        if (!simuKraftLoaded || buildingPackageCatalogCategoriesMethod == null) {
            return List.of();
        }
        try {
            @SuppressWarnings("unchecked")
            List<String> categories = (List<String>) buildingPackageCatalogCategoriesMethod.invoke(null);
            List<String> result = new ArrayList<>(categories);
            if (!result.contains("direct_give")) {
                result.add(0, "direct_give");
            }
            return result;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building categories: {}", e.getMessage());
            return List.of();
        }
    }

    public static Optional<String> getBuildingCategory(ServerLevel level, UUID buildingId) {
        init();
        if (!simuKraftLoaded || placedBuildingServiceGetMethod == null || placedBuildingRecordCategoryMethod == null) {
            return Optional.empty();
        }
        try {
            Object optionalBuilding = (Object) placedBuildingServiceGetHandle.invokeExact(level, buildingId);
            Optional<?> opt = (Optional<?>) optionalBuilding;
            if (opt.isPresent()) {
                Object buildingRecord = opt.get();
                String category = (String) placedBuildingRecordCategoryHandle.invokeExact(buildingRecord);
                return Optional.ofNullable(category);
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building category: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static Optional<BuildingInfo> getBuildingInfo(ServerLevel level, UUID buildingId) {
        init();
        if (!simuKraftLoaded || placedBuildingServiceGetMethod == null) {
            return Optional.empty();
        }
        try {
            Object optionalBuilding = (Object) placedBuildingServiceGetHandle.invokeExact(level, buildingId);
            Optional<?> opt = (Optional<?>) optionalBuilding;
            if (opt.isPresent()) {
                Object buildingRecord = opt.get();
                UUID bId = (UUID) placedBuildingRecordBuildingIdHandle.invokeExact(buildingRecord);
                UUID cId = (UUID) placedBuildingRecordCityIdHandle.invokeExact(buildingRecord);
                String category = (String) placedBuildingRecordCategoryHandle.invokeExact(buildingRecord);
                int bedCount = (int) placedBuildingRecordBedCountHandle.invokeExact(buildingRecord);
                int unitCount = (int) placedBuildingRecordUnitCountHandle.invokeExact(buildingRecord);
                return Optional.of(new BuildingInfo(bId, cId, category, bedCount, unitCount));
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get building info: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public static List<Object> listBuildings(String category) {
        init();
        if (!simuKraftLoaded || buildingCatalogListBuildingsMethod == null) {
            return List.of();
        }
        try {
            @SuppressWarnings("unchecked")
            List<Object> buildings = (List<Object>) buildingCatalogListBuildingsMethod.invoke(null, category);
            return buildings;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to list buildings: {}", e.getMessage());
            return List.of();
        }
    }

    public static boolean fireCitizen(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded || employmentServiceFireMethod == null) {
            return false;
        }
        try {
            Object result = (Object) employmentServiceFireHandle.invokeExact(level, citizenId, null, null, null, "citizen_manage_dismiss");
            if (result instanceof Optional<?> opt) {
                return opt.isPresent();
            }
            return true;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to fire citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean exileCitizen(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded || citizenManagerGetMethod == null || citizenManagerRemoveCitizenMethod == null) {
            return false;
        }
        try {
            Object citizenManager = (Object) citizenManagerGetHandle.invokeExact(level);
            citizenManagerRemoveCitizenHandle.invokeExact(citizenManager, citizenId);
            return true;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to exile citizen: {}", e.getMessage());
            return false;
        }
    }

    public static boolean reviveCitizen(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded || citizenManagerGetMethod == null) {
            return false;
        }
        try {
            Object citizenManager = (Object) citizenManagerGetHandle.invokeExact(level);
            if (citizenManagerReviveCitizenMethod != null) {
                citizenManagerReviveCitizenHandle.invokeExact(citizenManager, citizenId);
                return true;
            }
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                if (citizenDataSetDeadMethod != null) {
                    try {
                        citizenDataSetDeadHandle.invokeExact(citizenData, false);
                        return true;
                    } catch (Throwable e) {
                        SimUKraftExtra.LOGGER.warn("Failed to revive citizen via setDead: {}", e.getMessage());
                    }
                }
                try {
                    java.lang.reflect.Field deadField = citizenData.getClass().getDeclaredField("dead");
                    deadField.setAccessible(true);
                    deadField.setBoolean(citizenData, false);
                    return true;
                } catch (Exception e2) {
                    SimUKraftExtra.LOGGER.warn("Failed to revive citizen (no setDead or dead field): {}", e2.getMessage());
                }
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to revive citizen: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenCityId(ServerLevel level, UUID citizenId, UUID cityId) {
        init();
        if (!simuKraftLoaded || citizenDataSetCityIdMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetCityIdHandle.invokeExact(citizenData, cityId);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen cityId: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenName(ServerLevel level, UUID citizenId, String name) {
        init();
        if (!simuKraftLoaded || citizenDataSetNameMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetNameHandle.invokeExact(citizenData, name);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen name: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenAge(ServerLevel level, UUID citizenId, int age) {
        init();
        if (!simuKraftLoaded || citizenDataSetAgeMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetAgeHandle.invokeExact(citizenData, age);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen age: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenGender(ServerLevel level, UUID citizenId, String gender) {
        init();
        if (!simuKraftLoaded || citizenDataSetGenderMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetGenderHandle.invokeExact(citizenData, gender);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen gender: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenSkinPath(ServerLevel level, UUID citizenId, String skinPath) {
        init();
        if (!simuKraftLoaded || citizenDataSetSkinPathMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetSkinPathHandle.invokeExact(citizenData, skinPath);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen skinPath: {}", e.getMessage());
        }
        return false;
    }

    public static boolean setCitizenHealth(ServerLevel level, UUID citizenId, double health) {
        init();
        if (!simuKraftLoaded || citizenDataSetHealthMethod == null) {
            return false;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                citizenDataSetHealthHandle.invokeExact(citizenData, health);
                return true;
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to set citizen health: {}", e.getMessage());
        }
        return false;
    }

    public static String getCitizenSkinPath(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded || citizenDataSkinPathMethod == null) {
            return "";
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                Object result = (Object) citizenDataSkinPathHandle.invokeExact(citizenData);
                return result != null ? result.toString() : "";
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get citizen skinPath: {}", e.getMessage());
        }
        return "";
    }

    public static int getCitizenLevel(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded) {
            return 1;
        }
        try {
            Object optionalCitizen = (Object) findCitizenHandle.invokeExact(level, citizenId);
            Optional<?> opt = (Optional<?>) optionalCitizen;
            if (opt.isPresent()) {
                Object citizenData = opt.get();
                Object jobTypeObj = (Object) citizenDataJobTypeHandle.invokeExact(citizenData);
                Object snapshot = (Object) levelServiceSnapshotHandle.invokeExact(citizenData, jobTypeObj);
                return (int) skillSnapshotLevelHandle.invokeExact(snapshot);
            }
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.debug("Failed to get citizen level: {}", e.getMessage());
        }
        return 1;
    }

    public static void saveCitizenNow(ServerLevel level, UUID citizenId) {
        init();
        if (!simuKraftLoaded || citizenManagerSaveCitizenNowMethod == null) {
            return;
        }
        try {
            citizenManagerSaveCitizenNowHandle.invokeExact(citizenId);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to save citizen: {}", e.getMessage());
        }
    }

    public static void markCitizenManagerChanged(ServerLevel level) {
        init();
        if (!simuKraftLoaded || citizenManagerGetMethod == null || citizenManagerMarkChangedMethod == null) {
            return;
        }
        try {
            Object citizenManager = (Object) citizenManagerGetHandle.invokeExact(level);
            citizenManagerMarkChangedHandle.invokeExact(citizenManager);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.debug("Failed to mark citizen manager changed: {}", e.getMessage());
        }
    }

    public static void refreshEmploymentForCitizen(ServerLevel level, UUID citizenId, UUID workplaceId) {
        init();
        if (!simuKraftLoaded) {
            return;
        }
        if (employmentServiceRefreshCitizenMethod != null) {
            try {
                employmentServiceRefreshCitizenHandle.invokeExact(level, citizenId);
                SimUKraftExtra.LOGGER.debug("Refreshed employment for citizen: {}", citizenId);
            } catch (Throwable e) {
                SimUKraftExtra.LOGGER.debug("Failed to refresh employment via refreshCitizen: {}", e.getMessage());
            }
        }
        if (employmentServiceAssignWorkplaceMethod != null && workplaceId != null) {
            try {
                employmentServiceAssignWorkplaceHandle.invokeExact(level, citizenId, workplaceId);
                SimUKraftExtra.LOGGER.debug("Assigned workplace {} for citizen: {}", workplaceId, citizenId);
            } catch (Throwable e) {
                SimUKraftExtra.LOGGER.debug("Failed to assign workplace: {}", e.getMessage());
            }
        }
    }

    public static Object getCitizenManager(ServerLevel level) {
        init();
        if (!simuKraftLoaded || citizenManagerGetMethod == null) {
            return null;
        }
        try {
            return (Object) citizenManagerGetHandle.invokeExact(level);
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to get citizen manager: {}", e.getMessage());
            return null;
        }
    }

    public static boolean syncCitizenEntity(ServerLevel level, Object citizenEntity) {
        init();
        if (!simuKraftLoaded || syncEntityMethod == null) {
            return false;
        }
        try {
            syncEntityHandle.invokeExact(level, citizenEntity);
            return true;
        } catch (Throwable e) {
            SimUKraftExtra.LOGGER.warn("Failed to sync citizen entity: {}", e.getMessage());
            return false;
        }
    }

    public static Class<?> getCitizenEntityClass() {
        init();
        return citizenEntityClass;
    }

    public static Class<?> getCitizenDataClass() {
        init();
        return citizenDataClass;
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

        public UUID uuid() {
            return uuid;
        }

        public String name() {
            return name;
        }

        public String gender() {
            return gender;
        }

        public int age() {
            return age;
        }

        public int lifespan() {
            return lifespan;
        }

        public int level() {
            return level;
        }

        public int xp() {
            return xp;
        }

        public int maxLevel() {
            return maxLevel;
        }

        public String homeInfo() {
            return homeInfo;
        }

        public String workplaceInfo() {
            return workplaceInfo;
        }

        public BlockPos workplacePos() {
            return workplacePos;
        }

        public String jobType() {
            return jobType;
        }

        public String jobId() {
            return jobId;
        }

        public String jobName() {
            return jobName;
        }

        public double health() {
            return health;
        }

        public double happiness() {
            return happiness;
        }

        public String workStatus() {
            return workStatus;
        }

        public UUID cityId() {
            return cityId;
        }

        public int bedCount() {
            return bedCount;
        }

        public int unitCount() {
            return unitCount;
        }

        public boolean pregnant() {
            return pregnant;
        }

        public int pregnancyDays() {
            return pregnancyDays;
        }

        public boolean married() {
            return married;
        }

        public String spouseName() {
            return spouseName;
        }

        public String familyName() {
            return familyName;
        }

        public String clanName() {
            return clanName;
        }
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
        init();
        List<ActiveBuildTask> result = new ArrayList<>();
        if (!simuKraftLoaded) return result;

        // 每次检测前清理过期缓存（不依赖世界重置，超过TTL自动失效）
        long nowGameTime = level.getGameTime();
        materialCache.entrySet().removeIf(e -> (nowGameTime - e.getValue().cacheTime) > MATERIAL_CACHE_TTL);

        List<ActiveBuildTask> precise = getActiveBuildTasksPrecise(level, shopItems);
        if (!precise.isEmpty()) {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式获取到{}个活跃建造任务", precise.size());
            return precise;
        }

        if (builderConstructionServiceGetActiveTasksMethod == null || buildingTaskDataClass == null) {
            return result;
        }

        try {
            Object rawResult;
            if (builderConstructionServiceGetActiveTasksMethod.getParameterCount() == 0) {
                rawResult = builderConstructionServiceGetActiveTasksMethod.invoke(null);
            } else {
                rawResult = builderConstructionServiceGetActiveTasksMethod.invoke(null, level);
            }

            if (rawResult == null) return result;

            Collection<?> tasks;
            if (rawResult instanceof Collection) {
                tasks = (Collection<?>) rawResult;
            } else if (rawResult instanceof Optional) {
                tasks = (Collection<?>) ((Optional<?>) rawResult).map(o -> o instanceof Collection ? o : List.of()).orElse(List.of());
            } else {
                return result;
            }

            for (Object task : tasks) {
                if (task == null) continue;

                BlockPos pos = null;
                UUID buildingId = null;
                UUID cityId = null;
                Map<Item, Integer> materials = new HashMap<>();

                try {
                    if (buildingTaskDataPosField != null) {
                        Object v = buildingTaskDataPosField.get(task);
                        if (v instanceof BlockPos) pos = (BlockPos) v;
                    }
                } catch (Exception ignored) {}

                try {
                    if (buildingTaskDataBuildingIdField != null) {
                        Object v = buildingTaskDataBuildingIdField.get(task);
                        if (v instanceof UUID) buildingId = (UUID) v;
                    }
                } catch (Exception ignored) {}

                try {
                    if (buildingTaskDataCityIdField != null) {
                        Object v = buildingTaskDataCityIdField.get(task);
                        if (v instanceof UUID) cityId = (UUID) v;
                    }
                } catch (Exception ignored) {}

                try {
                    if (buildingTaskDataGetMaterialsMethod != null) {
                        Object rawMat = (Object) buildingTaskDataGetMaterialsHandle.invokeExact(task);
                        if (rawMat instanceof Map) {
                            for (Map.Entry<?, ?> e : ((Map<?, ?>) rawMat).entrySet()) {
                                Item item = null;
                                int qty = 0;
                                if (e.getKey() instanceof Item) {
                                    item = (Item) e.getKey();
                                } else if (e.getKey() instanceof ItemStack) {
                                    item = ((ItemStack) e.getKey()).getItem();
                                }
                                if (e.getValue() instanceof Number) {
                                    qty = ((Number) e.getValue()).intValue();
                                }
                                if (item != null && qty > 0) {
                                    materials.merge(item, qty, Integer::sum);
                                }
                            }
                        } else if (rawMat instanceof List) {
                            for (Object o : (List<?>) rawMat) {
                                if (o instanceof ItemStack) {
                                    ItemStack s = (ItemStack) o;
                                    if (!s.isEmpty()) {
                                        materials.merge(s.getItem(), s.getCount(), Integer::sum);
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}

                if (pos != null) {
                    result.add(new ActiveBuildTask(pos, buildingId, cityId, materials));
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to get active build tasks: {}", e.getMessage());
        }

        return result;
    }

    private static List<ActiveBuildTask> getActiveBuildTasksPrecise(ServerLevel level, Set<Item> shopItems) {
        long totalStart = System.nanoTime();
        long tCollectRuntimes = 0;
        List<ActiveBuildTask> result = new ArrayList<>();
        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式开始扫描, level={}, 商店物品{}种", level.dimension().location(), shopItems.size());

        if (builderConstructionServiceLevelRuntimesField == null
                || levelRuntimeTasksByCitizenField == null
                || taskRuntimeTaskField == null) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 精确模式缺少反射字段: levelRuntimes={}, tasksByCitizen={}, taskField={}",
                    builderConstructionServiceLevelRuntimesField != null,
                    levelRuntimeTasksByCitizenField != null,
                    taskRuntimeTaskField != null);
            return result;
        }

        try {
            long t0 = System.nanoTime();
            // 收集所有有任务的 LevelRuntime（不只是第一个，确保所有建筑都被处理）
            List<Object> allLevelRuntimes = new ArrayList<>();

            // 先尝试 runtime() 方法
            if (builderConstructionServiceRuntimeMethod != null) {
                try {
                    Object candidate = builderConstructionServiceRuntimeMethod.invoke(null, level);
                    if (candidate != null) {
                        Map<?, ?> tasks = (Map<?, ?>) levelRuntimeTasksByCitizenField.get(candidate);
                        if (tasks != null && !tasks.isEmpty()) {
                            allLevelRuntimes.add(candidate);
                            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 通过 runtime() 方法获取到有任务的 LevelRuntime, 任务数={}", tasks.size());
                        }
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] runtime() 方法调用失败: {}", e.getMessage());
                }
            }

            // 遍历所有 LEVEL_RUNTIMES，收集所有有任务的（不 break）
            Map<?, ?> levelRuntimes = (Map<?, ?>) builderConstructionServiceLevelRuntimesField.get(null);
            if (levelRuntimes != null) {
                SimUKraftExtra.LOGGER.debug("[BuilderSupply] 遍历 LEVEL_RUNTIMES (共{}个)", levelRuntimes.size());
                for (Map.Entry<?, ?> entry : levelRuntimes.entrySet()) {
                    Object lr = entry.getValue();
                    if (lr == null) continue;
                    // 避免重复添加（runtime() 方法可能已经加过了）
                    if (allLevelRuntimes.contains(lr)) continue;
                    try {
                        Map<?, ?> tasks = (Map<?, ?>) levelRuntimeTasksByCitizenField.get(lr);
                        if (tasks != null && !tasks.isEmpty()) {
                            allLevelRuntimes.add(lr);
                            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 找到有任务的 LevelRuntime, key={}, 任务数={}", entry.getKey(), tasks.size());
                        }
                    } catch (Exception ignored) {}
                }
            }
            tCollectRuntimes = System.nanoTime() - t0;

            if (allLevelRuntimes.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[BuilderSupply] 精确模式未找到有任务的 LevelRuntime");
                return result;
            }

            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 共找到{}个有任务的 LevelRuntime", allLevelRuntimes.size());

            // 遍历所有 LevelRuntime 中的所有任务（确保每个建筑都被处理）
            for (Object levelRuntime : allLevelRuntimes) {
                Map<?, ?> tasksByCitizen = (Map<?, ?>) levelRuntimeTasksByCitizenField.get(levelRuntime);
                if (tasksByCitizen == null || tasksByCitizen.isEmpty()) continue;

                SimUKraftExtra.LOGGER.debug("[BuilderSupply] 当前 LevelRuntime 有{}个活跃任务", tasksByCitizen.size());

            for (Object taskRuntime : tasksByCitizen.values()) {
                try {
                    if (taskRuntime == null) continue;
                    Object taskObj = taskRuntimeTaskField.get(taskRuntime);
                    if (taskObj == null) continue;

                    String missingMaterialName = null;
                    if (taskRuntimeMissingMaterialNameField != null) {
                        try {
                            missingMaterialName = (String) taskRuntimeMissingMaterialNameField.get(taskRuntime);
                        } catch (Exception ignored) {}
                    }

                    BlockPos buildBoxPos = null;
                    UUID cityId = null;
                    UUID citizenId = null;
                    int currentBlockIndex = 0;
                    String status = "";

                    try { buildBoxPos = (BlockPos) buildingTaskDataClass.getMethod("buildBoxPos").invoke(taskObj); } catch (Exception ignored) {}
                    try { cityId = (UUID) buildingTaskDataClass.getMethod("cityId").invoke(taskObj); } catch (Exception ignored) {}
                    try { citizenId = (UUID) buildingTaskDataClass.getMethod("citizenId").invoke(taskObj); } catch (Exception ignored) {}
                    try { currentBlockIndex = (Integer) buildingTaskDataClass.getMethod("currentBlockIndex").invoke(taskObj); } catch (Exception ignored) {}
                    try { status = (String) buildingTaskDataClass.getMethod("status").invoke(taskObj); } catch (Exception ignored) {}

                    if (buildBoxPos == null) {
                        SimUKraftExtra.LOGGER.warn("[BuilderSupply] 任务 buildBoxPos 为 null，跳过");
                        continue;
                    }

                    boolean isPaused = status != null && (status.equalsIgnoreCase("PAUSED_OFFLINE")
                            || status.equalsIgnoreCase("PAUSED_RESTING")
                            || status.equalsIgnoreCase("INTERRUPTED")
                            || status.equalsIgnoreCase("COMPLETED"));
                    if (isPaused) {
                        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 任务已暂停或完成: {}", status);
                        continue;
                    }

                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 正在计算材料: buildBox={}, 进度={}, 状态={}", buildBoxPos, currentBlockIndex, status);
                    Map<Item, Integer> materials = calculateRemainingMaterials(buildBoxPos, taskObj, currentBlockIndex, shopItems, level.getGameTime());

                    SimUKraftExtra.LOGGER.debug("[BuilderSupply] 任务: buildBox={}, 进度={}, 状态={}, 需{}种材料, 缺少材料名={}",
                            buildBoxPos, currentBlockIndex, status, materials.size(), missingMaterialName);

                    result.add(new ActiveBuildTask(buildBoxPos, citizenId, cityId, materials));
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[BuilderSupply] 处理单个任务失败: {}", e.toString());
                }
            }
            } // LevelRuntime 循环结束
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 精确模式获取任务失败: {}", e.getMessage());
        }
        long totalTime = System.nanoTime() - totalStart;
        SimUKraftExtra.LOGGER.info("[BuilderSupply-Timing] 精确模式总耗时: {}ms, 收集LevelRuntime: {}ms, 返回任务数: {}",
                totalTime / 1_000_000, tCollectRuntimes / 1_000_000, result.size());
        SimUKraftExtra.LOGGER.debug("[BuilderSupply] 精确模式扫描完成, 返回{}个任务", result.size());
        return result;
    }

    /**
     * 计算剩余材料需求。
     * 
     * 性能优化（针对 max MSPT 峰值）：
     * 1. 第一次调用时，遍历整个建筑算出总需求并缓存
     * 2. 后续调用时，如果进度 (currentBlockIndex) 没变，直接返回缓存的剩余需求（零开销）
     * 3. 如果进度增加了，只遍历增量部分（从上次进度到当前进度），从总需求中减去
     * 
     * 这避免了每次检测（每10秒）都重新遍历整个建筑的所有剩余方块（可能上千个）。
     */
    private static Map<Item, Integer> calculateRemainingMaterials(BlockPos buildBoxPos, Object taskObj,
                                                                     int currentBlockIndex, Set<Item> shopItems,
                                                                     long gameTime) {
        long tStart = System.nanoTime();
        Map<Item, Integer> result = new HashMap<>();
        if (builderConstructionServiceResolveCachedMethod == null
                || cachedStructureBlocksMethod == null
                || buildingBlockDataStateMethod == null
                || workMaterialPolicyRequestForBlockMethod == null) {
            return result;
        }

        try {
            Object cachedStructure = builderConstructionServiceResolveCachedMethod.invoke(null, taskObj);
            if (cachedStructure == null) return result;

            Collection<?> blocks;
            try {
                Object rawBlocks = cachedStructureBlocksMethod.invoke(cachedStructure);
                if (rawBlocks instanceof Collection) {
                    blocks = (Collection<?>) rawBlocks;
                } else {
                    return result;
                }
            } catch (IllegalAccessException e) {
                try {
                    java.lang.invoke.MethodHandles.Lookup lookup = java.lang.invoke.MethodHandles.privateLookupIn(
                            cachedStructure.getClass(), java.lang.invoke.MethodHandles.lookup());
                    java.lang.invoke.MethodHandle mh = lookup.unreflect(cachedStructureBlocksMethod);
                    Object rawBlocks = mh.invoke(cachedStructure);
                    if (rawBlocks instanceof Collection) {
                        blocks = (Collection<?>) rawBlocks;
                    } else {
                        return result;
                    }
                } catch (Throwable e2) {
                    return result;
                }
            }

            int totalBlocks = blocks.size();
            int safeIndex = Math.max(0, Math.min(currentBlockIndex, totalBlocks));

            // 用 totalBlocks + TTL 双重验证缓存（totalBlocks 不同说明建筑换了）
            // 如果 gameTime < cacheTime 说明世界重置了（进/出世界），缓存全部失效
            CachedMaterialData cached = materialCache.get(buildBoxPos);
            boolean worldReset = cached != null && gameTime < cached.cacheTime;
            if (worldReset) {
                materialCache.clear();
                cached = null;
            }
            boolean cacheValid = cached != null
                    && cached.totalBlocks == totalBlocks
                    && (gameTime - cached.cacheTime) < MATERIAL_CACHE_TTL;

            Map<Item, Integer> totalMaterials;

            if (cacheValid) {
                // 缓存有效，使用缓存的总需求
                totalMaterials = cached.totalMaterials;
            } else {
                // 缓存失效，重新计算总需求（只遍历这一次，下次就用缓存）
                totalMaterials = new HashMap<>();
                int[] stats = {0, 0, 0, 0, 0};
                Map<String, Integer> skippedStates = new HashMap<>();

                if (blocks instanceof List) {
                    for (Object blockData : (List<?>) blocks) {
                        processBlockData(blockData, totalMaterials, shopItems, stats, skippedStates);
                    }
                } else {
                    for (Object blockData : blocks) {
                        processBlockData(blockData, totalMaterials, shopItems, stats, skippedStates);
                    }
                }

                // 存入缓存
                materialCache.put(buildBoxPos, new CachedMaterialData(
                        new HashMap<>(totalMaterials), totalBlocks, gameTime));

                int totalMatCount = 0;
                for (int c : totalMaterials.values()) totalMatCount += c;
                SimUKraftExtra.LOGGER.info("[BuilderSupply] 建筑{}材料需求已缓存: 总{}方块, 共{}种{}个材料",
                        buildBoxPos, totalBlocks, totalMaterials.size(), totalMatCount);
            }

            // 从总需求中减去已完成的部分（遍历 0 到 safeIndex）
            // 优化：如果进度为 0，直接返回总需求
            if (safeIndex <= 0) {
                result.putAll(totalMaterials);
                return result;
            }

            // 复制总需求，然后减去已完成的
            result.putAll(totalMaterials);
            int[] stats = {0, 0, 0, 0, 0};
            Map<String, Integer> skipped = new HashMap<>();

            if (blocks instanceof List) {
                List<?> blockList = (List<?>) blocks;
                for (int i = 0; i < safeIndex && i < blockList.size(); i++) {
                    subtractBlockMaterial(blockList.get(i), result, shopItems, stats, skipped);
                }
            } else {
                int idx = 0;
                for (Object blockData : blocks) {
                    if (idx >= safeIndex) break;
                    subtractBlockMaterial(blockData, result, shopItems, stats, skipped);
                    idx++;
                }
            }

            // 移除数量 <= 0 的条目
            result.values().removeIf(c -> c <= 0);

        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 计算材料需求失败: {}", e.toString());
        }
        long tElapsed = System.nanoTime() - tStart;
        // 只在耗时超过 10ms 时打印（快速调用不打日志）
        if (tElapsed > 10_000_000) {
            SimUKraftExtra.LOGGER.info("[BuilderSupply-Timing] 计算材料需求(建筑{}): {}ms, 缓存命中: {}, 进度: {}/{}, 结果{}种",
                    buildBoxPos, tElapsed / 1_000_000,
                    materialCache.get(buildBoxPos) != null,
                    currentBlockIndex,
                    materialCache.get(buildBoxPos) != null ? materialCache.get(buildBoxPos).totalBlocks : "?",
                    result.size());
        }
        return result;
    }

    /**
     * 从剩余材料中减去一个已完成方块的需求。
     * 与 processBlockData 逻辑相同，但操作是减去而不是加上。
     */
    private static void subtractBlockMaterial(Object blockData, Map<Item, Integer> remaining,
                                                Set<Item> shopItems, int[] stats, Map<String, Integer> skipped) {
        if (blockData == null) { stats[0]++; return; }
        try {
            Object state = buildingBlockDataStateMethod.invoke(blockData);
            if (state == null) { stats[1]++; return; }
            String stateName = state.toString();

            // 跳过空气方块（不需要任何材料建造）
            if (stateName.contains("minecraft:air") || stateName.contains("minecraft:cave_air")
                    || stateName.contains("minecraft:void_air")) {
                return;
            }

            Object request = workMaterialPolicyRequestForBlockMethod.invoke(null, state);
            if (request == null) { stats[2]++; recordSkipped(skipped, stateName); return; }

            boolean isEmpty = false;
            if (workMaterialRequestIsEmptyMethod != null) {
                Boolean emptyResult = (Boolean) workMaterialRequestIsEmptyMethod.invoke(request);
                isEmpty = emptyResult != null && emptyResult;
            }
            if (isEmpty) { stats[3]++; recordSkipped(skipped, stateName); return; }

            if (workMaterialRequestAcceptedItemsMethod != null) {
                Object rawAccepted = workMaterialRequestAcceptedItemsMethod.invoke(request);
                Collection<?> acceptedItems;
                if (rawAccepted instanceof Collection) {
                    acceptedItems = (Collection<?>) rawAccepted;
                } else {
                    stats[4]++; recordSkipped(skipped, stateName); return;
                }
                if (acceptedItems.isEmpty()) { stats[4]++; recordSkipped(skipped, stateName); return; }

                // 选择逻辑与 processBlockData 保持一致
                String statePrefix = extractWoodPrefix(stateName);
                Item chosenItem = null;

                if (shopItems != null && !shopItems.isEmpty() && statePrefix != null) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item && shopItems.contains(item)) {
                            String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                            if (itemKey.contains("minecraft:" + statePrefix)) {
                                chosenItem = item;
                                break;
                            }
                        }
                    }
                }
                if (chosenItem == null && shopItems != null && !shopItems.isEmpty()) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item && shopItems.contains(item)) {
                            chosenItem = item;
                            break;
                        }
                    }
                }
                if (chosenItem == null && statePrefix != null) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item) {
                            String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                            if (itemKey.contains("minecraft:" + statePrefix)) {
                                chosenItem = item;
                                break;
                            }
                        }
                    }
                }
                if (chosenItem == null) {
                    Object firstItem = acceptedItems.iterator().next();
                    if (firstItem instanceof Item) {
                        chosenItem = (Item) firstItem;
                    }
                }
                if (chosenItem != null) {
                    remaining.merge(chosenItem, -1, Integer::sum);
                } else {
                    stats[4]++; recordSkipped(skipped, stateName);
                }
            } else {
                stats[4]++; recordSkipped(skipped, stateName);
            }
        } catch (Exception e) {
            stats[4]++;
        }
    }

    private static void processBlockData(Object blockData, Map<Item, Integer> materials, Set<Item> shopItems,
                                          int[] stats, Map<String, Integer> skippedStates) {
        if (blockData == null) { stats[0]++; return; }
        try {
            Object state = buildingBlockDataStateMethod.invoke(blockData);
            if (state == null) { stats[1]++; return; }
            String stateName = state.toString();

            // 跳过空气方块（不需要任何材料建造）
            if (stateName.contains("minecraft:air") || stateName.contains("minecraft:cave_air")
                    || stateName.contains("minecraft:void_air")) {
                return;
            }

            Object request = workMaterialPolicyRequestForBlockMethod.invoke(null, state);
            if (request == null) { stats[2]++; recordSkipped(skippedStates, stateName); return; }

            boolean isEmpty = false;
            if (workMaterialRequestIsEmptyMethod != null) {
                Boolean emptyResult = (Boolean) workMaterialRequestIsEmptyMethod.invoke(request);
                isEmpty = emptyResult != null && emptyResult;
            }
            if (isEmpty) { stats[3]++; recordSkipped(skippedStates, stateName); return; }

            if (workMaterialRequestAcceptedItemsMethod != null) {
                Object rawAccepted = workMaterialRequestAcceptedItemsMethod.invoke(request);
                Collection<?> acceptedItems;
                if (rawAccepted instanceof Set) {
                    acceptedItems = (Set<?>) rawAccepted;
                } else if (rawAccepted instanceof List) {
                    acceptedItems = (List<?>) rawAccepted;
                } else if (rawAccepted instanceof Collection) {
                    acceptedItems = (Collection<?>) rawAccepted;
                } else {
                    stats[4]++; recordSkipped(skippedStates, stateName); return;
                }
                if (acceptedItems.isEmpty()) { stats[4]++; recordSkipped(skippedStates, stateName); return; }

                // 选择策略：优先选同种木头（同前缀）且在商店中的物品
                // 例如 oak_stairs 优先选 oak_planks，而不是 birch_planks
                String statePrefix = extractWoodPrefix(stateName);
                Item chosenItem = null;

                // 第一优先：同种木头 + 在商店中
                if (shopItems != null && !shopItems.isEmpty() && statePrefix != null) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item && shopItems.contains(item)) {
                            String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                            if (itemKey.contains("minecraft:" + statePrefix)) {
                                chosenItem = item;
                                break;
                            }
                        }
                    }
                }
                // 第二优先：在商店中的任何物品
                if (chosenItem == null && shopItems != null && !shopItems.isEmpty()) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item && shopItems.contains(item)) {
                            chosenItem = item;
                            break;
                        }
                    }
                }
                // 第三优先：同种木头（不在商店中也能用）
                if (chosenItem == null && statePrefix != null) {
                    for (Object obj : acceptedItems) {
                        if (obj instanceof Item item) {
                            String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                            if (itemKey.contains("minecraft:" + statePrefix)) {
                                chosenItem = item;
                                break;
                            }
                        }
                    }
                }
                // 兜底：使用第一个（默认）
                if (chosenItem == null) {
                    Object firstItem = acceptedItems.iterator().next();
                    if (firstItem instanceof Item) {
                        chosenItem = (Item) firstItem;
                    }
                }
                if (chosenItem != null) {
                    materials.merge(chosenItem, 1, Integer::sum);
                } else {
                    stats[4]++; recordSkipped(skippedStates, stateName);
                }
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

    /**
     * 从方块状态名中提取木头种类前缀。
     * 例如 "Block{minecraft:oak_stairs}[...]" → "oak"
     *      "Block{minecraft:birch_planks}[...]" → "birch"
     *      "Block{minecraft:polished_diorite_stairs}[...]" → "polished_diorite"
     */
    private static String extractWoodPrefix(String stateName) {
        if (stateName == null) return null;
        // 提取 minecraft:xxx 部分
        int idx = stateName.indexOf("minecraft:");
        if (idx < 0) return null;
        String sub = stateName.substring(idx + 10); // "minecraft:" 长度10
        // 截取到第一个非字母字符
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
        // 移除已知的后缀
        String[] suffixes = {"_stairs", "_slab", "_fence", "_fence_gate", "_door", "_trapdoor", "_button", "_pressure_plate", "_sign", "_wall", "_leaves", "_log", "_wood", "_planks"};
        for (String suffix : suffixes) {
            if (fullName.endsWith(suffix)) {
                return fullName.substring(0, fullName.length() - suffix.length());
            }
        }
        return fullName;
    }

    /**
     * 获取工作方块六面紧贴的容器位置（与主模组 WorkContainerService.adjacentContainers 行为一致）。
     */
    public static List<BlockPos> getAdjacentContainers(ServerLevel level, BlockPos workBlockPos) {
        init();
        List<BlockPos> result = new ArrayList<>();
        if (!simuKraftLoaded || level == null || workBlockPos == null) return result;
        try {
            if (workContainerServiceAdjacentContainersMethod != null) {
                Object raw = workContainerServiceAdjacentContainersMethod.invoke(null, level, workBlockPos);
                if (raw instanceof List<?> list) {
                    for (Object obj : list) {
                        if (obj instanceof BlockPos pos) result.add(pos);
                    }
                }
            } else {
                // fallback：手动扫描六面
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    BlockPos candidate = workBlockPos.relative(dir);
                    if (level.getBlockEntity(candidate) instanceof net.minecraft.world.Container) {
                        result.add(candidate);
                    }
                }
            }
        } catch (Exception ignored) {}
        return result;
    }

    /**
     * 通过建造盒子位置找到对应的 TaskRuntime，调用 materialCache.markDirty() 刷新缓存。
     */
    public static void markMaterialCacheDirty(ServerLevel level, BlockPos buildBoxPos) {
        init();
        if (!simuKraftLoaded || level == null || buildBoxPos == null) return;

        // 立即清空我们自己的材料缓存，确保下次 calculateRemainingMaterials 重新计算
        materialCache.remove(buildBoxPos);

        try {
            // 遍历 LEVEL_RUNTIMES 找到对应 TaskRuntime
            if (builderConstructionServiceLevelRuntimesField == null) return;
            Object runtimesMap = builderConstructionServiceLevelRuntimesField.get(null);
            if (!(runtimesMap instanceof ConcurrentHashMap<?, ?> map)) return;

            for (Object runtimeObj : map.values()) {
                if (runtimeObj == null) continue;
                Object tasksByCitizen = null;
                for (java.lang.reflect.Field f : runtimeObj.getClass().getDeclaredFields()) {
                    if (f.getName().equals("tasksByCitizen")) {
                        f.setAccessible(true);
                        tasksByCitizen = f.get(runtimeObj);
                        break;
                    }
                }
                if (!(tasksByCitizen instanceof ConcurrentMap<?, ?> citizenMap)) continue;

                for (Object taskRuntimeObj : citizenMap.values()) {
                    if (taskRuntimeObj == null) continue;
                    // 获取 task 字段
                    Object task = null;
                    Object materialCache = null;
                    for (java.lang.reflect.Field f : taskRuntimeObj.getClass().getDeclaredFields()) {
                        f.setAccessible(true);
                        if (f.getName().equals("task")) task = f.get(taskRuntimeObj);
                        if (f.getName().equals("materialCache")) materialCache = f.get(taskRuntimeObj);
                    }
                    if (task == null || materialCache == null) continue;

                    // 获取 buildBoxPos
                    BlockPos taskBuildBoxPos = null;
                    for (java.lang.reflect.Method m : task.getClass().getMethods()) {
                        if (m.getName().equals("buildBoxPos") && m.getParameterCount() == 0) {
                            Object raw = m.invoke(task);
                            if (raw instanceof BlockPos bp) taskBuildBoxPos = bp;
                            break;
                        }
                    }
                    if (buildBoxPos.equals(taskBuildBoxPos)) {
                        // 调用 markDirty()
                        for (java.lang.reflect.Method m : materialCache.getClass().getMethods()) {
                            if (m.getName().equals("markDirty") && m.getParameterCount() == 0) {
                                m.invoke(materialCache);
                                SimUKraftExtra.LOGGER.info("[BuilderSupply] ✓ 已刷新 WorkMaterialCache 缓存 (建造盒{})", buildBoxPos);
                                return;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 刷新缓存失败: {}", e.getMessage());
        }
    }
}
