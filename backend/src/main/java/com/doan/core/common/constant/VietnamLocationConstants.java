package com.doan.core.common.constant;

import java.io.InputStream;
import java.util.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.LoggerFactory;

import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;

/**
 * Danh mục Địa chính 2 cấp (Tỉnh / Thành phố và Phường / Xã) của Việt Nam
 * Cập nhật sau sáp nhập theo các Nghị quyết mới nhất của Quốc hội (34 tỉnh/thành phố và 3.321 phường/xã)
 * Nguồn chuẩn: vietnamese-provinces-database (v5.2.0)
 * Nạp động 100% từ classpath JSON (vietnam_provinces.json & vietnam_wards.json)
 */
public final class VietnamLocationConstants {

    private VietnamLocationConstants() {
    }

    public record ProvinceItem(int id, String name, String code, Double lat, Double lng) {
    }

    public record WardItem(int id, int provinceId, String name, Double lat, Double lng) {
    }

    public static final Map<Integer, ProvinceItem> PROVINCES = new LinkedHashMap<>();
    public static final Map<Integer, WardItem> WARDS = new LinkedHashMap<>();
    public static final Map<Integer, List<WardItem>> WARDS_BY_PROVINCE = new LinkedHashMap<>();

    static {
        ObjectMapper mapper = new ObjectMapper();

        // 1. Nạp danh mục 34 Tỉnh / Thành phố sau sáp nhập
        try (InputStream is = VietnamLocationConstants.class.getResourceAsStream("/data/vietnam_provinces.json")) {
            if (is != null) {
                List<ProvinceItem> items = mapper.readValue(is, new TypeReference<List<ProvinceItem>>() {});
                for (ProvinceItem p : items) {
                    PROVINCES.put(p.id(), p);
                }
            } else {
                LoggerFactory.getLogger(VietnamLocationConstants.class)
                        .error("Không tìm thấy file /data/vietnam_provinces.json trong classpath");
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(VietnamLocationConstants.class)
                    .error("Không thể đọc danh mục tỉnh/thành từ vietnam_provinces.json: {}", e.getMessage(), e);
        }

        // 2. Nạp danh mục 3.321 Phường / Xã / Thị trấn sau sáp nhập
        try (InputStream is = VietnamLocationConstants.class.getResourceAsStream("/data/vietnam_wards.json")) {
            if (is != null) {
                List<WardItem> items = mapper.readValue(is, new TypeReference<List<WardItem>>() {});
                for (WardItem w : items) {
                    WARDS.put(w.id(), w);
                    WARDS_BY_PROVINCE.computeIfAbsent(w.provinceId(), k -> new ArrayList<>()).add(w);
                }
            } else {
                LoggerFactory.getLogger(VietnamLocationConstants.class)
                        .error("Không tìm thấy file /data/vietnam_wards.json trong classpath");
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(VietnamLocationConstants.class)
                    .error("Không thể đọc danh mục xã/phường từ vietnam_wards.json: {}", e.getMessage(), e);
        }
    }

    public static String getProvinceName(Integer provinceId) {
        if (provinceId == null)
            return null;
        ProvinceItem p = PROVINCES.get(provinceId);
        return p != null ? p.name() : null;
    }

    public static String getWardName(Integer wardId) {
        if (wardId == null)
            return null;
        WardItem w = WARDS.get(wardId);
        return w != null ? w.name() : null;
    }

    public static List<WardItem> getWardsByProvince(Integer provinceId) {
        if (provinceId == null)
            return Collections.emptyList();
        return WARDS_BY_PROVINCE.getOrDefault(provinceId, Collections.emptyList());
    }

    public static boolean isValidProvince(Integer provinceId) {
        if (provinceId == null)
            return false;
        return PROVINCES.containsKey(provinceId);
    }

    public static boolean isValidWard(Integer wardId) {
        if (wardId == null)
            return false;
        return WARDS.containsKey(wardId);
    }

    public static boolean isValidWardOfProvince(Integer wardId, Integer provinceId) {
        if (wardId == null)
            return false;
        WardItem ward = WARDS.get(wardId);
        if (ward == null)
            return false;
        if (provinceId != null && ward.provinceId() != provinceId) {
            return false;
        }
        return true;
    }

    public static void validateLocation(Integer provinceId, Integer wardId) {
        if (provinceId != null && !isValidProvince(provinceId)) {
            throw new BaseException(
                    ErrorCode.BAD_REQUEST,
                    "Mã tỉnh/thành phố không hợp lệ: " + provinceId);
        }
        if (wardId != null) {
            if (!isValidWard(wardId)) {
                throw new BaseException(
                        ErrorCode.BAD_REQUEST,
                        "Mã phường/xã không hợp lệ: " + wardId);
            }
            if (provinceId != null && !isValidWardOfProvince(wardId, provinceId)) {
                throw new BaseException(
                        ErrorCode.BAD_REQUEST,
                        "Mã phường/xã (" + wardId + ") không thuộc tỉnh/thành phố (" + provinceId + ")");
            }
        }
    }

    public static String formatAddress(String addressDetail, Integer wardId, Integer provinceId) {
        StringBuilder sb = new StringBuilder();
        if (addressDetail != null && !addressDetail.isBlank()) {
            sb.append(addressDetail.trim());
        }
        String ward = getWardName(wardId);
        if (ward != null && !ward.isBlank()) {
            if (sb.length() > 0)
                sb.append(", ");
            sb.append(ward);
        }
        String prov = getProvinceName(provinceId);
        if (prov != null && !prov.isBlank()) {
            if (sb.length() > 0)
                sb.append(", ");
            sb.append(prov);
        }
        return sb.toString();
    }
}
