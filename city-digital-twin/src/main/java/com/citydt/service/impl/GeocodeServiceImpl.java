package com.citydt.service.impl;

import com.citydt.model.dto.ReverseGeocodeDto;
import com.citydt.service.GeocodeService;
import com.citydt.util.ChineseTextUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class GeocodeServiceImpl implements GeocodeService {

    /** zh-Hans：明确要求简体中文，避免 zh 返回「區」等繁体地名 */
    private static final String REVERSE_URL =
            "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%s&longitude=%s&localityLanguage=zh-Hans";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public ReverseGeocodeDto reverseGeocode(double lng, double lat) {
        try {
            String url = String.format(REVERSE_URL,
                    URLEncoder.encode(String.valueOf(lat), StandardCharsets.UTF_8),
                    URLEncoder.encode(String.valueOf(lng), StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return fallbackAddress(lat, lng);
            }
            JsonNode root = objectMapper.readTree(response.body());
            String city = normalize(textOrEmpty(root, "city"));
            String locality = normalize(textOrEmpty(root, "locality"));
            String province = normalize(textOrEmpty(root, "principalSubdivision"));
            String district = firstNonEmpty(locality, province);
            String address = buildAddress(city, district, lat, lng);
            ReverseGeocodeDto dto = new ReverseGeocodeDto();
            dto.setAddress(address);
            dto.setCity(city);
            dto.setDistrict(district);
            return dto;
        } catch (Exception e) {
            return fallbackAddress(lat, lng);
        }
    }

    private ReverseGeocodeDto fallbackAddress(double lat, double lng) {
        ReverseGeocodeDto dto = new ReverseGeocodeDto();
        dto.setAddress(String.format("位置（%.4f, %.4f）", lat, lng));
        dto.setCity("");
        dto.setDistrict("");
        return dto;
    }

    private String buildAddress(String city, String district, double lat, double lng) {
        StringBuilder sb = new StringBuilder();
        if (!city.isEmpty()) sb.append(city);
        if (!district.isEmpty() && !district.equals(city)) {
            if (!sb.isEmpty()) sb.append(" · ");
            sb.append(district);
        }
        if (sb.isEmpty()) {
            return String.format("位置（%.4f, %.4f）", lat, lng);
        }
        return sb.toString();
    }

    private String normalize(String text) {
        return ChineseTextUtils.toSimplifiedPlaceName(text);
    }

    private String textOrEmpty(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return "";
        }
        return node.get(field).asText("").trim();
    }

    private String firstNonEmpty(String... values) {
        for (String v : values) {
            if (v != null && !v.isEmpty()) return v;
        }
        return "";
    }
}
