package wfg.ltv_econ.economy.planning.custom.goalParams;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class RadioParameter extends GoalParameter {
    public final Supplier<String> getter;
    public final Consumer<String> setter;
    public final List<String> optionIds;
    private final Map<String, String> idToLabel;

    public RadioParameter(String id, String name, List<String> optionIds, Map<String, String> idToLabel,
        Supplier<String> getter, Consumer<String> setter
    ) {
        super(id, name);
        this.optionIds = Collections.unmodifiableList(optionIds);
        this.idToLabel = Collections.unmodifiableMap(idToLabel);
        this.getter = getter;
        this.setter = setter;
    }

    public String getLabelFor(final String optionId) {
        return idToLabel.getOrDefault(optionId, optionId);
    }

    @Override public String getValueAsString() { return getValue(); }
    @Override public void setValueFromString(String s) { setValue(s); }

    public String getValue() { return getter.get(); }
    public void setValue(String value) { setter.accept(value); }
    public List<String> getOptionIds() { return optionIds; }
    @Override public ParamType getParamType() { return ParamType.RADIO; }
}