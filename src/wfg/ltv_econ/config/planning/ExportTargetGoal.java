package wfg.ltv_econ.config.planning;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.math4.legacy.optim.linear.LinearConstraint;
import org.apache.commons.math4.legacy.optim.linear.Relationship;
import org.apache.commons.math4.legacy.optim.nonlinear.scalar.GoalType;

import com.fs.starfarer.api.graphics.SpriteAPI;

import wfg.ltv_econ.economy.engine.EconomyLoop;
import wfg.ltv_econ.economy.planning.DenseModel;
import wfg.ltv_econ.economy.planning.custom.CustomConstraint;
import wfg.ltv_econ.economy.planning.custom.CustomObjective;
import wfg.ltv_econ.economy.planning.custom.PlanningContext;
import wfg.ltv_econ.economy.planning.custom.VariableLayout;
import wfg.ltv_econ.economy.planning.custom.goalParams.DoubleParameter;
import wfg.ltv_econ.economy.planning.custom.goalParams.GoalParameter;

public class ExportTargetGoal implements CustomObjective, CustomConstraint {
    public static final String SERIAL_ID = "export_target";

    private final String comID;
    private double targetAmount = 0d;
    private double penalty = 1d;

    public static final String createId(final String comID) {
        return SERIAL_ID + EconomyLoop.KEY + comID;
    }

    public ExportTargetGoal(String comID) {
        this.comID = comID;
    }

    public ObjectiveAllocation allocateVariables(PlanningContext context) {
        return new ObjectiveAllocation(new double[] { penalty });
    }

    public List<LinearConstraint> buildConstraints(VariableLayout layout, PlanningContext context, Map<String, ObjectiveAllocation> objectives) {
        final DenseModel dense = context.denseData;
        final double[][] A = context.A;
        final int T = layout.tierCount;

        final Integer c = dense.commodityIndex.get(comID);
        if (c == null) throw new IllegalArgumentException("Unknown commodity: " + comID);

        final ObjectiveAllocation alloc = objectives.get(createId(comID));
        final int slackIdx = alloc.startIndex;

        final double[] coeffs = new double[layout.totalVars];
        for (int col = 0; col < dense.columnSize; col++) {
            final int o = dense.columnOutputIndex[col];
            final double base = A[c][o];
            if (base == 0d) continue;

            final double coeff = base * dense.columnOutputMod[col];
            final int varBase = col * T;
            for (int t = 0; t < T; t++) coeffs[varBase + t] += coeff;
        }
        coeffs[slackIdx] = 1d;
        final double[] soft = coeffs.clone();
        soft[slackIdx] = 1d;

        return List.of(
            new LinearConstraint(coeffs, Relationship.LEQ, context.globalDemand[c]), 
            new LinearConstraint(soft, Relationship.GEQ, targetAmount + context.factionDemand[c])
        );
    }

    public String getSerializationId() { return createId(comID); }
    public Set<GoalType> getSupportedGoalTypes() { return Set.of(GoalType.MINIMIZE); }
    public List<String> getRequiredSegmentIds() { return List.of("faction"); }
    public List<String> getRequiredObjectiveIds() { return Collections.singletonList(createId(comID)); }

    @Override
    public List<GoalParameter> getParameters() {
        return List.of(
            new DoubleParameter(
                "target", str("uiGoalParamExportTargetAmount"),
                0d, 10_000d,
                () -> targetAmount, v -> targetAmount = v
            ),
            new DoubleParameter(
                "penalty", str("uiGoalParamShortfallPenalty"),
                1d, 5000d,
                () -> penalty, v -> penalty = v
            )
        );
    }

    @Override
    public SpriteAPI getIcon() {
        return settings.getSprite(settings.getCommoditySpec(comID).getIconName());
    }
}