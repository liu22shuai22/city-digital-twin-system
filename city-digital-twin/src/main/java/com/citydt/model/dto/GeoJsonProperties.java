package com.citydt.model.dto;

public class GeoJsonProperties {
    private Long id;
    private String osmId;
    private String name;
    private String buildingType;
    private Float height;
    private Integer floorCount;
    private Float area;

    public GeoJsonProperties() {
    }

    public GeoJsonProperties(Long id, String osmId, String name, String buildingType,
                             Float height, Integer floorCount, Float area) {
        this.id = id;
        this.osmId = osmId;
        this.name = name;
        this.buildingType = buildingType;
        this.height = height;
        this.floorCount = floorCount;
        this.area = area;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOsmId() {
        return osmId;
    }

    public void setOsmId(String osmId) {
        this.osmId = osmId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuildingType() {
        return buildingType;
    }

    public void setBuildingType(String buildingType) {
        this.buildingType = buildingType;
    }

    public Float getHeight() {
        return height;
    }

    public void setHeight(Float height) {
        this.height = height;
    }

    public Integer getFloorCount() {
        return floorCount;
    }

    public void setFloorCount(Integer floorCount) {
        this.floorCount = floorCount;
    }

    public Float getArea() {
        return area;
    }

    public void setArea(Float area) {
        this.area = area;
    }
}
