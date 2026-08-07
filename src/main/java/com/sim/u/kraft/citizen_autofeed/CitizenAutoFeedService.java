package com.sim.u.kraft.citizen_autofeed;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.shop.ShopItem;
import com.sim.u.kraft.shop.ShopService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.food.FoodProperties;

import java.util.*;

public class CitizenAutoFeedService {

    public static void feedCitizens(ServerLevel level) {
        CitizenAutoFeedConfig config = CitizenAutoFeedConfig.getInstance();
        if (!config.isEnabled()) {
            SimUKraftExtra.LOGGER.info("市民自动进食已禁用");
            return;
        }

        if (!SimuKraftCompat.isSimuKraftLoaded()) {
            SimUKraftExtra.LOGGER.info("SimuKraft未加载");
            return;
        }

        List<ShopItem> shopItems = ShopService.getShopItems(config.getShopName());
        if (shopItems.isEmpty()) {
            SimUKraftExtra.LOGGER.info("商店 {} 物品为空，尝试使用 default 商店", config.getShopName());
            shopItems = ShopService.getShopItems("default");
        }
        if (shopItems.isEmpty()) {
            SimUKraftExtra.LOGGER.info("所有商店物品都为空");
            return;
        }
        SimUKraftExtra.LOGGER.info("商店物品数量: {}", shopItems.size());

        Set<UUID> processedCities = new HashSet<>();
        List<SimuKraftCompat.CitizenInfo> allCitizens = getAllCitizens(level);
        SimUKraftExtra.LOGGER.info("找到 {} 个市民", allCitizens.size());

        for (SimuKraftCompat.CitizenInfo citizen : allCitizens) {
            try {
                processedCities.add(citizen.cityId());
                feedCitizen(level, citizen, shopItems, config);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("Failed to feed citizen {}: {}", citizen.name(), e.getMessage());
            }
        }

        SimUKraftExtra.LOGGER.info("市民自动进食完成，处理了 {} 个城市的市民", processedCities.size());
    }

    private static List<SimuKraftCompat.CitizenInfo> getAllCitizens(ServerLevel level) {
        List<SimuKraftCompat.CitizenInfo> allCitizens = new ArrayList<>();
        Set<UUID> processedCityIds = new HashSet<>();
        
        try {
            Class<?> cityManagerClass = Class.forName("common.cn.kafei.simukraft.city.CityManager");
            java.lang.reflect.Method getCitiesMethod = cityManagerClass.getMethod("getCities", ServerLevel.class);
            
            List<?> cityList = (List<?>) getCitiesMethod.invoke(null, level);
            SimUKraftExtra.LOGGER.info("方法1 - 通过CityManager找到 {} 个城市", cityList.size());
            
            for (Object cityData : cityList) {
                java.lang.reflect.Method cityIdMethod = cityData.getClass().getMethod("id");
                UUID cityId = (UUID) cityIdMethod.invoke(cityData);
                
                if (processedCityIds.add(cityId)) {
                    SimUKraftExtra.LOGGER.info("处理城市: {}", cityId);
                    List<SimuKraftCompat.CitizenInfo> citizensInCity = SimuKraftCompat.listCitizensByCity(level, cityId);
                    SimUKraftExtra.LOGGER.info("城市 {} 有 {} 个市民", cityId, citizensInCity.size());
                    allCitizens.addAll(citizensInCity);
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("方法1失败，尝试方法2: {}", e.getMessage());
            
            try {
                Class<?> cityServiceClass = Class.forName("common.cn.kafei.simukraft.city.CityService");
                java.lang.reflect.Method getAllCitiesMethod = cityServiceClass.getMethod("getAllCities", ServerLevel.class);
                
                List<?> cityList = (List<?>) getAllCitiesMethod.invoke(null, level);
                SimUKraftExtra.LOGGER.info("方法2 - 通过CityService找到 {} 个城市", cityList.size());
                
                for (Object cityData : cityList) {
                    java.lang.reflect.Method cityIdMethod = cityData.getClass().getMethod("id");
                    UUID cityId = (UUID) cityIdMethod.invoke(cityData);
                    
                    if (processedCityIds.add(cityId)) {
                        List<SimuKraftCompat.CitizenInfo> citizensInCity = SimuKraftCompat.listCitizensByCity(level, cityId);
                        allCitizens.addAll(citizensInCity);
                    }
                }
            } catch (Exception e2) {
                SimUKraftExtra.LOGGER.warn("方法2失败，尝试方法3: {}", e2.getMessage());
                
                for (net.minecraft.server.level.ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                    SimUKraftExtra.LOGGER.info("处理玩家: {}", player.getName().getString());
                    Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
                    if (cityOpt.isPresent()) {
                        UUID cityId = cityOpt.get().cityId();
                        if (processedCityIds.add(cityId)) {
                            SimUKraftExtra.LOGGER.info("找到玩家 {} 的城市: {}", player.getName().getString(), cityId);
                            List<SimuKraftCompat.CitizenInfo> citizensInCity = SimuKraftCompat.listCitizensByCity(level, cityId);
                            SimUKraftExtra.LOGGER.info("城市 {} 有 {} 个市民", cityId, citizensInCity.size());
                            allCitizens.addAll(citizensInCity);
                        }
                    }
                }
            }
        }
        
        return allCitizens;
    }

    private static void feedCitizen(ServerLevel level, SimuKraftCompat.CitizenInfo citizen,
                                    List<ShopItem> shopItems, CitizenAutoFeedConfig config) {
        Mob citizenEntity = SimuKraftCompat.findCitizenEntity(level, citizen.uuid());
        if (citizenEntity == null) {
            SimUKraftExtra.LOGGER.info("市民 {} 的实体不存在", citizen.name());
            return;
        }

        double hunger = SimuKraftCompat.getHungerValue(citizenEntity);
        SimUKraftExtra.LOGGER.info("市民 {} 的饥饿值: {}, 阈值: {}", citizen.name(), hunger, config.getHungerThreshold());
        if (hunger >= config.getHungerThreshold()) {
            return;
        }

        double cityBalance = SimuKraftCompat.getCityBalance(level, citizen.cityId());
        SimUKraftExtra.LOGGER.info("市民 {} 的城市余额: {}", citizen.name(), cityBalance);
        if (cityBalance <= 0) {
            return;
        }

        ShopItem cheapestFood = findCheapestFood(shopItems, config.getFoodItems());
        SimUKraftExtra.LOGGER.info("配置食物列表中最便宜的食物: {}", cheapestFood != null ? cheapestFood.itemKey() : "null");
        if (cheapestFood == null || cheapestFood.buyPrice() <= 0) {
            SimUKraftExtra.LOGGER.info("配置食物列表中没有找到食物，从所有商店物品中自动筛选食物");
            cheapestFood = findCheapestFoodFromAll(shopItems);
            SimUKraftExtra.LOGGER.info("所有物品中最便宜的食物: {}", cheapestFood != null ? cheapestFood.itemKey() : "null");
        }
        if (cheapestFood == null || cheapestFood.buyPrice() <= 0) {
            return;
        }

        double hungerNeeded = 20.0 - hunger;
        int quantity = calculateNeededQuantity(hungerNeeded, cheapestFood);
        
        if (quantity <= 0) {
            return;
        }

        quantity = Math.min(quantity, cheapestFood.maxBuyQuantity());
        quantity = Math.min(quantity, 10);

        double totalCost = cheapestFood.buyPriceForQuantity(quantity);
        if (totalCost > config.getMaxFoodCostPerCitizen()) {
            quantity = (int) (config.getMaxFoodCostPerCitizen() / cheapestFood.buyPrice());
            if (quantity <= 0) {
                return;
            }
            totalCost = cheapestFood.buyPriceForQuantity(quantity);
        }

        if (totalCost > cityBalance) {
            quantity = (int) (cityBalance / cheapestFood.buyPrice());
            if (quantity <= 0) {
                return;
            }
            totalCost = cheapestFood.buyPriceForQuantity(quantity);
        }

        net.minecraft.server.level.ServerPlayer mayorPlayer = null;
        Optional<UUID> ownerId = SimuKraftCompat.getCityOwnerId(level, citizen.cityId());
        if (ownerId.isPresent()) {
            mayorPlayer = level.getServer().getPlayerList().getPlayer(ownerId.get());
        }

        if (mayorPlayer == null) {
            for (net.minecraft.server.level.ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                mayorPlayer = player;
                break;
            }
        }

        SimUKraftExtra.LOGGER.info("尝试扣除城市资金: {}, mayorPlayer: {}", totalCost, mayorPlayer != null ? mayorPlayer.getName().getString() : "null");
        boolean success = SimuKraftCompat.withdrawCityFunds(level, citizen.cityId(), mayorPlayer, totalCost, "市民自动进食");
        if (!success) {
            SimUKraftExtra.LOGGER.info("扣除城市资金失败");
            return;
        }
        SimUKraftExtra.LOGGER.info("扣除城市资金成功");

        ItemStack foodStack = cheapestFood.createStack(quantity);
        eatFood(level, citizenEntity, foodStack);

        String message = "[市民自动进食] " + citizen.name() + " 在商店购买了 " + quantity + " 个" + getItemDisplayName(cheapestFood) + "，城市支出 " + String.format("%.2f", totalCost) + " 金币";
        SimUKraftExtra.LOGGER.info(message);

        broadcastToAllPlayers(level, message);
    }

    private static ShopItem findCheapestFood(List<ShopItem> shopItems, List<String> foodItemKeys) {
        ShopItem cheapest = null;
        double cheapestPrice = Double.MAX_VALUE;

        for (ShopItem item : shopItems) {
            if (item.buyPrice() <= 0) {
                continue;
            }
            if (!foodItemKeys.contains(item.itemKey())) {
                continue;
            }
            if (item.buyPrice() < cheapestPrice) {
                cheapestPrice = item.buyPrice();
                cheapest = item;
            }
        }

        return cheapest;
    }

    private static ShopItem findCheapestFoodFromAll(List<ShopItem> shopItems) {
        ShopItem cheapest = null;
        double cheapestPrice = Double.MAX_VALUE;

        for (ShopItem item : shopItems) {
            if (item.buyPrice() <= 0) {
                continue;
            }
            ItemStack stack = item.createStack(1);
            if (stack.getFoodProperties(null) != null) {
                if (item.buyPrice() < cheapestPrice) {
                    cheapestPrice = item.buyPrice();
                    cheapest = item;
                }
            }
        }

        return cheapest;
    }

    private static int calculateNeededQuantity(double hungerNeeded, ShopItem foodItem) {
        if (hungerNeeded <= 0) {
            return 0;
        }

        ItemStack stack = foodItem.createStack(1);
        FoodProperties foodProperties = stack.getFoodProperties(null);
        if (foodProperties == null) {
            return 1;
        }

        int nutrition = foodProperties.nutrition();
        if (nutrition <= 0) {
            return 1;
        }

        int quantity = (int) Math.ceil(hungerNeeded / nutrition);
        return Math.max(1, quantity);
    }

    private static void eatFood(ServerLevel level, Mob citizenEntity, ItemStack foodStack) {
        try {
            FoodProperties foodProperties = foodStack.getFoodProperties(citizenEntity);
            
            if (foodProperties == null) {
                return;
            }

            double hungerRecovered = foodProperties.nutrition() * foodStack.getCount();
            double currentHunger = SimuKraftCompat.getHungerValue(citizenEntity);
            double newHunger = Math.min(currentHunger + hungerRecovered, 20.0);

            SimuKraftCompat.setHungerAndSync(level, citizenEntity, newHunger);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("Failed to eat food: {}", e.getMessage());
        }
    }

    private static String getItemDisplayName(ShopItem shopItem) {
        ItemStack stack = shopItem.createStack(1);
        return stack.getDisplayName().getString();
    }

    private static void broadcastToAllPlayers(ServerLevel level, String message) {
        level.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.literal(message),
                false
        );
    }
}