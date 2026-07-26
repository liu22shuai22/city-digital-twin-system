package com.citydt.util;

/**
 * 中文地名用字规范化（兜底：第三方逆地理偶发返回繁体）。
 */
public final class ChineseTextUtils {

    private ChineseTextUtils() {
    }

    public static String toSimplifiedPlaceName(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text
                .replace('區', '区')
                .replace('縣', '县')
                .replace('鎮', '镇')
                .replace('鄉', '乡')
                .replace('東', '东')
                .replace('門', '门')
                .replace('廣', '广')
                .replace('灣', '湾')
                .replace('島', '岛')
                .replace('橋', '桥')
                .replace('嶺', '岭')
                .replace('莊', '庄')
                .replace('營', '营')
                .replace('場', '场')
                .replace('園', '园')
                .replace('興', '兴')
                .replace('無', '无')
                .replace('陽', '阳')
                .replace('陰', '阴')
                .replace('馬', '马')
                .replace('龍', '龙')
                .replace('鳳', '凤')
                .replace('國', '国')
                .replace('孫', '孙')
                .replace('遼', '辽')
                .replace('臺', '台');
    }
}
