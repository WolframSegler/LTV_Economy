package wfg.ltv_econ.ui.marketInfo.dialogs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.log4j.Logger;
import org.lwjgl.input.Keyboard;

import static wfg.native_ui.util.UIConstants.*;
import static wfg.ltv_econ.constant.EconomyConstants.*;
import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;

import java.awt.Color;
import java.text.DecimalFormat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.impl.campaign.ids.Strings;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;

import wfg.ltv_econ.constant.SubmarketsID;
import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.market.MarketPopulationData;
import wfg.ltv_econ.economy.registry.WorkerPoolRegistry;
import wfg.ltv_econ.economy.registry.WorkerPoolRegistry.WorkerPool;
import wfg.ltv_econ.intel.market.policies.MarketPolicy;
import wfg.ltv_econ.ui.marketInfo.population.CohesionPair;
import wfg.ltv_econ.ui.marketInfo.population.ConsciousnessPair;
import wfg.ltv_econ.ui.marketInfo.population.HappinessPair;
import wfg.ltv_econ.ui.marketInfo.population.HealthPair;
import wfg.native_ui.internal.ui.Side;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.Attachments;
import wfg.native_ui.ui.ComponentFactory;
import wfg.native_ui.ui.component.InteractionComp;
import wfg.native_ui.ui.component.NativeComponents;
import wfg.native_ui.ui.component.GlowComp.GlowType;
import wfg.native_ui.ui.functional.ClickHandler;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.widget.Button.CutStyle;
import wfg.native_ui.ui.visual.PieChart;
import wfg.native_ui.ui.visual.PieChart.PieSlice;
import wfg.native_ui.ui.container.DockPanel;
import wfg.native_ui.ui.container.ScrollPanel;
import wfg.native_ui.ui.container.ScrollPanel.ScrollType;
import wfg.native_ui.ui.core.UIContainerAPI;
import wfg.native_ui.ui.core.UIElementFlags.HasInteraction;
import wfg.native_ui.ui.widget.Slider;
import wfg.native_ui.ui.visual.AbstractSpriteElement.SpriteElement;
import wfg.native_ui.ui.visual.InteractiveSprite;
import wfg.native_ui.ui.visual.TextWrapper;
import wfg.native_ui.ui.functional.CallbackRunnable;
import wfg.native_ui.util.NumFormat;
import wfg.native_ui.util.NativeUiUtils;
import wfg.native_ui.util.NativeUiUtils.AnchorType;

public final class ManagePopulationDialog extends DockPanel {
    private static final Logger log = Global.getLogger(ManagePopulationDialog.class);
    private static final SpriteAPI WORKER_ICON = settings.getSprite("ui", "three_workers");
    private static final Color negativeColor = new Color(210, 115, 90);
    private static final Color positiveColor = new Color(90, 150, 110);

    private static final int PANEL_W = 950;
    private static final int PANEL_H = 680;
    private static final int SELECTED_P_H = 230;

    public static boolean showPolicies = true;

    private final MarketAPI mMarket;

    private Slider exploitationSlider = null;
    private float sliderValue = 0f;

    private MarketPolicy selectedPolicy = null;
    private UIContainerAPI selectedPolicyCont = null;
    
    public ManagePopulationDialog(MarketAPI market) {
        super(Attachments.getCoreUI(), PANEL_W, PANEL_H, Side.TOP, 8);

        mMarket = market;
        mBgAlpha = 0.9f;

        buildUI();
    }

    @Override
    public void buildUI() {
        final EconomyEngine engine = EconomyEngine.instance();
        final MarketPopulationData data = engine.getMarketPopulationData(mMarket.getId());
        final WorkerPool cond = WorkerPoolRegistry.get(mMarket);

        final int SECT_I_H = 30;
        final int SECT_II_H = 160;
        final int SECT_III_H = 245;

        final Color baseColor = mMarket.getFaction().getBaseUIColor();
        final int LABEL_W = 140;
        final int LABEL_H = 35;
        final int sliderH = 32;
        final int sliderW = 300;
        final int buttonH = 28;
        final int buttonW = 70;
        final int ICON_S = 28;
        final int policyWidth = 100;
        final int policyHeight = 141;

        final LabelAPI title = settings.createLabel(str("uiTitleManagePop"), Fonts.INSIGNIA_VERY_LARGE);
        title.autoSizeToWidth(PANEL_W);
        title.setAlignment(Alignment.MID);
        add(title).inTL(0, 0);

        { // SECTION I
        final LabelAPI subtitle = settings.createLabel(str("uiTableIncomeTitle"), Fonts.INSIGNIA_LARGE);
        subtitle.autoSizeToWidth(PANEL_W - opad);
        subtitle.setAlignment(Alignment.LMID);
        add(subtitle).inTL(opad, SECT_I_H);

        final TextWrapper RoSVLabel = new TextWrapper(LABEL_W, LABEL_H) {
            public void buildUI() {
                final String txt = str("uiTitleRateOfExploitation");
                final String valueTxt = new DecimalFormat("#.#").format(data.getRoSV());

                label1 = settings.createLabel(txt, Fonts.ORBITRON_12);
                label1.setColor(baseColor);
                label1.setHighlightOnMouseover(true);
                label1.setAlignment(Alignment.MID);

                label2 = settings.createLabel(valueTxt, Fonts.INSIGNIA_VERY_LARGE);
                label2.setColor(baseColor);
                label2.setHighlightOnMouseover(true);
                label2.setAlignment(Alignment.MID);

                final float textH1 = label1.getHeight();

                add(label1).inTL(0, 0).setSize(LABEL_W, textH1);
                add(label2).inTL(0, textH1 + pad).setSize(LABEL_W, label2.getHeight());

                tooltip.builder = (tp, exp) -> {
                    tp.addPara(str("uiTpTxtRateOfExploitation"), pad);
                };
                tooltip.positioner = (tp, exp) -> {
                    NativeUiUtils.anchorPanelWithBounds(tp, this, AnchorType.RightTop, opad);
                };
            }
        };

        final TextWrapper wagesLabel = new TextWrapper(LABEL_W, LABEL_H) {
            public void buildUI() {
                final String txt = str("uiTitleMonthlyWages");
                final String valueTxt = NumFormat.formatCredit((int)(engine.mInfo.getDailyWages(mMarket)*MONTH));

                label1 = settings.createLabel(txt, Fonts.ORBITRON_12);
                label1.setColor(baseColor);
                label1.setHighlightOnMouseover(true);
                label1.setAlignment(Alignment.MID);

                label2 = settings.createLabel(valueTxt, Fonts.INSIGNIA_VERY_LARGE);
                label2.setColor(negative);
                label2.setHighlightOnMouseover(true);
                label2.setAlignment(Alignment.MID);

                final float textH1 = label1.getHeight();

                add(label1).inTL(0, 0).setSize(LABEL_W, textH1);
                add(label2).inTL(0, textH1 + pad).setSize(LABEL_W, label2.getHeight());

                tooltip.builder = (tp, exp) -> {
                    tp.addPara(str("uiTpTxtMonthlyWages"), pad);
                };
                tooltip.positioner = (tp, exp) -> {
                    NativeUiUtils.anchorPanelWithBounds(tp, this, AnchorType.RightTop, opad);
                };
            }
        };

        final TextWrapper avgWageLabel = new TextWrapper(LABEL_W, LABEL_H) {
            public void buildUI() {
                final String txt = str("uiTitleAvgWage");
                final float value = EconConfig.LPV_month / data.getRoSV();
                final String valueTxt = String.format("%.2f%s", value, Strings.C);

                label1 = settings.createLabel(txt, Fonts.ORBITRON_12);
                label1.setColor(baseColor);
                label1.setHighlightOnMouseover(true);
                label1.setAlignment(Alignment.MID);

                label2 = settings.createLabel(valueTxt, Fonts.INSIGNIA_VERY_LARGE);
                label2.setColor(negative);
                label2.setHighlightOnMouseover(true);
                label2.setAlignment(Alignment.MID);

                final float textH1 = label1.getHeight();

                add(label1).inTL(0, 0).setSize(LABEL_W, textH1);
                add(label2).inTL(0, textH1 + pad).setSize(LABEL_W, label2.getHeight());

                tooltip.builder = (tp, exp) -> {
                    tp.addPara(strf("uiTpTxtAvgWage", Strings.C), pad);
                };
                tooltip.positioner = (tp, exp) -> {
                    NativeUiUtils.anchorPanelWithBounds(tp, this, AnchorType.RightTop, opad);
                };
            }
        };

        add(RoSVLabel).inTL(opad, opad*3 + SECT_I_H);
        add(wagesLabel).inTL(opad, LABEL_H + opad*4 + SECT_I_H);
        add(avgWageLabel).inTL(opad + LABEL_W, LABEL_H + opad*4 + SECT_I_H);

        exploitationSlider = new Slider(
            null, 1, EconConfig.MAX_RoSV, sliderW, sliderH
        );
        exploitationSlider.setHighlightOnMouseover(true);
        exploitationSlider.setProgress(data.getRoSV());
        exploitationSlider.maxValue = EconConfig.MAX_RoSV;
        exploitationSlider.clampCurrToMax = true;
        exploitationSlider.roundBarValue = true;
        exploitationSlider.setBarColor(NativeUiUtils.lerpColor(
            positiveColor, negativeColor, data.getRoSV()/(float)(EconConfig.MAX_RoSV - 1)
        ));
        exploitationSlider.showValueOnly = true;
        add(exploitationSlider).inTL(opad*2 + LABEL_W, opad*3 + SECT_I_H);

        final CallbackRunnable<Button> exploitationRunnable = (btn) -> {
            data.setRoSV(exploitationSlider.getProgress());

            RoSVLabel.label2.setText(
                new DecimalFormat("#.#").format(exploitationSlider.getProgress())
            );

            wagesLabel.label2.setText(
                NumFormat.formatCredit((int)(engine.mInfo.getDailyWages(mMarket)*30))
            );

            avgWageLabel.label2.setText(
                String.format("%.2f%s", EconConfig.LPV_month / data.getRoSV(), Strings.C)
            );
        };

        final Button exploitationBtn = new Button(
            buttonW, buttonH, str("uiConfirm"), Fonts.ORBITRON_12, exploitationRunnable
        );

        exploitationBtn.setQuickMode(true);
        exploitationBtn.setCutStyle(CutStyle.ALL);
        add(exploitationBtn).inTL(opad*3 + LABEL_W + sliderW, opad*3 + SECT_I_H);

        final TextWrapper workerAmount = new TextWrapper(LABEL_W+100, LABEL_H) {
            public void buildUI() {
                final String txt = str("uiTitleWorkforceEmployedTotal");
                final long value2 = cond.getWorkerPool();
                final long value1 = (long) (value2*((double)(1f - cond.getFreeWorkerRatio())));
                final String valueTxt = NumFormat.engNotate(value1) + " / " + NumFormat.engNotate(value2);

                label1 = settings.createLabel(txt, Fonts.ORBITRON_12);
                label1.setColor(baseColor);
                label1.setHighlightOnMouseover(true);
                label1.setAlignment(Alignment.MID);

                label2 = settings.createLabel(valueTxt, Fonts.INSIGNIA_VERY_LARGE);
                label2.setColor(baseColor);
                label2.setHighlightOnMouseover(true);
                label2.setAlignment(Alignment.MID);
                label2.setHighlight(NumFormat.engNotate(value1));
                label2.setHighlightColor(highlight);

                final float textH1 = label1.getHeight();

                add(label1).inTL(0, 0).setSize(LABEL_W+100, textH1);
                add(label2).inTL(0, textH1 + pad).setSize(LABEL_W+100, label2.getHeight());

                final SpriteElement workerIcon = new SpriteElement(
                    ICON_S, ICON_S, WORKER_ICON, base, null
                );
                add(workerIcon).inBL(0, (LABEL_H - ICON_S)/2f);

                tooltip.builder = (tp, exp) -> {
                    tp.addPara(str("uiTpTxtWorkforceEmployedTotal"), pad);
                };
                tooltip.positioner = (tp, exp) -> {
                    NativeUiUtils.anchorPanelWithBounds(tp, this, AnchorType.LeftTop, opad);
                };
            }
        };

        add(workerAmount).inTR(opad, opad*3 + SECT_I_H);
        }
    
        { // SECTION II
        final LabelAPI subtitle = settings.createLabel(str("uiTablePopulationTitle"), Fonts.INSIGNIA_LARGE);
        subtitle.autoSizeToWidth(PANEL_W - opad);
        subtitle.setAlignment(Alignment.LMID);
        add(subtitle).inTL(opad, SECT_II_H);

        final HealthPair healthPair = new HealthPair(LABEL_W - opad*2, LABEL_H, data, null, Fonts.INSIGNIA_VERY_LARGE);
        final HappinessPair happinessPair = new HappinessPair(LABEL_W - opad*2, LABEL_H, data, null, Fonts.INSIGNIA_VERY_LARGE);
        final CohesionPair cohesionPair = new CohesionPair(LABEL_W - opad*2, LABEL_H, data, null, Fonts.INSIGNIA_VERY_LARGE);
        final ConsciousnessPair consciousnessPair = new ConsciousnessPair(LABEL_W - opad*2, LABEL_H, data, null, Fonts.INSIGNIA_VERY_LARGE);

        add(healthPair).inTL(opad, SECT_II_H + opad*3);
        add(happinessPair).inTL(opad + LABEL_W + pad, SECT_II_H + opad*3);
        add(cohesionPair).inTL(opad + LABEL_W*2 + pad*2, SECT_II_H + opad*3);
        add(consciousnessPair).inTL(opad + LABEL_W*3 + pad*3, SECT_II_H + opad*3);
        }
    
        if (showPolicies && EconConfig.SHOW_MARKET_POLICIES) { // SECTION III
        final LabelAPI subtitle = settings.createLabel(str("uiTitlePolicies"), Fonts.INSIGNIA_LARGE);
        subtitle.autoSizeToWidth(PANEL_W - opad);
        subtitle.setAlignment(Alignment.LMID);
        add(subtitle).inTL(opad, SECT_III_H);
        final int subtitleH = (int) subtitle.computeTextHeight(subtitle.getText());

        final ScrollPanel policyContainer = new ScrollPanel(PANEL_W - opad, policyHeight + opad);
        policyContainer.scrollType = ScrollType.HORIZONTAL;
        add(policyContainer).inTL(hpad, SECT_III_H + subtitleH + pad*2);

        int posterCount = 0;
        for (MarketPolicy policy : data.getPolicies()) {
            if (!policy.isEnabled(data)) continue;

            final int posterIndex = posterCount;
            final ClickHandler<PosterPanel> listener = (source, isLeftClick) -> {
                if (selectedPolicy == policy) return;

                selectedPolicy = policy;
                remove(selectedPolicyCont);
                selectedPolicyCont = new UIContainer(PANEL_W, SELECTED_P_H);
                add(selectedPolicyCont).inTL(
                    opad, SECT_III_H + subtitleH + opad*2 + policyHeight
                );

                final AtomicReference<CallbackRunnable<Button>> activateRunRef = new AtomicReference<>();
                final CallbackRunnable<Button> activateRun = (btn) -> {
                    if (!policy.isActive(data)) policy.activate(data);
                    mMarket.getSubmarket(SubmarketsID.STOCKPILES).getPlugin().updateCargoPrePlayerInteraction();

                    try {
                        settings.loadTexture(policy.spec.posterPath);
                    } catch (Exception e) {
                        log.warn(e);
                    }

                    policyContainer.getContentContainer()
                        .add(new PosterPanel(policyWidth, policyHeight, policy, data, source.interaction.onClicked))
                        .inBL(pad + posterIndex*(policyWidth + pad), hpad);

                    remove(selectedPolicyCont);
                    selectedPolicyCont = new UIContainer(PANEL_W, SELECTED_P_H);
                    add(selectedPolicyCont).inTL(
                        opad, SECT_III_H + subtitleH + opad*2 + policyHeight
                    );

                    source.getParent().removeComponent(source);
                    buildSelectedPosterMenu(selectedPolicyCont, policy, data, activateRunRef.get());
                };
                activateRunRef.set(activateRun);

                buildSelectedPosterMenu(selectedPolicyCont, policy, data, activateRun);
            };

            try {
                settings.loadTexture(policy.spec.posterPath);
            } catch (Exception e) {
                log.warn(e);
            }

            policyContainer.getContentContainer()
                .add(new PosterPanel(policyWidth, policyHeight, policy, data, listener))
                .inBL(pad + posterIndex*(policyWidth + pad), hpad);

            posterCount++;
        }
        policyContainer.setContentWidth(pad + (policyWidth+pad)*posterCount);
        }
    }

    private final void buildSelectedPosterMenu(UIContainerAPI cont,
        MarketPolicy policy, MarketPopulationData data, CallbackRunnable<Button> activateRun
    ) {
        final int posterW = 163;
        final int buttonW = 140;
        final int buttonH = 30;

        cont.add(new PosterPanel(posterW, SELECTED_P_H, policy, data, null)).inTL(opad*2, 0);

        final String buttonTxt;
        final String buttonSideTxt;
        final String buttonSideHighlight;
        final String cooldownStr = Integer.toString(policy.cooldownDaysRemaining);
        final String activeStr = Integer.toString(policy.activeDaysRemaining);
        final String durationStr = Integer.toString(policy.spec.durationDays);

        switch (policy.state) {
        case COOLDOWN:
            buttonTxt = str("uiBtnTitleOnCooldown");
            buttonSideTxt = strf("uiBtnTitleAvailableIn", cooldownStr);
            buttonSideHighlight = cooldownStr;
            break;
        case ACTIVE:
            buttonTxt = str("uiBtnTitleAlreadyActive");
            buttonSideTxt = strf("uiBtnTitleEffectLastsFor", activeStr);
            buttonSideHighlight = activeStr;
            break;
        default:
            buttonTxt = str("uiBtnTitleActivate");
            buttonSideTxt = strf("uiBtnTitleActiveFor", durationStr);
            buttonSideHighlight = durationStr;
            break;
        }
        final Button activateButton = new Button(
            buttonW, buttonH, buttonTxt, Fonts.ORBITRON_12, activateRun
        );
        activateButton.setQuickMode(true);
        activateButton.setCutStyle(CutStyle.TL_BR);
        activateButton.bgAlpha = 1f;
        activateButton.setShortcutAndAppendToText(Keyboard.KEY_G);
        final long marketCredits = EconomyEngine.instance().getCredits(mMarket.getId());
        final boolean hasSufficientCredits = Math.max(0, marketCredits) >= policy.spec.cost;

        final boolean cantActivate = !policy.isAvailable(data) || !hasSufficientCredits;
        final boolean shouldDisable = (cantActivate && !DebugFlags.COLONY_DEBUG) || policy.isActive(data);

        if (shouldDisable) {
            activateButton.setEnabled(false);
            activateButton.setShowTooltipWhileInactive(true);

            activateButton.tooltip.builder = (tp, exp) -> {
                if (policy.isActive(data)) {
                    tp.addPara(str("uiTpTxtPolicyWidget1"), pad);
                } else if (!hasSufficientCredits) {
                    tp.addPara(str("uiTpTxtPolicyWidget2"), pad);
                } else {
                    tp.addPara(str("uiTpTxtPolicyWidget3"), pad);
                }
            };

            activateButton.tooltip.positioner = (tp, exp) ->
                NativeUiUtils.anchorPanel(tp, activateButton, AnchorType.TopLeft, pad);
        }

        cont.add(activateButton).inBR(opad + PANEL_W/2f, pad);

        final String costTxt = policy.spec.cost > 0 ? " - "+NumFormat.formatCredit(policy.spec.cost) : "";
        final LabelAPI title = settings.createLabel(policy.spec.name + costTxt, Fonts.ORBITRON_12);

        title.setHighlightColor(hasSufficientCredits ? highlight : negative);
        title.setHighlight(NumFormat.formatCredit(policy.spec.cost));
        title.setColor(base);
        cont.add((UIComponentAPI)title).inTL(posterW + opad*3, pad);
        
        final LabelAPI desc = settings.createLabel(policy.spec.description, Fonts.DEFAULT_SMALL);
        desc.autoSizeToWidth(PANEL_W/1.5f - 4*opad - posterW);
        cont.add((UIComponentAPI)desc);
        NativeUiUtils.anchorPanel((UIComponentAPI)desc, (UIComponentAPI)title, AnchorType.BottomLeft, pad*2);

        final LabelAPI buttonSide = settings.createLabel(buttonSideTxt, Fonts.DEFAULT_SMALL);
        buttonSide.setHighlightColor(highlight);
        buttonSide.setHighlight(buttonSideHighlight);
        buttonSide.setColor(base);
        buttonSide.getPosition().setSize(posterW/2f + opad, 30);
        cont.add((UIComponentAPI)buttonSide).inBR(opad*2 + buttonW + PANEL_W/2f, pad);

        // OPTION BUTTONS
        final CallbackRunnable<Button> availableRn = (btn) -> {
            btn.setChecked(!btn.isChecked());
            policy.notifyWhenAvailable = btn.isChecked();
        };
        final CallbackRunnable<Button> finishedRn = (btn) -> {
            btn.setChecked(!btn.isChecked());
            policy.notifyWhenFinished = btn.isChecked();
        };
        final CallbackRunnable<Button> repeatRn = (btn) -> {
            btn.setChecked(!btn.isChecked());
            policy.repeatAfterCooldown = btn.isChecked();
        };

        final Button notifyAvailableBtn = ComponentFactory.createCheckboxWithText(
            18, str("uiPolicyWidgetCheckboxTxt1"),
            Fonts.DEFAULT_SMALL, availableRn, base, pad
        );
        final Button notifyFinishedBtn = ComponentFactory.createCheckboxWithText(
            18, str("uiPolicyWidgetCheckboxTxt2"),
            Fonts.DEFAULT_SMALL, finishedRn, base, pad
        );
        final Button repeatAfterCooldownBtn = ComponentFactory.createCheckboxWithText(
            18, str("uiPolicyWidgetCheckboxTxt3"),
            Fonts.DEFAULT_SMALL, repeatRn, base, pad
        );

        notifyAvailableBtn.setChecked(policy.notifyWhenAvailable);
        notifyFinishedBtn.setChecked(policy.notifyWhenFinished);
        repeatAfterCooldownBtn.setChecked(policy.repeatAfterCooldown);
        cont.add(notifyAvailableBtn).inBL(PANEL_W/2f + opad, pad + opad*4);
        cont.add(notifyFinishedBtn).inBL(PANEL_W/2f + opad, pad + opad*2);
        cont.add(repeatAfterCooldownBtn).inBL(PANEL_W/2f + opad, pad);
    }

    @Override
    public void advanceImpl(float delta) {
        super.advanceImpl(delta);

        if (exploitationSlider.getProgressInterpolated() == sliderValue) return;

        sliderValue = exploitationSlider.getProgressInterpolated();
        exploitationSlider.setBarColor(NativeUiUtils.lerpColor(
            positiveColor, negativeColor, sliderValue/(float)(EconConfig.MAX_RoSV - 1)
        ));
    }

    private static class PosterPanel extends InteractiveSprite implements HasInteraction {
        public final InteractionComp<PosterPanel> interaction = comp().get(NativeComponents.INTERACTION);

        private final PieChart cooldownClock;
        private static final int CLOCK_D = 30;

        public PosterPanel(float width, float height, MarketPolicy policy, MarketPopulationData mData, ClickHandler<PosterPanel> listener) {
            super(width, height, policy.spec.posterPath, policy.isOnCooldown(mData) ? gray : null, null);

            interaction.onClicked = listener;

            outline.color = Color.ORANGE;
            outline.enabled = policy.isActive(mData);

            glow.type = GlowType.ADDITIVE;
            glow.additiveSprite = mSprite;

            tooltip.builder = (tp, exp) -> policy.createTooltip(mData, tp);

            if (policy.isOnCooldown(mData)) {
                final float cooledRatio = (float) policy.cooldownDaysRemaining/policy.spec.cooldownDays;
                final ArrayList<PieSlice> pieData = new ArrayList<>(
                    List.of(
                        new PieSlice(null, gray, cooledRatio),
                        new PieSlice(null, Color.ORANGE, 1f - cooledRatio)
                    )
                );
                cooldownClock = new PieChart(CLOCK_D, CLOCK_D, pieData);
            } else {
                cooldownClock = null;
            }
        }

        @Override
        public void renderImpl(float alpha) {
            super.renderImpl(alpha);

            if (cooldownClock != null) cooldownClock.render(alpha,(getWidth() - CLOCK_D) / 2f, (getHeight() - CLOCK_D) / 2f);
        }
    }
}