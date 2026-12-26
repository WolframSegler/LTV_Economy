package wfg.ltv_econ.ui.marketInfo;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;
import static wfg.native_ui.util.UIConstants.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.lwjgl.input.Keyboard;

import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.Industry.IndustryTooltipMode;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.impl.campaign.econ.impl.ConstructionQueue.ConstructionQueueItem;
import com.fs.starfarer.api.impl.campaign.econ.impl.PopulationAndInfrastructure;
import com.fs.starfarer.api.impl.campaign.ids.Industries;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.loading.IndustrySpecAPI;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.IconGroupAPI;
import com.fs.starfarer.api.ui.IconRenderMode;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.ScrollPanelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.ui.UIPanelAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.campaign.ui.marketinfo.IndustryListPanel;

import rolflectionlib.util.RolfLectionUtil;
import wfg.ltv_econ.constant.Sprites;
import wfg.ltv_econ.constant.UIColors;
import wfg.ltv_econ.economy.commodity.CommodityCell;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.market.MarketTradeDisruptionData;
import wfg.ltv_econ.economy.registry.WorkerRegistry;
import wfg.ltv_econ.economy.registry.WorkerRegistry.IndustryWorkerData;
import wfg.ltv_econ.industry.IndustryIOs;
import wfg.ltv_econ.industry.IndustryTooltips;
import wfg.ltv_econ.util.UIUtils;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.internal.ui.core.UIEntity;
import wfg.native_ui.ui.ComponentFactory;
import wfg.native_ui.ui.component.GlowComp.GlowType;
import wfg.native_ui.ui.component.InteractionComp;
import wfg.native_ui.ui.component.NativeComponents;
import wfg.native_ui.ui.component.TooltipComp;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.core.UIContainerAPI;
import wfg.native_ui.ui.core.UIEntityAPI;
import wfg.native_ui.ui.dialog.DialogPanel;
import wfg.native_ui.ui.system.InteractionSystem;
import wfg.native_ui.ui.system.NativeSystems;
import wfg.native_ui.ui.system.TooltipSystem;
import wfg.native_ui.ui.util.IdentityMarker;
import wfg.native_ui.ui.visual.InteractiveSprite;
import wfg.native_ui.ui.visual.TextWrapper;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.widget.Button.CutStyle;
import wfg.native_ui.util.NativeUiUtils;
import wfg.native_ui.util.NativeUiUtils.AnchorType;
import wfg.native_ui.util.NumFormat;

public final class LtvIndustryListPanel extends UIContainer implements UIBuildableAPI {
	private static final Comparator<Industry> indComparator = Comparator.comparingInt(ind -> ind.getSpec().getOrder());
    private static final int WIDTH = 815;
    private static final int HEIGHT = 480;
    private static final int HEIGHT_RESERVED_BUTTONS = 70;
	private static final int BUTTON_SECTION_HEIGHT = 20;
    private static final int WIDGET_WIDTH = 190;
    private static final int WIDGET_TITLE_HEIGHT = 15 + pad;
    private static final int WIDGET_IMAGE_HEIGHT = 95;
    private static final int WIDGET_HEIGHT = WIDGET_TITLE_HEIGHT + WIDGET_IMAGE_HEIGHT;

    private static final Object sBuildBtnField = RolfLectionUtil.getFieldByName("build", IndustryListPanel.class);
    private static Object sWidgetConstr;
	private static LtvIndustryListPanel sInstance;
	
	private final MarketAPI mMarket;
    private final IndustryListPanel mOriginalIndustryList;

	public LtvIndustryListPanel(MarketAPI market, IndustryListPanel indPanel) {
		super(WIDTH, HEIGHT);

		mMarket = market;
        mOriginalIndustryList = indPanel;
        sInstance = this;

		buildUI();
   	}

	public static final void refreshPanel() {
		if (sInstance != null) sInstance.buildUI();
	}

	public void buildUI() {
		clearChildren();

		final ArrayList<Industry> industries = WorkerRegistry.getVisibleIndustries(mMarket);
        final List<ConstructionQueueItem> queuedIndustries = mMarket.getConstructionQueue().getItems();
		Collections.sort(industries, indComparator);
	
		final int columnAmount = 4;
        final int indAmount = industries.size();
        final int totalAmount = indAmount + queuedIndustries.size();

        final float containerW = getWidth() - ComponentFactory.SCROLL_PANEL_WIDTH_PAD;
        final UIContainerAPI gridContainer = new UIContainer(containerW, 0f);

        final ArrayList<UIPanelAPI> widgets = new ArrayList<>();
        final List<UIPanelAPI> originalWidgets = getWidgets(mOriginalIndustryList);

        int wrapperTpHeight = 0;

        for (int index = 0; index < totalAmount; index++) {
            final int i = index % columnAmount;
            final int j = index / columnAmount;

            final boolean queued = index >= indAmount;
            final IndustryTooltipMode mode = queued ? IndustryTooltipMode.QUEUED : IndustryTooltipMode.NORMAL;
            final int queueIndex = queued ? index - indAmount : -1;
            final Industry ind = queued ? mMarket.instantiateIndustry(queuedIndustries.get(queueIndex).id) : industries.get(index);

            final UIPanelAPI widget = createWidget(ind, queueIndex, mode);
            if (widget == null) return;

            final int x = i * (WIDGET_WIDTH + hpad*3) + pad;
            final int y = j * (WIDGET_HEIGHT + opad*2);
            wrapperTpHeight = y;

            gridContainer.add(widget).inTL(x, y);

            widgets.add(widget);
        }

        // So that processInputImpl of mOriginalIndustryList recognizes them
        mOriginalIndustryList.clearChildren();
        originalWidgets.clear();
        originalWidgets.addAll(widgets);

        gridContainer.setHeight(wrapperTpHeight + WIDGET_HEIGHT + hpad * 3);
        final ScrollPanelAPI listScroller = ComponentFactory.wrapWithScrollPanel(gridContainer, containerW, getHeight() - HEIGHT_RESERVED_BUTTONS);
        listScroller.setMaxShadowHeight(5f);
        add(listScroller).inTL(-pad, 0f);
		
		TextWrapper playerCreditLblPanel = null;
		TextWrapper colonyCreditLblPanel = null;
		TextWrapper maxIndLblPanel = null;

		{ // player creditLbl
		playerCreditLblPanel = new TextWrapper(200, 25) {

			@Override
			public void buildUI() {
				final LabelAPI creditLbl = UIUtils.createPlayerCreditsLabel(Fonts.INSIGNIA_LARGE, 25);
				creditLbl.setHighlightOnMouseover(true);

				setWidth(creditLbl.computeTextWidth(creditLbl.getText()));

				add(creditLbl).inBL(0f, 0f);

				tooltip.builder = (tp, exp) -> {
					tp.addPara(str("uiTpTxtPlayerCredits"), 0);
				};
				tooltip.positioner = (tp, exp) -> {
					NativeUiUtils.anchorPanel(tp, this, AnchorType.TopLeft, 0);
				};
			}
		};
        }

		{ // colony creditLbl
		colonyCreditLblPanel = new TextWrapper(200, 25) {

			@Override
			public void buildUI() {
				final LabelAPI creditLbl = UIUtils.createColonyCreditsLabel(
					Fonts.INSIGNIA_LARGE, 25, mMarket.getId()
				);
				creditLbl.setHighlightOnMouseover(true);

				setWidth(creditLbl.computeTextWidth(creditLbl.getText()));

				add(creditLbl).inBL(0, 0);

				tooltip.builder = (tp, exp) -> {
					tp.addPara(str("uiTpTxtColonyCredits"), 0);
				};
				tooltip.positioner = (tp, exp) -> {
					NativeUiUtils.anchorPanel(tp, this, AnchorType.TopLeft, 0);
				};
			}
		};
        }

		{ // maxIndLbl
		maxIndLblPanel = new TextWrapper(200, 25) {

			@Override
			public void buildUI() {
				final LabelAPI maxIndLbl = UIUtils.createMaxIndustriesLabel(Fonts.INSIGNIA_LARGE, 25, mMarket);
				maxIndLbl.setHighlightOnMouseover(true);

				setWidth(maxIndLbl.computeTextWidth(maxIndLbl.getText()));

				add(maxIndLbl).inBL(0, 0);

				tooltip.builder = (tp, exp) -> {
					tp.addPara(str("uiTpTxtIndustryMaxNum1"), 0f);

					tp.beginTable(
						mMarket.getFaction(), 20, new Object[]{str("uiTableSize"), 120, str("uiTableBaseIndustries"), 120}
					);

					for(int i = 3; i <= Misc.getMaxMarketSize(mMarket); i++) {
						tp.addRow(new Object[]{highlight, Integer.toString(i), highlight,
						Integer.toString(PopulationAndInfrastructure.getMaxIndustries(i))});
					}

					tp.addTable("", 0, 10);
					tp.addPara(str("uiTpTxtIndustryMaxNum2"), 20,
						highlight, Integer.toString(Misc.OVER_MAX_INDUSTRIES_PENALTY)
					);
					tp.addPara(str("uiPrefixIndustriesOn"), 10, mMarket.getFaction().getBaseUIColor(),
						mMarket.getName()
					);

					final List<Industry> industries = WorkerRegistry.getVisibleIndustries(mMarket);
					Collections.sort(industries, indComparator);

					final String indent = "    ";
					boolean anyIndustryAdded = false;
					int paraSpacing = hpad;

					for (Industry industry : industries) {
						if (industry.isIndustry()) {
							tp.addPara(indent + industry.getCurrentName(), paraSpacing);
							paraSpacing = pad;
							anyIndustryAdded = true;
						} else if (industry.isUpgrading()) {
							String upgradeId = industry.getSpec().getUpgrade();
							if (upgradeId != null) {
								Industry upgradedIndustry = mMarket.instantiateIndustry(upgradeId);
								if (upgradedIndustry.isIndustry()) {
									tp.addPara(indent +
										strf("uiTxtIndustryUpgradingTo", industry.getCurrentName(), upgradedIndustry.getCurrentName()), paraSpacing
									);
									paraSpacing = pad;
									anyIndustryAdded = true;
								}
							}
						}
					}

					for (ConstructionQueueItem item : mMarket.getConstructionQueue().getItems()) {
						final IndustrySpecAPI spec = settings.getIndustrySpec(item.id);
						if (spec.hasTag("industry")) {
							Industry ind = mMarket.instantiateIndustry(item.id);
							tp.addPara(indent + strf("uiTxtIndustryQueued", ind.getCurrentName()), paraSpacing);
							paraSpacing = pad;
							anyIndustryAdded = true;
						}
					}

					if (!anyIndustryAdded) {
						tp.addPara(indent + str("uiNone"), paraSpacing);
					}
				};
				tooltip.positioner = (tp, exp) -> {
					NativeUiUtils.anchorPanel(tp, this, AnchorType.TopLeft, 0);
				};
			}
		};
        }

		final int buildBtnWidth = 350;
		final Button buildButton = new Button(buildBtnWidth, 25,
			str("uiBtnTitleAddIndustry"), Fonts.ORBITRON_20AABOLD,
			(btn) -> mOriginalIndustryList.actionPerformed(null, getBuildButton(mOriginalIndustryList))
		);
		buildButton.setCutStyle(CutStyle.TL_BR);
		buildButton.setLabelColor(base);
		buildButton.setShortcutAndAppendToText(Keyboard.KEY_A);
		
		add(buildButton).inBL(0f, BUTTON_SECTION_HEIGHT);
		add(playerCreditLblPanel).inBL(buildBtnWidth + 40, BUTTON_SECTION_HEIGHT + 18);
		add(colonyCreditLblPanel).inBL(buildBtnWidth + 40, BUTTON_SECTION_HEIGHT - 18);
		add(maxIndLblPanel).inBR(40f, BUTTON_SECTION_HEIGHT);

		if (!mMarket.isPlayerOwned() && !DebugFlags.COLONY_DEBUG) {
			buildButton.setEnabled(false);
			playerCreditLblPanel.setOpacity(0f);
			colonyCreditLblPanel.setOpacity(0f);
			if (DebugFlags.HIDE_COLONY_CONTROLS) buildButton.setOpacity(0f);
		}

        // Used to detect when the list gets rebuilt
        IdentityMarker.attach(mOriginalIndustryList);
	}

    private final UIPanelAPI createWidget(Industry ind, int queueIndex, IndustryTooltipMode mode) {
        final Object widgetConstr = getWidgetConstr(mOriginalIndustryList);
        if (widgetConstr == null) return null;

        final UIPanelAPI widget = (UIPanelAPI) RolfLectionUtil.instantiateClass(
            getWidgetConstr(mOriginalIndustryList), mMarket, ind, mOriginalIndustryList, queueIndex
        );
        widget.getPosition().setSize(WIDGET_WIDTH, WIDGET_HEIGHT);

        // remove vanilla icons from the widget.
        for (UIComponentAPI child : widget.getChildrenCopy2()) {
            if (child instanceof IconGroupAPI icon && icon.isMediumSpacing()) widget.removeComponent(child);
        }

        final IndustryWorkerData data = WorkerRegistry.instance().getData(ind);
        if (data != null && data.getWorkersAssigned() > 0l) {
            final LabelAPI workerCountLabel = settings.createLabel("", Fonts.DEFAULT_SMALL);
            workerCountLabel.setColor(highlight);
            workerCountLabel.setHighlightColor(
                NativeUiUtils.adjustBrightness(workerCountLabel.getColor(), 1.33f)
            );

            workerCountLabel.setOpacity(0.9f);
            workerCountLabel.setText(NumFormat.engNotate(data.getWorkersAssigned()));
            workerCountLabel.autoSizeToWidth(WIDGET_WIDTH - pad*4);

            widget.addComponent(workerCountLabel).inTL(pad*2, WIDGET_TITLE_HEIGHT + pad*2);
        }

        final TooltipMakerAPI deficitIconTp = ComponentFactory.createTooltip(WIDGET_WIDTH, false);
        deficitIconTp.beginIconGroup();
        deficitIconTp.setIconSpacingMedium();

        final EconomyEngine engine = EconomyEngine.instance();
        if (ind.isFunctional() && !ind.isBuilding()) {
        for (String comID : IndustryIOs.getRealInputs(ind, false)) {
            final CommodityCell cell = engine.getComCell(comID, mMarket.getId());
            if (cell == null || cell.getStoredAvailabilityRatio() > 0.9f) continue;

            deficitIconTp.addIcons(cell.mSpec, 1, IconRenderMode.RED);
        }
        }
        deficitIconTp.addIconGroup(24f, 1, pad);
        deficitIconTp.getPrev().getPosition().inBL(pad + 2, pad);

        deficitIconTp.setHeightSoFar(WIDGET_IMAGE_HEIGHT);
        ComponentFactory.addTooltip(deficitIconTp, WIDGET_IMAGE_HEIGHT, false, widget).inBL(0f, 0f);

        if (ind.getSpec().hasTag(Industries.TAG_SPACEPORT) && MarketTradeDisruptionData.shouldSuspendTrade(mMarket)) {
            final boolean canInteract = mMarket.isPlayerOwned() || DebugFlags.COLONY_DEBUG;

            final InteractiveSprite tradeSuspensionIcon = new InteractiveSprite(WIDGET_TITLE_HEIGHT, WIDGET_TITLE_HEIGHT, Sprites.WARNING, UIColors.CARGO_COLOR, null);
            widget.addComponent(tradeSuspensionIcon).inTR(0f, 0f);
            tradeSuspensionIcon.glow.type = GlowType.ADDITIVE;
            tradeSuspensionIcon.audio.useDisabledSound = !canInteract;

            tradeSuspensionIcon.tooltip.builder = (tp, isExpanded) -> {
                final var tradeData = MarketTradeDisruptionData.get(mMarket);
                final String daysStr = Integer.toString(tradeData.getSuspendedDays());
                final String dayDays = UIUtils.getDayOrDays(tradeData.getSuspendedDays());
                tp.addPara(str("uiTpTxtTradeSuspensionIconInfo"), 0f, new Color[]{highlight, text_color}, daysStr, dayDays);

                if (canInteract) tp.addPara(str("uiTpTxtTradeSuspensionIconClick"), pad);
            };
            tradeSuspensionIcon.system().setIfNotPresent(NativeSystems.INTERACTION, InteractionSystem.get(), tradeSuspensionIcon);
            final InteractionComp<InteractiveSprite> suspensionComp = tradeSuspensionIcon.comp().get(NativeComponents.INTERACTION);
            suspensionComp.enabled = canInteract;
            suspensionComp.onClicked = (icon, isLeftClick) -> {
                new ClearSuspensionDialog().show(0.3f, 0.3f);
            };
        }

        final UIEntityAPI tooltipEntity = new UIEntity(WIDGET_WIDTH, WIDGET_HEIGHT);
        tooltipEntity.system().set(NativeSystems.TOOLTIP, TooltipSystem.get(), tooltipEntity);
        final TooltipComp tp = tooltipEntity.comp().get(NativeComponents.TOOLTIP);
        tp.width = ind.getTooltipWidth();
        tp.expandable = ind.isTooltipExpandable();
        tp.positioner = (tooltip, expanded) -> NativeUiUtils.anchorPanelWithBounds(tooltip, tooltipEntity, AnchorType.RightTop, opad + pad*2);
        tp.builder = (tooltip, expanded) -> {
            IndustryTooltips.createIndustryTooltip(mode, tooltip, expanded, ind);
        };
        tooltipEntity.attachTo(widget).inBL(0f, 0f);

        return widget;
    }

	@Override
	public final void processInputImpl(List<InputEventAPI> events) {
		super.processInputImpl(events);

        mOriginalIndustryList.processInput(events);
	}

    @Override
    public void advanceImpl(float delta) {
        super.advanceImpl(delta);

        if (!IdentityMarker.isPresent(mOriginalIndustryList)) {
            buildUI();
        }
    }

    @SuppressWarnings("unchecked")
    public static final List<UIPanelAPI> getWidgets(final UIPanelAPI industryList) {
        return (List<UIPanelAPI>) RolfLectionUtil.getMethodAndInvokeDirectly("getWidgets", industryList);
    }

    private static final ButtonAPI getBuildButton(final UIPanelAPI industryList) {
        return (ButtonAPI) RolfLectionUtil.getPrivateVariable(sBuildBtnField, industryList);
    }

    private static final Object getWidgetConstr(final UIPanelAPI industryList) {
        if (sWidgetConstr == null) {
            final List<UIPanelAPI> widgets = getWidgets(industryList);
            if (widgets.isEmpty()) return null;
            final Class<?> widgetClass = widgets.get(0).getClass();
            final Class<?>[] params = RolfLectionUtil.getConstructorParamTypes(widgetClass)
                .stream().filter(p -> p.length == 4).findFirst().orElse(null);
            if (params != null) sWidgetConstr = RolfLectionUtil.getConstructor(widgetClass, params);
        }

        return sWidgetConstr;
    }

    private final class ClearSuspensionDialog extends DialogPanel {
        
        public ClearSuspensionDialog() {
            super(500, 100, null, str("uiTxtResetTradeSuspension"), str("uiConfirm"), str("uiCancel"));

            backgroundDimAmount = 0.1f;
            mHolo.borderAlpha = 0.66f;

            setConfirmShortcut();
        }

        @Override
        public void dismiss(int option) {
            super.dismiss(option);

            if (option == 0) {
                MarketTradeDisruptionData.get(mMarket).resetLosses();
                LtvIndustryListPanel.this.buildUI();
            }
        }
    }
}