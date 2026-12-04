package com.mcvm.mcvm.block;

import com.mcvm.mcvm.item.PcPartItem;
import com.mcvm.mcvm.menu.PcCaseMenu;
import com.mcvm.mcvm.registry.McvmBlockEntities;
import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.vm.VmBackendType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class PcCaseBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_CPU = 0;
    public static final int SLOT_RAM = 1;
    public static final int SLOT_GPU = 2;
    public static final int SLOT_HDD = 3;
    public static final int SLOT_ISO = 4;
    public static final int TOTAL_SLOTS = 5;

    private String vmId = "";
    private VmBackendType backendType = VmBackendType.VIRTUALBOX;
    private String selectedIso = "";
    @Nullable
    private UUID ownerUuid;
    private String ownerName = "";
    private ScreenPermission permission = ScreenPermission.OWNER_ONLY;
    private String trustedFriends = "";
    private boolean audioEnabled = true;
    private String networkMode = "NAT";
    private String importedVmRef = "";
    private String guestOsPreset = "WINDOWS_7";
    private boolean accel3d = true;
    private String customName = "";

    private final ItemStackHandler inventory = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncToClient();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (!(stack.getItem() instanceof PcPartItem part)) {
                return false;
            }
            return switch (slot) {
                case SLOT_CPU -> part.getPartType() == PcPartItem.PartType.CPU;
                case SLOT_RAM -> part.getPartType() == PcPartItem.PartType.RAM;
                case SLOT_GPU -> part.getPartType() == PcPartItem.PartType.GPU;
                case SLOT_HDD -> part.getPartType() == PcPartItem.PartType.HARD_DRIVE;
                case SLOT_ISO -> part.getPartType() == PcPartItem.PartType.ISO_DISC;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    public PcCaseBlockEntity(BlockPos pos, BlockState state) {
        super(McvmBlockEntities.PC_CASE.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public String getOrCreateVmId() {
        if (vmId == null || vmId.isBlank()) {
            vmId = UUID.randomUUID().toString().substring(0, 8);
            setChanged();
        }
        return vmId;
    }

    public VmBackendType getBackendType() {
        return backendType;
    }

    public void setBackendType(VmBackendType backendType) {
        this.backendType = backendType;
        setChanged();
        syncToClient();
    }

    public String getSelectedIso() {
        ItemStack isoStack = inventory.getStackInSlot(SLOT_ISO);
        if (!isoStack.isEmpty()) {
            String itemIso = isoStack.get(McvmDataComponents.ISO_NAME.get());
            if (itemIso != null && !itemIso.isBlank()) {
                return itemIso;
            }
        }
        return selectedIso != null ? selectedIso : "";
    }

    public void setSelectedIso(String selectedIso) {
        this.selectedIso = selectedIso != null ? selectedIso : "";
        setChanged();
        syncToClient();
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName != null ? ownerName : "";
    }

    public void setOwner(UUID uuid, String name) {
        this.ownerUuid = uuid;
        this.ownerName = name != null ? name : "";
        setChanged();
        syncToClient();
    }

    public ScreenPermission getPermission() {
        return permission;
    }

    public void setPermission(ScreenPermission permission) {
        this.permission = permission != null ? permission : ScreenPermission.OWNER_ONLY;
        setChanged();
        syncToClient();
    }

    public String getTrustedFriends() {
        return trustedFriends != null ? trustedFriends : "";
    }

    public void setTrustedFriends(String trustedFriends) {
        this.trustedFriends = trustedFriends != null ? trustedFriends : "";
        setChanged();
        syncToClient();
    }

    public boolean isAudioEnabled() {
        return audioEnabled;
    }

    public void setAudioEnabled(boolean audioEnabled) {
        this.audioEnabled = audioEnabled;
        setChanged();
        syncToClient();
    }

    public String getNetworkMode() {
        return networkMode != null ? networkMode : "NAT";
    }

    public void setNetworkMode(String networkMode) {
        this.networkMode = switch (networkMode != null ? networkMode.toUpperCase() : "NAT") {
            case "NAT", "BRIDGED", "NONE" -> networkMode.toUpperCase();
            default -> "NAT";
        };
        setChanged();
        syncToClient();
    }

    public String getImportedVmRef() {
        return importedVmRef != null ? importedVmRef : "";
    }

    public void setImportedVmRef(String importedVmRef) {
        this.importedVmRef = importedVmRef != null ? importedVmRef.trim() : "";
        setChanged();
        syncToClient();
    }

    public String getGuestOsPreset() {
        return guestOsPreset != null ? guestOsPreset : "WINDOWS_7";
    }

    public void setGuestOsPreset(String preset) {
        this.guestOsPreset = switch (preset != null ? preset.toUpperCase() : "WINDOWS_7") {
            case "WINDOWS_7", "WINDOWS_10", "LINUX", "OTHER" -> preset.toUpperCase();
            default -> "WINDOWS_7";
        };
        setChanged();
        syncToClient();
    }

    public boolean isAccel3d() {
        return accel3d;
    }

    public void setAccel3d(boolean accel3d) {
        this.accel3d = accel3d;
        setChanged();
        syncToClient();
    }

    public String getCustomName() {
        return customName != null ? customName : "";
    }

    public void setCustomName(String customName) {
        this.customName = customName != null ? customName.trim() : "";
        if (this.customName.length() > 32) {
            this.customName = this.customName.substring(0, 32);
        }
        setChanged();
        syncToClient();
    }

    public boolean canInteract(Player player) {
        if (player == null) {
            return false;
        }
        if (ownerUuid == null || player.getUUID().equals(ownerUuid) || player.hasPermissions(2)) {
            return true;
        }
        return switch (permission) {
            case OWNER_ONLY -> false;
            case EVERYONE -> true;
            case TRUSTED_FRIENDS -> {
                String playerName = player.getGameProfile().getName();
                String playerId = player.getUUID().toString();
                for (String token : getTrustedFriends().split(",")) {
                    String t = token.trim();
                    if (!t.isEmpty() && (t.equalsIgnoreCase(playerName) || t.equalsIgnoreCase(playerId))) {
                        yield true;
                    }
                }
                yield false;
            }
        };
    }

    public boolean hasMinimumHardware() {
        if (!getImportedVmRef().isBlank()) {
            return true;
        }
        return !inventory.getStackInSlot(SLOT_CPU).isEmpty()
                && !inventory.getStackInSlot(SLOT_RAM).isEmpty();
    }

    public void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putString("VmId", getOrCreateVmId());
        tag.putString("Backend", backendType.name());
        tag.putString("SelectedIso", selectedIso != null ? selectedIso : "");
        if (ownerUuid != null) {
            tag.putUUID("OwnerUuid", ownerUuid);
        }
        tag.putString("OwnerName", ownerName != null ? ownerName : "");
        tag.putString("Permission", permission.name());
        tag.putString("TrustedFriends", trustedFriends != null ? trustedFriends : "");
        tag.putBoolean("AudioEnabled", audioEnabled);
        tag.putString("NetworkMode", getNetworkMode());
        tag.putString("ImportedVmRef", getImportedVmRef());
        tag.putString("GuestOsPreset", getGuestOsPreset());
        tag.putBoolean("Accel3d", accel3d);
        tag.putString("CustomName", getCustomName());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        if (tag.contains("VmId")) {
            vmId = tag.getString("VmId");
        }
        if (tag.contains("Backend")) {
            try {
                backendType = VmBackendType.valueOf(tag.getString("Backend"));
            } catch (IllegalArgumentException ignored) {
                backendType = VmBackendType.VIRTUALBOX;
            }
        }
        if (tag.contains("SelectedIso")) {
            selectedIso = tag.getString("SelectedIso");
        }
        if (tag.hasUUID("OwnerUuid")) {
            ownerUuid = tag.getUUID("OwnerUuid");
        }
        if (tag.contains("OwnerName")) {
            ownerName = tag.getString("OwnerName");
        }
        if (tag.contains("Permission")) {
            try {
                permission = ScreenPermission.valueOf(tag.getString("Permission"));
            } catch (IllegalArgumentException ignored) {
                permission = ScreenPermission.OWNER_ONLY;
            }
        }
        if (tag.contains("TrustedFriends")) {
            trustedFriends = tag.getString("TrustedFriends");
        }
        if (tag.contains("AudioEnabled")) {
            audioEnabled = tag.getBoolean("AudioEnabled");
        }
        if (tag.contains("NetworkMode")) {
            networkMode = tag.getString("NetworkMode");
        }
        if (tag.contains("ImportedVmRef")) {
            importedVmRef = tag.getString("ImportedVmRef");
        }
        if (tag.contains("GuestOsPreset")) {
            guestOsPreset = tag.getString("GuestOsPreset");
        }
        if (tag.contains("Accel3d")) {
            accel3d = tag.getBoolean("Accel3d");
        }
        if (tag.contains("CustomName")) {
            customName = tag.getString("CustomName");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.mcvm.pc_case");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new PcCaseMenu(containerId, playerInventory, this);
    }
}
