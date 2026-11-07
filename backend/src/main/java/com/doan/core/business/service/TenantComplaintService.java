package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.complaint.ComplaintResponse;
import com.doan.core.business.dto.tenant.TenantComplaintFilterRequest;
import com.doan.core.business.dto.tenant.TenantComplaintRequest;
import com.doan.core.common.data.PageResponse;

public interface TenantComplaintService {

    // UC 18: Danh sách các khiếu nại của tôi
    PageResponse<ComplaintResponse> getMyComplaints(TenantComplaintFilterRequest filter);

    // UC 18: Gửi phản ánh / khiếu nại sự cố mới
    ComplaintResponse createComplaint(TenantComplaintRequest request);

    // Chi tiết khiếu nại
    ComplaintResponse getComplaintById(Long complaintId);
}
