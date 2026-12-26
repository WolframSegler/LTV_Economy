package wfg.ltv_econ.plugin.industries;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.UIConstants.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.listeners.DialogCreatorUI;
import com.fs.starfarer.api.campaign.listeners.IndustryOptionProvider;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.impl.campaign.ids.Industries;
import com.fs.starfarer.api.ui.TooltipMakerAPI;

import wfg.ltv_econ.economy.registry.WorkerRegistry;
import wfg.ltv_econ.ui.marketInfo.dialogs.ServiceSectorDialog;
import wfg.native_ui.util.NumFormat;

public class ServiceSectorIndustryOption implements IndustryOptionProvider {
    public static final Object pluginID = new Object();

    private static final boolean isSuitable(Industry ind, boolean allowUnderConstruction){
        if (ind == null || ind.getMarket() == null) return false;
        if (!DebugFlags.COLONY_DEBUG && !ind.getMarket().isPlayerOwned()) return false;

        return ind.getSpec().getId().equals(Industries.POPULATION);
    }

    @Override
    public List<IndustryOptionData> getIndustryOptions(Industry ind) {
        if (!isSuitable(ind, false)) return null;

        final ArrayList<IndustryOptionData> result = new ArrayList<>();

        final IndustryOptionData opt = new IndustryOptionData(str("serviceSectorManageTxt"), pluginID, ind, this);
        opt.color = ind.getMarket().getFaction().getBrightUIColor();
        result.add(opt);

        return result;
    }

    @Override
    public void createTooltip(IndustryOptionData opt, TooltipMakerAPI tooltip, float width) {
        if (opt.id != pluginID) return;

        tooltip.addPara(str("serviceSectorTpTxt1"), 0f);

        final long assignedWorkers = WorkerRegistry.instance().getForceRegisterData(opt.ind).getWorkersAssigned();
        tooltip.addPara(str("serviceSectorTpTxt2"), 0f, new Color[] {highlight}, NumFormat.engNotate(assignedWorkers));
    }

    @Override
    public void addToIndustryTooltip(Industry ind, Industry.IndustryTooltipMode mode, TooltipMakerAPI tooltip, float width, boolean expanded) {

    }

    @Override
    public void optionSelected(IndustryOptionData opt, DialogCreatorUI ui) {
        if (opt.id != pluginID) return;

        new ServiceSectorDialog(opt.ind).show(0.3f, 0.3f);
    }
}