package wfg.ltv_econ.economy.fleet;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;

import java.awt.Color;
import java.io.Serializable;
import java.util.ArrayList;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.econ.EconomyAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.combat.StatBonus;
import com.fs.starfarer.api.util.Misc;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.constant.UIColors;
import wfg.ltv_econ.economy.commodity.TradeCom;
import wfg.native_ui.util.ArrayMap;

public class TradeMission implements Serializable {
    public final long uniqueID = Misc.genRandomSeed();
    public final ArrayMap<String, Integer> allocatedShips = new ArrayMap<>(8);
    public final ArrayList<TradeCom> cargo = new ArrayList<>();
    public final StatBonus credits = new StatBonus();
    public final boolean inFaction;
    public final float dist;
    public final String srcID;
    public final String destID;

    public transient MarketAPI src;
    public transient MarketAPI dest;

    public final float transferDur;
    public final float travelDur;
    public final int totalDur;
    
    public float cargoAmount = 0f;
    public float crewAmount = 0f;
    public float fuelAmount = 0f;
    public float combatPowerTarget = 0f;
    public float fuelCost = 0f; // operation cost in units
    public float spawnedFleetCargoCapRatio = 1f;
    public float spawnedFleetFuelCapRatio = 1f;
    public float spawnedFleetCrewCapRatio = 1f;

    public boolean usedFactionFleet = false;
    public boolean usedFuelFromStockpiles = false;
    public boolean spawnedFleetFinishedJob = true;
    public boolean smuggling = false;

    public int startOffset = -1;
    public int durRemaining;
    public MissionStatus status = MissionStatus.SCHEDULED;

    public TradeMission(MarketAPI source, MarketAPI dest, boolean inFaction) {
        this.srcID = source.getId();
        this.destID = dest.getId();
        this.src = source;
        this.dest = dest;
        this.inFaction = inFaction;

        final float minSize = Math.min(source.getSize(), dest.getSize());
        dist = Misc.getDistanceLY(source.getLocationInHyperspace(), dest.getLocationInHyperspace());
        travelDur = dist / EconConfig.TRAVEL_SPEED_LY_DAY;
        transferDur = minSize * (0.5f + (float) Math.random() * 0.25f);
        totalDur = (int) Math.ceil(travelDur + transferDur * 2);
        
        durRemaining = totalDur;
    }

    private final Object readResolve() {
        final EconomyAPI econ = Global.getSector().getEconomy();

        src = econ.getMarket(srcID);
        dest = econ.getMarket(destID);

        if (src == null || dest == null) {
            status = MissionStatus.CANCELLED;
        }

        return this;
    }

    public final float getTotalAmount() {
        return cargoAmount + fuelAmount + crewAmount;
    }

    public final void setSpawnedFleetCapRatios(final CargoAPI cargo) {
        spawnedFleetCargoCapRatio = spawnedCapRatio(Math.max(0f, cargo.getMaxCapacity()), cargoAmount);
        spawnedFleetFuelCapRatio = spawnedCapRatio(Math.max(0f, cargo.getMaxFuel()), fuelAmount);
        spawnedFleetCrewCapRatio = spawnedCapRatio(Math.max(0f, cargo.getFreeCrewSpace()), crewAmount);
    }

    private static final float spawnedCapRatio(final float cargoCapacity, final float cargoAmount) {
        if (cargoAmount <= 0f) return 1f;
        if (cargoCapacity <= 0f) return 0f;
        return Math.min(1f, cargoCapacity / cargoAmount);
    }

    /** Order matters for the ordinal */
    public enum MissionStatus {
        SCHEDULED(str("tradeMissionStatusScheduled")),
        IN_SRC_ORBIT_LOADING(str("tradeMissionStatusLoading")),
        IN_TRANSIT(str("tradeMissionStatusTransit")),
        IN_DST_ORBIT_UNLOADING(str("tradeMissionStatusUnloading")),
        DELIVERED(str("tradeMissionStatusDelivered")),
        CANCELLED(str("tradeMissionStatusCancelled")),
        LOST(str("tradeMissionStatusLost"));
        
        private final String displayText;
        
        MissionStatus(String displayText) {
            this.displayText = displayText;
        }
        
        public String getDisplayText() {
            return displayText;
        }
        
        public Color getDisplayColor() {
            switch (this) {
                case SCHEDULED: return UIColors.BAR_STORED;
                case IN_TRANSIT: return UIColors.CARGO_COLOR;
                case DELIVERED: return UIColors.BAR_EXPORT;
                case CANCELLED: return UIColors.BAR_GLOBAL_IMPORT;
                case LOST: return UIColors.FLOW_SHORTFALL;
                default: return UIColors.BAR_INFAC_IMPORT;
            }
        }
        
        public final boolean isActive() {
            return this != DELIVERED && this != CANCELLED && this != LOST;
        }
        
        public final boolean isTerminal() {
            return this == DELIVERED || this == CANCELLED || this == LOST;
        }
    }
}