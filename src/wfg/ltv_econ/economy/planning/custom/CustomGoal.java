package wfg.ltv_econ.economy.planning.custom;

import java.util.List;
import java.util.Set;

import org.apache.commons.math4.legacy.optim.nonlinear.scalar.GoalType;

import com.fs.starfarer.api.graphics.SpriteAPI;

import wfg.ltv_econ.economy.planning.custom.goalParams.GoalParameter;

public interface CustomGoal {
    String getSerializationId();
    List<GoalParameter> getParameters();
    Set<GoalType> getSupportedGoalTypes();
    default SpriteAPI getIcon() { return null; };
}