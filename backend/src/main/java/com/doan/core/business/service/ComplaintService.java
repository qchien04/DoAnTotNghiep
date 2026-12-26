package com.doan.core.business.service;

import com.doan.core.business.dto.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.complaint.ComplaintResponse;
import com.doan.core.business.dto.complaint.LandlordComplaintFilterRequest;
import com.doan.core.business.dto.complaint.TenantComplaintFilterRequest;
import com.doan.core.business.dto.complaint.TenantComplaintRequest;
import com.doan.core.common.data.PageResponse;

public interface ComplaintService {

    PageResponse<ComplaintResponse> getComplaints(LandlordComplaintFilterRequest filter);

    ComplaintResponse getComplaintForLandlord(Long complaintId);

    ComplaintResponse handleComplaint(Long complaintId, ComplaintHandleRequest request);

    PageResponse<ComplaintResponse> getMyComplaints(TenantComplaintFilterRequest filter);

    ComplaintResponse createComplaint(TenantComplaintRequest request);

    ComplaintResponse getComplaintForTenant(Long complaintId);

    void deleteComplaint(Long complaintId);
}
