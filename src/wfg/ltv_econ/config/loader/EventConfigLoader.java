package wfg.ltv_econ.config.loader;

import static wfg.native_ui.util.Globals.settings;

import org.json.JSONArray;
import org.json.JSONObject;

import wfg.ltv_econ.config.EventConfig;
import wfg.ltv_econ.config.EventConfig.EventSpec;
import wfg.ltv_econ.constant.strings.LocalizedStrings;
import wfg.ltv_econ.intel.market.events.MarketEvent;

public final class EventConfigLoader {
    private EventConfigLoader() {};
    private static final String CONFIG_PATH = "./data/config/ltvEcon/event_config.json";
    private static final String FAILURE_MESSAGE = "Failed to load event config: " + CONFIG_PATH;

    private static JSONObject config;

    private static final void load() {
        try {
            config = settings.getMergedJSON(CONFIG_PATH);
        } catch (Exception ex) {
            throw new RuntimeException(FAILURE_MESSAGE, ex);
        }
    }

    public static final JSONObject getConfig() {
        if (config == null) load();
        return config;
    }

    @SuppressWarnings("unchecked")
    public static final void loadConfig() {
        EventConfig.map.clear();

        try {
            final JSONArray root = getConfig().getJSONArray("events");

            for (int i = 0; i < root.length(); i++) {
                final JSONObject obj = root.getJSONObject(i);
                final EventSpec spec = new EventSpec();

                spec.id = obj.getString("id");
                spec.name = LocalizedStrings.str(obj.getString("name"));
                spec.marketEventClass = (Class<? extends MarketEvent>)
                    settings.getScriptClassLoader().loadClass(obj.getString("class")
                );
                spec.iconPath = obj.getString("iconPath");
                spec.description = LocalizedStrings.str(obj.getString("description"));

                final JSONArray tags = obj.getJSONArray("tags");
                for (int j = 0; j < tags.length(); j++) {
                    spec.tags.add(tags.getString(j));
                }

                if (EventConfig.map.containsKey(spec.id)) {
                    throw new RuntimeException(
                        "Duplicate id '" + spec.id + "' in " + CONFIG_PATH
                    );
                }
                EventConfig.map.put(spec.id, spec);
            }


        } catch (Exception e) {
            throw new RuntimeException(FAILURE_MESSAGE, e);
        }
    }
}