package com.citydt.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PublicServiceImplTest {

    private final PublicServiceImpl publicService = new PublicServiceImpl();

    @Test
    void testGetCategoryDescription() {
        // 测试正常入参
        assertEquals("医院", invokeGetCategoryDescription("hospital"));
        assertEquals("学校", invokeGetCategoryDescription("school"));
        assertEquals("公园", invokeGetCategoryDescription("park"));
        assertEquals("超市", invokeGetCategoryDescription("supermarket"));
        assertEquals("健身房", invokeGetCategoryDescription("gym"));
        assertEquals("餐厅", invokeGetCategoryDescription("restaurant"));
        assertEquals("公交站", invokeGetCategoryDescription("bus_stop"));
        assertEquals("地铁站", invokeGetCategoryDescription("metro"));
        assertEquals("消防站", invokeGetCategoryDescription("fire_station"));
        assertEquals("派出所", invokeGetCategoryDescription("police"));

        // 测试大小写敏感性
        assertEquals("医院", invokeGetCategoryDescription("HOSPITAL"));
        assertEquals("医院", invokeGetCategoryDescription("Hospital"));

        // 测试未知分类（返回原值）
        assertEquals("unknown_type", invokeGetCategoryDescription("unknown_type"));

        // 测试边界场景：空字符串
        assertEquals("", invokeGetCategoryDescription(""));

        // 测试边界场景：null
        assertEquals("设施", invokeGetCategoryDescription(null));
    }

    private String invokeGetCategoryDescription(String category) {
        return (String) ReflectionTestUtils.invokeMethod(publicService, "getCategoryDescription", category);
    }
}
