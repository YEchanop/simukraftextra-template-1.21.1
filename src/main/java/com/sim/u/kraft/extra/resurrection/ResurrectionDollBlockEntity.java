package com.sim.u.kraft.extra.resurrection;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public final class ResurrectionDollBlockEntity extends BlockEntity {
    private UUID citizenUuid;
    private String citizenName = "";
    private int citizenAge;
    private String citizenGender = "male";
    private String citizenSkinPath = "";
    private UUID citizenCityId;
    private CompoundTag savedData;

    public ResurrectionDollBlockEntity(BlockPos pos, BlockState state) {
        super(SimUKraftExtra.RESURRECTION_DOLL_BLOCK_ENTITY.get(), pos, state);
    }

    public void setCitizenInfo(UUID uuid, String name, int age, String gender, String skinPath, UUID cityId) {
        this.citizenUuid = uuid;
        this.citizenName = name != null ? name : "";
        this.citizenAge = Math.max(0, age);
        this.citizenGender = "female".equalsIgnoreCase(gender) ? "female" : "male";
        this.citizenSkinPath = skinPath != null ? skinPath : "";
        this.citizenCityId = cityId;
        setChanged();
    }

    public UUID citizenUuid() { return citizenUuid; }
    public String citizenName() { return citizenName; }
    public int citizenAge() { return citizenAge; }
    public String citizenGender() { return citizenGender; }
    public String citizenSkinPath() { return citizenSkinPath; }
    public UUID citizenCityId() { return citizenCityId; }
    public CompoundTag savedData() { return savedData; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (citizenUuid != null) {
            tag.putUUID("CitizenUuid", citizenUuid);
        }
        tag.putString("CitizenName", citizenName);
        tag.putInt("CitizenAge", citizenAge);
        tag.putString("CitizenGender", citizenGender);
        tag.putString("CitizenSkinPath", citizenSkinPath);
        if (citizenCityId != null) {
            tag.putUUID("CitizenCityId", citizenCityId);
        }
        if (savedData != null) {
            tag.put("SavedData", savedData);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        citizenUuid = tag.hasUUID("CitizenUuid") ? tag.getUUID("CitizenUuid") : null;
        citizenName = tag.getString("CitizenName");
        citizenAge = tag.getInt("CitizenAge");
        citizenGender = tag.getString("CitizenGender");
        citizenSkinPath = tag.getString("CitizenSkinPath");
        citizenCityId = tag.hasUUID("CitizenCityId") ? tag.getUUID("CitizenCityId") : null;
        savedData = tag.contains("SavedData") ? tag.getCompound("SavedData") : null;
    }

    public CompoundTag toStackTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (citizenUuid != null) {
            tag.putUUID("CitizenUuid", citizenUuid);
        }
        tag.putString("CitizenName", citizenName);
        tag.putInt("CitizenAge", citizenAge);
        tag.putString("CitizenGender", citizenGender);
        tag.putString("CitizenSkinPath", citizenSkinPath);
        if (citizenCityId != null) {
            tag.putUUID("CitizenCityId", citizenCityId);
        }
        if (savedData != null) {
            tag.put("SavedData", savedData);
        }
        return tag;
    }

    public void fromStackTag(CompoundTag tag) {
        citizenUuid = tag.hasUUID("CitizenUuid") ? tag.getUUID("CitizenUuid") : null;
        citizenName = tag.getString("CitizenName");
        citizenAge = tag.getInt("CitizenAge");
        citizenGender = tag.getString("CitizenGender");
        citizenSkinPath = tag.getString("CitizenSkinPath");
        citizenCityId = tag.hasUUID("CitizenCityId") ? tag.getUUID("CitizenCityId") : null;
        savedData = tag.copy();
        setChanged();
    }
}
