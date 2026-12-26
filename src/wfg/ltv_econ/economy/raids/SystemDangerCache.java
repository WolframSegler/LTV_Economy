package wfg.ltv_econ.economy.raids;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.command.WarSimScript;
import com.fs.starfarer.api.impl.campaign.command.WarSimScript.LocationDanger;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.util.Misc;

import wfg.ltv_econ.economy.commodity.CommodityDomain;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.engine.EconomyInfo;
import wfg.ltv_econ.serializable.LtvEconSaveData;

public final class SystemDangerCache implements EveryFrameScript {
    private static final String KEY = "::";
    public static boolean sRunUnconditionally = false;

    private final ConcurrentHashMap<String, LocationDanger> mCache = new ConcurrentHashMap<>();
    protected int mDayTracker = -1;

    public static final SystemDangerCache instance() {
        return LtvEconSaveData.instance().systemDangerCache;
    }

    public static final LocationDanger get(String factionId, StarSystemAPI system) {
        if (system == null) return LocationDanger.NONE;
        return instance().mCache.getOrDefault(key(factionId, system), LocationDanger.NONE);
    }

    private static final String key(String factionId, StarSystemAPI sys) {
        return factionId + KEY + sys.getId();
    }

    @Override
    public void advance(float delta) {
        if (!sRunUnconditionally) {
            final EconomyEngine engine = EconomyEngine.instance();
            if (engine.getCyclesSinceTrade() < engine.getLastTradeCycle()) return;

            final int day = Global.getSector().getClock().getDay();
            if (mDayTracker == day) return;
            mDayTracker = day;
        }

        refresh();
    }

    private final void refresh() {
        final HashSet<String> factionIds = new HashSet<>(12);
        final HashSet<StarSystemAPI> marketSystems = new HashSet<>(64);
        final Map<StarSystemAPI, Set<String>> systemMarketFactions = new HashMap<>();

        for (final MarketAPI market : EconomyInfo.getMarketsCopy()) {
            if (CommodityDomain.canBeAnImporter(market) || CommodityDomain.canBeAnExporter(market)) {
                factionIds.add(market.getFactionId());
                marketSystems.add(market.getStarSystem());
            }
        }

        for (final StarSystemAPI sys : marketSystems) {
            final Set<String> mf = new HashSet<>();
            for (final MarketAPI m : Misc.getMarketsInLocation(sys)) {
                mf.add(m.getFactionId());
            }
            systemMarketFactions.put(sys, mf);
        }

        for (final String factionId : factionIds) {
            final boolean isPlayer = factionId.equals(Factions.PLAYER);

            for (final StarSystemAPI sys : marketSystems) {
                try {
                    if (!isPlayer) {
                        boolean hasHostile = false;
                        for (final String mf : systemMarketFactions.get(sys)) {
                            if (Global.getSector().getFaction(mf).isHostileTo(factionId)) {
                                hasHostile = true;
                                break;
                            }
                        }
                        if (!hasHostile) {
                            mCache.put(key(factionId, sys), LocationDanger.NONE);
                            continue;
                        }
                    }
                    mCache.put(key(factionId, sys), WarSimScript.getDangerFor(factionId, sys));
                } catch (Exception e) {
                    Global.getLogger(getClass()).warn(e);
                }
            }
        }
    }

    @Override public boolean isDone() { return false; }
    @Override public boolean runWhilePaused() { return false; }
}