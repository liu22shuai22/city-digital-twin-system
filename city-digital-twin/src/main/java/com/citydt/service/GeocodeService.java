package com.citydt.service;

import com.citydt.model.dto.ReverseGeocodeDto;

public interface GeocodeService {
    ReverseGeocodeDto reverseGeocode(double lng, double lat);
}
