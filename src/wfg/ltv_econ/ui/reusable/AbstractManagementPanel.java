package wfg.ltv_econ.ui.reusable;

import static wfg.native_ui.util.Globals.settings;
import static wfg.native_ui.util.UIConstants.*;

import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;

import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.container.BaseContainer;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.core.UIContainerAPI;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.widget.Button.CutStyle;
import wfg.native_ui.ui.functional.CallbackRunnable;

public abstract class AbstractManagementPanel extends UIContainer implements UIBuildableAPI {
    protected static final int NAV_BUTTON_W = 110;
    protected static final int NAV_BUTTON_H = 18;
    protected static final int MAIN_PANEL_W = 1250;
    protected static final int MAIN_PANEL_H = screenH - 140;
    protected static final int OPTIONS_PANEL_W = 200;
    protected static final int CONTENT_PANEL_W = MAIN_PANEL_W - OPTIONS_PANEL_W - hpad;

    protected final ArrayList<Button> navButtons = new ArrayList<>();
    protected UIContainerAPI contentPanel;
    protected UIContainerAPI optionsPanel;
    protected Button firstButton;

    protected AbstractManagementPanel(int width, int height) {
        super(width, height);
    }

    protected AbstractManagementPanel() {
        this(MAIN_PANEL_W, MAIN_PANEL_H);
    }

    protected abstract List<NavButtonDef> getNavButtonDefs();

    @Override
    public void buildUI() {
        clearChildren();

        createNavButtons();

        final int btnLineGap = 7;

        for (int i = 0; i < navButtons.size(); i++) {
            if (i == 0) {
                add(navButtons.get(i)).inTL(0f, btnLineGap);
            } else {
                add(navButtons.get(i)).rightOfBottom(navButtons.get(i - 1), 1);
            }
        }

        final BaseContainer lineContainer = new BaseContainer(900f, 1f);
        lineContainer.bg.color = dark;
        add(lineContainer).belowLeft(navButtons.get(0), 0f);

        optionsPanel = new UIContainer(OPTIONS_PANEL_W, MAIN_PANEL_H);
        contentPanel = new UIContainer(CONTENT_PANEL_W, MAIN_PANEL_H);
        add(optionsPanel).inTL(0f, NAV_BUTTON_H + btnLineGap*2 + pad);
        add(contentPanel).rightOfTop(optionsPanel, opad);
        optionsPanel.bringToFront();

        firstButton.click(false);
    }

    private final void createNavButtons() {
        navButtons.clear();
        final List<NavButtonDef> defs = getNavButtonDefs();
        if (defs.isEmpty()) throw new IllegalStateException("Empty button definition list");
        final String btnLblFont = Fonts.ORBITRON_12;
        final LabelAPI computeLbl = settings.createLabel("", btnLblFont);

        for (NavButtonDef def : defs) {
            final CallbackRunnable<Button> runnable = (btn) -> {
                clearPanelAndButtonState(btn);
                def.contentSupplier.run();
            };
            final float btnW = Math.max(NAV_BUTTON_W, computeLbl.computeTextWidth(def.label) + opad*2);
            final Button button = new Button(
                btnW + opad*2, NAV_BUTTON_H, def.label, btnLblFont, runnable
            );
            button.setShortcutAndAppendToText(def.shortcut);
            button.setCutStyle(CutStyle.TL_TR);
            button.bgAlpha = 1f;
            navButtons.add(button);
            if (firstButton == null) firstButton = button;
        }
    }

    private final void clearPanelAndButtonState(Button caller) {
        navButtons.forEach(b -> b.setChecked(false));
        caller.setChecked(true);
        contentPanel.clearChildren();
        optionsPanel.clearChildren();
    }

    protected static final class NavButtonDef {
        public final String label;
        public final Runnable contentSupplier;
        public final int shortcut;

        public NavButtonDef(String label, int shortcut, Runnable contentSupplier) {
            this.label = label;
            this.contentSupplier = contentSupplier;
            this.shortcut = shortcut;
        }
    }
}