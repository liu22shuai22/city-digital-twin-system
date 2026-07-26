package com.citydt.util;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class FacilityTypeSupport {

    private static final Map<String, String> TYPE_ALIASES = new LinkedHashMap<>();

    static {
        TYPE_ALIASES.put("hospital", "hospital");
        TYPE_ALIASES.put("medical", "hospital");
        TYPE_ALIASES.put("healthcare", "hospital");
        TYPE_ALIASES.put("clinic", "hospital");
        TYPE_ALIASES.put("医院", "hospital");
        TYPE_ALIASES.put("医疗", "hospital");
        TYPE_ALIASES.put("医疗设施", "hospital");
        TYPE_ALIASES.put("诊所", "hospital");

        TYPE_ALIASES.put("school", "school");
        TYPE_ALIASES.put("education", "school");
        TYPE_ALIASES.put("campus", "school");
        TYPE_ALIASES.put("学校", "school");
        TYPE_ALIASES.put("教育", "school");
        TYPE_ALIASES.put("校园", "school");

        TYPE_ALIASES.put("park", "park");
        TYPE_ALIASES.put("garden", "park");
        TYPE_ALIASES.put("green_space", "park");
        TYPE_ALIASES.put("公园", "park");
        TYPE_ALIASES.put("绿地", "park");
        TYPE_ALIASES.put("花园", "park");

        TYPE_ALIASES.put("supermarket", "supermarket");
        TYPE_ALIASES.put("market", "supermarket");
        TYPE_ALIASES.put("mall", "supermarket");
        TYPE_ALIASES.put("grocery", "supermarket");
        TYPE_ALIASES.put("超市", "supermarket");
        TYPE_ALIASES.put("商超", "supermarket");
        TYPE_ALIASES.put("商场", "supermarket");
        TYPE_ALIASES.put("菜市场", "supermarket");

        TYPE_ALIASES.put("gym", "gym");
        TYPE_ALIASES.put("fitness", "gym");
        TYPE_ALIASES.put("健身房", "gym");
        TYPE_ALIASES.put("体育", "gym");

        TYPE_ALIASES.put("restaurant", "restaurant");
        TYPE_ALIASES.put("food", "restaurant");
        TYPE_ALIASES.put("dining", "restaurant");
        TYPE_ALIASES.put("餐厅", "restaurant");
        TYPE_ALIASES.put("饭店", "restaurant");
        TYPE_ALIASES.put("餐饮", "restaurant");

        TYPE_ALIASES.put("bus_stop", "bus_stop");
        TYPE_ALIASES.put("busstop", "bus_stop");
        TYPE_ALIASES.put("bus", "bus_stop");
        TYPE_ALIASES.put("公交", "bus_stop");
        TYPE_ALIASES.put("公交站", "bus_stop");
        TYPE_ALIASES.put("公交站点", "bus_stop");

        TYPE_ALIASES.put("metro", "metro");
        TYPE_ALIASES.put("subway", "metro");
        TYPE_ALIASES.put("地铁", "metro");
        TYPE_ALIASES.put("地铁站", "metro");

        TYPE_ALIASES.put("fire_station", "fire_station");
        TYPE_ALIASES.put("firestation", "fire_station");
        TYPE_ALIASES.put("消防", "fire_station");
        TYPE_ALIASES.put("消防站", "fire_station");

        TYPE_ALIASES.put("police", "police");
        TYPE_ALIASES.put("police_station", "police");
        TYPE_ALIASES.put("派出所", "police");
        TYPE_ALIASES.put("公安", "police");
    }

    private FacilityTypeSupport() {
    }

    public static String resolveFacilityType(String requestedType, Collection<String> availableTypes) {
        if (requestedType == null || requestedType.isBlank() || availableTypes == null || availableTypes.isEmpty()) {
            return null;
        }

        Map<String, String> normalizedToActual = new LinkedHashMap<>();
        for (String availableType : availableTypes) {
            if (availableType == null || availableType.isBlank()) {
                continue;
            }
            normalizedToActual.putIfAbsent(normalize(availableType), availableType);
        }
        if (normalizedToActual.isEmpty()) {
            return null;
        }

        String normalizedInput = normalize(requestedType);
        String exactMatch = normalizedToActual.get(normalizedInput);
        if (exactMatch != null) {
            return exactMatch;
        }

        String alias = TYPE_ALIASES.get(normalizedInput);
        if (alias != null) {
            String aliasMatch = normalizedToActual.get(alias);
            if (aliasMatch != null) {
                return aliasMatch;
            }
        }

        String fuzzyMatch = findFuzzyMatch(normalizedInput, normalizedToActual);
        if (fuzzyMatch != null) {
            return fuzzyMatch;
        }

        if (alias != null) {
            return findFuzzyMatch(alias, normalizedToActual);
        }
        return null;
    }

    private static String findFuzzyMatch(String candidate, Map<String, String> normalizedToActual) {
        if (candidate == null || candidate.isBlank()) {
            return null;
        }

        for (Map.Entry<String, String> entry : normalizedToActual.entrySet()) {
            String normalizedActual = entry.getKey();
            if (normalizedActual.contains(candidate) || candidate.contains(normalizedActual)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? null : value.trim()
                .toLowerCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
    }
}
