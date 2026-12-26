package wfg.ltv_econ.config.planning;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.str;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.math4.legacy.optim.linear.LinearConstraint;
import org.apache.commons.math4.legacy.optim.linear.Relationship;
import org.apache.commons.math4.legacy.optim.nonlinear.scalar.GoalType;

import wfg.ltv_econ.economy.planning.DenseModel;
import wfg.ltv_econ.economy.planning.WorkforceAllocator;
import wfg.ltv_econ.economy.planning.custom.CustomConstraint;
import wfg.ltv_econ.economy.planning.custom.CustomObjective;
import wfg.ltv_econ.economy.planning.custom.PlanningContext;
import wfg.ltv_econ.economy.planning.custom.VariableLayout;
import wfg.ltv_econ.economy.planning.custom.goalParams.DoubleParameter;
import wfg.ltv_econ.economy.planning.custom.goalParams.GoalParameter;

/**
 * Soft goal: produce the player faction's demand for all commodities.
 * Under-production is penalised by slack. {@link #penalty} = 0 disables enforcement; {@code 1} matches
 * the base allocator's slack cost.
 */
public class FactionDemandCoverageGoal implements CustomObjective, CustomConstraint {
    public static final String SERIAL_ID = "faction_demand_coverage";

    private double grossPenalty = 0d;
    private double netPenalty = 1.5d;
    private double buffer = 0.05d;

    @Override
    public ObjectiveAllocation allocateVariables(PlanningContext context) {
        final int C = context.commodityCount;
        final double[] crit = WorkforceAllocator.computeSlackMult(context.A);
        final double[] coeffs = new double[2 * C];
        for (int c = 0; c < C; c++) {
            coeffs[c] = grossPenalty * crit[c];
            coeffs[C + c] = netPenalty * crit[c];
        }
        return new ObjectiveAllocation(coeffs);
    }

        @Override
    public List<LinearConstraint> buildConstraints(
        VariableLayout layout, PlanningContext context, Map<String, ObjectiveAllocation> objectives
    ) {
        final DenseModel dense = context.denseData;
        final double[][] A = context.A;
        final int T = layout.tierCount;
        final int C = context.commodityCount;
        final int slackStart = objectives.get(SERIAL_ID).startIndex;
        final int localIdx = context.segments.indexOf("local");
        final double demandMult = 1d + buffer;

        final List<LinearConstraint> constraints = new ArrayList<>(C * 3);

        for (int c = 0; c < C; c++) {
            final double[] gross = new double[layout.totalVars];
            final double[] net = new double[layout.totalVars];

            for (int col = 0; col < dense.columnSize; col++) {
                final int o = dense.columnOutputIndex[col];
                final double base = A[c][o];
                if (base == 0d) continue;

                final double coeff = base * dense.columnOutputMod[col];
                final int varBase = col * T;
                for (int t = 0; t < T; t++) {
                    net[varBase + t] += coeff;
                    if (base > 0d) gross[varBase + t] += coeff;
                }
            }

            gross[slackStart + c] = 1d;
            net[slackStart + C + c] = 1d;

            final double target = context.factionDemand[c] * demandMult;
            if (netPenalty > 0d) constraints.add(new LinearConstraint(net, Relationship.GEQ, target));
            if (grossPenalty > 0d) constraints.add(new LinearConstraint(gross, Relationship.GEQ, target));
        }

        // Local production ceiling
        for (int m = 0; m < dense.marketStart.length - 1; m++) {
            final int start = dense.marketStart[m];
            final int end = dense.marketStart[m + 1];
            if (start == end) continue;
            for (int c = 0; c < C; c++) {
                final double[] coeffs = new double[layout.totalVars];
                for (int col = start; col < end; col++) {
                    final int o = dense.columnOutputIndex[col];
                    final double base = A[c][o];
                    if (base == 0d) continue;
                    final double coeff = base * dense.columnOutputMod[col];
                    coeffs[col * T + localIdx] += coeff;
                }
                constraints.add(new LinearConstraint(coeffs, Relationship.LEQ, context.marketDemand[m][c] * demandMult));
            }
        }
        return constraints;
    }

    public String getSerializationId() { return SERIAL_ID; }
    public Set<GoalType> getSupportedGoalTypes() { return Set.of(GoalType.MINIMIZE); }
    public List<String> getRequiredSegmentIds() { return List.of("local", "faction"); }
    public List<String> getRequiredObjectiveIds() { return Collections.singletonList(SERIAL_ID); }

    @Override
    public List<GoalParameter> getParameters() {
        return List.of(
            new DoubleParameter("staticPenalty", str("uiGoalParamGrossPenalty"), 0d, 20d,
                () -> grossPenalty, v -> grossPenalty = v),
            new DoubleParameter("derivedPenalty", str("uiGoalParamNetPenalty"), 0d, 5d,
                () -> netPenalty, v -> netPenalty = v),
            new DoubleParameter("buffer", str("uiGoalParamProductionBuffer"), 0d, 1d,
                () -> buffer, v -> buffer = v)
        );
    }
}