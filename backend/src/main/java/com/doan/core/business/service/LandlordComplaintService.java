package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.landlord.complaint.ComplaintResponse;
import com.doan.core.business.dto.landlord.complaint.LandlordComplaintFilterRequest;
import com.doan.core.common.data.PageResponse;

public interface LandlordComplaintService {

    PageResponse<ComplaintResponse> getComplaints(LandlordComplaintFilterRequest filter);

    ComplaintResponse getComplaintById(Long complaintId);

    ComplaintResponse handleComplaint(Long complaintId, ComplaintHandleRequest request);
}
