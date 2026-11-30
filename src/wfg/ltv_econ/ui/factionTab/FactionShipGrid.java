package wfg.ltv_econ.ui.factionTab;

import static wfg.native_ui.util.UIConstants.*;

import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI.ShipTypeHints;
import com.fs.starfarer.api.impl.campaign.DebugFlags;

import wfg.ltv_econ.constant.strings.LocalizedStrings;
import wfg.ltv_econ.economy.fleet.InventoryShip;
import wfg.ltv_econ.serializable.StaticData;
import wfg.ltv_econ.ui.fleet.InventoryShipWidget;
import wfg.ltv_econ.ui.fleet.ShipFilters;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.table.GridTable;
import wfg.native_ui.util.NativeUiUtils;
import wfg.native_ui.util.NativeUiUtils.AnchorType;

public final class FactionShipGrid extends GridTable<InventoryShip, InventoryShipWidget> {
    
    private final UIBuildableAPI mNavbar;

    public FactionShipGrid(int w, int h, UIBuildableAPI navbar) {
        super(w, h, InventoryShipWidget.WIDTH, InventoryShipWidget.HEIGHT, opad*2, opad*2);
        mNavbar = navbar;
        mJustifyGrid = true;
        mIsHighlightingEnabled = true;
        
        buildUI();
    }

    @Override
    public void buildUI() {
        super.buildUI();
        if (mScrollContainer != null) mScrollContainer.setMaxShadowHeight(5f);
    }

    protected final List<InventoryShip> getDataList() {
        final List<InventoryShip> list = new ArrayList<>(StaticData.inv.getShips().values());
        if (!DebugFlags.COLONY_DEBUG) {
            list.removeIf(d -> d.getOwned() < 1);
        }
        list.removeIf(FactionShipGrid::shouldFilterOut);
        list.sort(FactionShipGrid::compareShips);

        return list;
    }

    protected InventoryShipWidget createWidget(InventoryShip item, int index) {
        final InventoryShipWidget widget = new InventoryShipWidget(item, mNavbar);

        final int col = index % computeColCount();
        widget.tooltip.positioner = (tp, exp) -> {
            NativeUiUtils.anchorPanel(tp, widget, (col >= 2 ?
                AnchorType.LeftTop : AnchorType.RightTop), opad
            );
        };

        return widget;
    }

    protected void onWidgetClicked(InventoryShipWidget source, boolean isLeft, boolean isKeyboard) {}

    protected String getEmptyMessage() {
        return LocalizedStrings.str("uiNoMatchTxt");
    }

    private static final boolean shouldFilterOut(InventoryShip data) {
        if (!ShipFilters.showCivilian && data.spec.getHints().contains(ShipTypeHints.CIVILIAN)) return true;
        if (!ShipFilters.showCombat && !data.spec.getHints().contains(ShipTypeHints.CIVILIAN)) return true;
        if (ShipFilters.showOnlyIdle && data.getIdle() < 1) return true;

        final HullSize size = data.spec.getHullSize();
        if (!ShipFilters.showFrigates && size == HullSize.FRIGATE) return true;
        if (!ShipFilters.showDestroyers && size == HullSize.DESTROYER) return true;
        if (!ShipFilters.showCruisers && size == HullSize.CRUISER) return true;
        if (!ShipFilters.showCapitals && size == HullSize.CAPITAL_SHIP) return true;

        final String query = ShipFilters.searchQuery.trim().toLowerCase();
        if (!query.isEmpty()) {
            final String name = data.spec.getHullName().toLowerCase();
            final String id = data.hullID.toLowerCase();
            if (!name.contains(query) && !id.contains(query)) return true;
        }

        return false;
    }

    private static final int compareShips(InventoryShip a, InventoryShip b) {
        return switch (ShipFilters.sortMode) {
            case NAME -> a.spec.getHullName().compareToIgnoreCase(b.spec.getHullName());
            case CARGO -> Float.compare(b.spec.getCargo(), a.spec.getCargo());
            case FUEL -> Float.compare(b.spec.getFuel(), a.spec.getFuel());
            case CREW -> Integer.compare(b.getCrewCapacityPerShip(), a.getCrewCapacityPerShip());
            case COMBAT -> Float.compare(b.getCombatPower(), a.getCombatPower());
            case COUNT -> Integer.compare(b.getOwned(), a.getOwned());
        };
    }
}