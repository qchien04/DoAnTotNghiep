package com.doan.core.business.controller.landlord;

import com.doan.core.business.dto.building.BuildingFilterRequest;
import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.building.BuildingResponse;
import com.doan.core.business.service.BuildingService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/landlord/buildings")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")
@Tag(name = "Quản lý tòa nhà", description = "Danh sách, thêm mới, sửa, xóa tòa nhà và thống kê số phòng")
public class LandlordBuildingController {

    private final BuildingService buildingService;

    @GetMapping
    @Operation(summary = "Xem danh sách tòa nhà", description = "Lấy danh sách các tòa nhà kèm số lượng phòng trống/đang ở và tìm kiếm")
    public ResponseEntity<PageResponse<BuildingResponse>> getBuildings(
            @ModelAttribute BuildingFilterRequest filter) {
        PageResponse<BuildingResponse> buildings = buildingService.getBuildings(filter);
        return ResponseEntity.ok(buildings);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết tòa nhà", description = "Lấy thông tin chi tiết một tòa nhà theo ID")
    public ResponseEntity<BuildingResponse> getBuildingById(@PathVariable Long id) {
        BuildingResponse building = buildingService.getBuildingById(id);
        return ResponseEntity.ok(building);
    }

    @PostMapping
    @Operation(summary = "Thêm mới tòa nhà", description = "Tạo mới tòa nhà mới với các thông tin địa chỉ, tiện ích, số tầng")
    public ResponseEntity<BuildingResponse> createBuilding(@Valid @RequestBody BuildingRequest request) {
        BuildingResponse created = buildingService.createBuilding(request);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin tòa nhà", description = "Sửa thông tin tòa nhà (tên, tiện ích chung, quy định, địa chỉ)")
    public ResponseEntity<BuildingResponse> updateBuilding(
            @PathVariable Long id,
            @Valid @RequestBody BuildingRequest request) {
        BuildingResponse updated = buildingService.updateBuilding(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa tòa nhà", description = "Xóa tòa nhà khỏi hệ thống nếu không còn phòng đang có khách thuê")
    public ResponseEntity<Void> deleteBuilding(@PathVariable Long id) {
        buildingService.deleteBuilding(id);
        return ResponseEntity.ok().build();
    }
}
