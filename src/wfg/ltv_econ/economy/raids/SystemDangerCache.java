package wfg.ltv_econ.economy.raids;

import java.util.concurrent.ConcurrentHashMap;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.command.WarSimScript;
import com.fs.starfarer.api.impl.campaign.command.WarSimScript.LocationDanger;

import wfg.ltv_econ.serializable.LtvEconSaveData;

public final class SystemDangerCache implements EveryFrameScript {
    private static final String KEY = "::";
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
        final int day = Global.getSector().getClock().getDay();
        if (mDayTracker == day) return;

        mDayTracker = day;

        for (final FactionAPI faction : Global.getSector().getAllFactions()) {
            for (final StarSystemAPI sys : Global.getSector().getStarSystems()) {
                try {
                    mCache.put(key(faction.getId(), sys), WarSimScript.getDangerFor(faction.getId(), sys));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override public boolean isDone() { return false; }
    @Override public boolean runWhilePaused() { return false; }
}