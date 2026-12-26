package wfg.ltv_econ.ui.factionTab;

import static wfg.ltv_econ.constant.Sprites.CHECKLIST;
import static wfg.ltv_econ.constant.Sprites.STOPWATCH;
import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;
import static wfg.native_ui.util.UIConstants.*;

import java.util.List;

import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.fleet.ShipProductionManager;
import wfg.ltv_econ.economy.fleet.ShipProductionOrder;
import wfg.ltv_econ.serializable.StaticData;
import wfg.ltv_econ.ui.factionTab.dialog.DiscardAllDialog;
import wfg.ltv_econ.ui.factionTab.dialog.FactionSelectionDialog;
import wfg.ltv_econ.ui.fleet.ShipProductionWidget;
import wfg.ltv_econ.ui.reusable.WidgetSelectionState;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.component.InteractionComp;
import wfg.native_ui.ui.component.NativeComponents;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.core.UIElementFlags.HasInteraction;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.widget.DockButton;
import wfg.native_ui.ui.widget.Button.CutStyle;
import wfg.native_ui.ui.table.GridTable;
import wfg.native_ui.ui.visual.IconValuePairTp;
import wfg.native_ui.util.NativeUiUtils;
import wfg.native_ui.util.NativeUiUtils.AnchorType;

public final class ActiveQueuePanel extends UIContainer implements UIBuildableAPI, HasInteraction {
    private static final SpriteAPI PRODUCTION = settings.getSprite("income_report", "production");
    private static final int HEADER_HEIGHT = 50;

    private final InteractionComp<ActiveQueuePanel> interaction = comp().get(NativeComponents.INTERACTION); 

    private ActiveQueueGrid grid;

    public ActiveQueuePanel(int w, int h) {
        super(w, h);

        interaction.onClicked = (panel, isLeftClick) -> {
            if (grid != null) grid.clearSelection();
        };

        buildUI();
    }

    @Override
    public void buildUI() {
        clearChildren();

        final boolean hasColony = EconomyEngine.instance().getMarketPopulationData().size() > 0;
        if (!DebugFlags.COLONY_DEBUG && !hasColony) {
            final LabelAPI lbl = settings.createLabel(str("uiNoStaticAssets"), Fonts.DEFAULT_SMALL);
            lbl.setColor(gray);
            add(lbl).inMid();
            return;
        }

        final int prodLines = StaticData.inv.getAssemblyLines();
        final int titleW = 220;
        final int entryW = 100;
        final int entryH = 32;

        final List<ShipProductionOrder> orders = StaticData.inv.getActiveProductionQueue();
        final int totalTime = orders.stream().mapToInt(o -> o.daysRemaining).sum();
        final int estimatedTime = prodLines < 1 ? 0 : totalTime / prodLines;

        final Button clearAllBtn = new Button(120, entryH, str("uiBtnTitleClearAll"), null, (btn) -> {
            new DiscardAllDialog(this).show(0.3f, 0.3f);
        });
        clearAllBtn.setCutStyle(CutStyle.ALL);
        clearAllBtn.setEnabled(orders.size() > 0);
        add(clearAllBtn).inTR(BUTTON_W, hpad);

        final LabelAPI title = settings.createLabel(str("uiTitleAssemblyLine"), Fonts.INSIGNIA_VERY_LARGE);
        add(title).inTL(hpad, hpad).setSize(titleW, entryH);
        title.setAlignment(Alignment.LMID);

        final IconValuePairTp ordersPair = new IconValuePairTp(entryW, entryH, CHECKLIST, orders.size(), true, null);
        final IconValuePairTp timePair = new IconValuePairTp(entryW, entryH, STOPWATCH, estimatedTime, true, null);
        final IconValuePairTp prodPair = new IconValuePairTp(entryW, entryH, PRODUCTION, prodLines, true, null);

        add(ordersPair).inTL(hpad + titleW, hpad);
        add(timePair).inTL(hpad + titleW + entryW, hpad);
        add(prodPair).inTL(hpad + titleW + entryW*2, hpad);

        ordersPair.tooltip.builder = (tp, expanded) -> {
            tp.addTitle(str("uiTitleActiveOrders"), base);
            tp.addPara(str("uiTpTxtActiveOrders"), pad);
        };
        timePair.tooltip.builder = (tp, expanded) -> {
            tp.addTitle(str("uiTitleHullsTotalBuildTime"), base);
            tp.addPara(str("uiTpTxtHullsTotalBuildTime"), pad, highlight, String.valueOf(StaticData.inv.getAssemblyLines()));
        };
        prodPair.tooltip.builder = (tp, expanded) -> {
            tp.addTitle(str("uiTitleAssemblyLine"), base);
            tp.addPara(str("uiTpTxtHullsAssemblyLines"), pad, highlight, String.valueOf(StaticData.inv.getAssemblyLines()));
        };

        ordersPair.tooltip.positioner = (tp, exp) -> NativeUiUtils.anchorPanel(tp, ordersPair, AnchorType.RightTop, hpad);
        timePair.tooltip.positioner = (tp, exp) -> NativeUiUtils.anchorPanel(tp, timePair, AnchorType.RightTop, hpad);
        prodPair.tooltip.positioner = (tp, exp) -> NativeUiUtils.anchorPanel(tp, prodPair, AnchorType.RightTop, hpad);

        if (DebugFlags.COLONY_DEBUG) {
            final DockButton<FactionSelectionDialog> factionSelection = new DockButton<>(
                120, 28, str("uiBtnTitlePickFaction"), null, () -> new FactionSelectionDialog(this)
            );
            factionSelection.setCutStyle(CutStyle.ALL);
            add(factionSelection).inTR(hpad, hpad);
        }

        grid = new ActiveQueueGrid((int) getWidth(), (int) (getHeight() - HEADER_HEIGHT));
        add(grid).inTL(0, HEADER_HEIGHT);
    }

    private class ActiveQueueGrid extends GridTable<ShipProductionOrder, ShipProductionWidget> {
        public ActiveQueueGrid(int width, int height) {
            super(width, height, ShipProductionWidget.WIDTH, ShipProductionWidget.HEIGHT, opad*2, opad*2);
            mJustifyGrid = false;
            mIsSelectionEnabled = true;
            mIsHighlightingEnabled = true;
            buildUI();
        }

        protected List<ShipProductionOrder> getDataList() {
            List<ShipProductionOrder> orders = StaticData.inv.getActiveProductionQueue();
            if (orders.size() > EconConfig.MAX_VISIBLE_PLANNED_ORDERS) {
                orders = orders.subList(0, EconConfig.MAX_VISIBLE_PLANNED_ORDERS);
            }
            return orders;
        }

        protected ShipProductionWidget createWidget(ShipProductionOrder item, int index) {
            return new ShipProductionWidget(item, index);
        }

        @Override
        protected void onWidgetClicked(ShipProductionWidget source, boolean isLeft, boolean isKeyboard) {
            if (!isLeft) return;
            switch (source.selectionState) {
            case NONE:
                if (NativeUiUtils.isShiftDown()) {
                    StaticData.inv.removeActiveOrder(source.index);
                    ActiveQueuePanel.this.buildUI();
                    break;
                }
                source.selectionState = WidgetSelectionState.REMOVE;
                source.buildUI();
                mSelectedWidget = source;
                for (ShipProductionWidget widget : mWidgets) {
                    if (widget == source) continue;

                    widget.selectionState = WidgetSelectionState.SWAP;
                    widget.buildUI();
                }
                break;

            case REMOVE:
                ShipProductionManager.addScrapsToCapital(StaticData.inv, 1, source.spec);
                StaticData.inv.removeActiveOrder(source.index);
                ActiveQueuePanel.this.buildUI();
                break;

            case SWAP:
                StaticData.inv.swapActiveOrders(source.index, mSelectedWidget.index);
                NativeUiUtils.swapPositions(source, mSelectedWidget);

                source.buildUI();
                mSelectedWidget.buildUI();

                clearSelection();
                break;
            }
        }

        protected String getEmptyMessage() {
            return str("uiAssemblyLinesEmptyTxt");
        }

        public final void clearSelection() {
            for (ShipProductionWidget w : mWidgets) {
                w.selectionState = WidgetSelectionState.NONE;
                w.buildUI();
            }
            mSelectedWidget = null;
        }
    }
}