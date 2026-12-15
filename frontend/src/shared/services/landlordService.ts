import apiClient from './api';
import { PageResponse } from '@/shared/types/api';
import {
  Building,
  CreateBuildingDto,
  UpdateBuildingDto,
  BuildingFilterParams,
  Room,
  CreateRoomDto,
  UpdateRoomDto,
  RoomFilterParams,
  UtilityService,
  CreateServiceDto,
  UpdateServiceDto,
  Tenant,
  LinkableUser,
  CreateTenantDto,
  UpdateTenantDto,
  TenantFilterParams,
  RentalContract,
  CreateContractDto,
  AmendContractDto,
  TerminateContractDto,
  TerminationPreview,
  ContractFilterParams,
  InvoiceResponse,
  CreateInvoiceRequest,
  UpdateInvoiceRequest,
  InvoicePaymentRequest,
  InvoiceRefundRequest,
  InvoiceFilterParams,
  PendingBillingContract,
  PendingBillingFilterParams,
  Complaint,
  UpdateComplaintProgressDto,
  ComplaintFilterParams,
  LandlordDashboardData,
} from '@/shared/types/landlord';

export const landlordService = {
  // 1. Tòa nhà (UC 01 - 04)
  getBuildings: async (params?: BuildingFilterParams): Promise<PageResponse<Building>> => {
    const res = await apiClient.get<PageResponse<Building>>('/api/v1/landlord/buildings', {
      params: {
        keyword: params?.keyword,
        floors: params?.floors,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getBuildingById: async (id: string | number): Promise<Building> => {
    const res = await apiClient.get<Building>(`/api/v1/landlord/buildings/${id}`);
    return res.data;
  },

  createBuilding: async (dto: CreateBuildingDto): Promise<Building> => {
    const res = await apiClient.post<Building>('/api/v1/landlord/buildings', dto);
    return res.data;
  },

  updateBuilding: async (id: string | number, dto: UpdateBuildingDto): Promise<Building> => {
    const res = await apiClient.put<Building>(`/api/v1/landlord/buildings/${id}`, dto);
    return res.data;
  },

  deleteBuilding: async (id: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/landlord/buildings/${id}`);
  },

  // 2. Phòng trọ (UC 05 - 08)
  getRooms: async (params?: RoomFilterParams): Promise<PageResponse<Room>> => {
    const res = await apiClient.get<PageResponse<Room>>('/api/v1/landlord/rooms', {
      params: {
        buildingId: params?.buildingId,
        status: params?.status === 'ALL' ? undefined : params?.status,
        floor: params?.floor,
        keyword: params?.keyword,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getRoomById: async (id: string | number): Promise<Room> => {
    const res = await apiClient.get<Room>(`/api/v1/landlord/rooms/${id}`);
    return res.data;
  },

  createRoom: async (dto: CreateRoomDto): Promise<Room> => {
    const payload = {
      ...dto,
      buildingId: dto.buildingId !== undefined && dto.buildingId !== null ? Number(dto.buildingId) : null,
      floor: Number(dto.floor || 1),
      area: Number(dto.area || 20),
      listedPrice: Number(dto.listedPrice ?? 0),
      standardDeposit: Number(dto.standardDeposit ?? 0),
      maxCapacity: Number(dto.maxCapacity ?? 2),
      serviceIds: dto.serviceIds ? dto.serviceIds.map(Number) : [],
    };
    const res = await apiClient.post<Room>('/api/v1/landlord/rooms', payload);
    return res.data;
  },

  updateRoom: async (id: string | number, dto: UpdateRoomDto): Promise<Room> => {
    const payload = {
      ...dto,
      buildingId: dto.buildingId !== undefined ? (dto.buildingId !== null ? Number(dto.buildingId) : null) : undefined,
      floor: dto.floor ? Number(dto.floor) : undefined,
      area: dto.area ? Number(dto.area) : undefined,
      listedPrice: dto.listedPrice !== undefined ? Number(dto.listedPrice) : undefined,
      standardDeposit: dto.standardDeposit !== undefined ? Number(dto.standardDeposit) : undefined,
      maxCapacity: dto.maxCapacity !== undefined ? Number(dto.maxCapacity) : undefined,
      serviceIds: dto.serviceIds ? dto.serviceIds.map(Number) : undefined,
    };
    const res = await apiClient.put<Room>(`/api/v1/landlord/rooms/${id}`, payload);
    return res.data;
  },

  deleteRoom: async (id: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/landlord/rooms/${id}`);
  },

  postRoom: async (id: string | number): Promise<Room> => {
    const res = await apiClient.post<Room>(`/api/v1/landlord/rooms/${id}/post`);
    return res.data;
  },

  uploadRoomImages: async (
    files: File[]
  ): Promise<
    {
      fileKey: string;
      originalFilename: string;
      watermarkedUrl: string;
      imageHash?: string;
      duplicateWithOtherLandlord?: boolean;
      duplicateWarningMessage?: string;
    }[]
  > => {
    const formData = new FormData();
    files.forEach((file) => formData.append('files', file));
    const res = await apiClient.post('/api/v1/landlord/rooms/upload-images', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data || [];
  },

  // 3. Dịch vụ tiện ích (UC 09 - 12)
  getServices: async (): Promise<UtilityService[]> => {
    const res = await apiClient.get<UtilityService[]>('/api/v1/landlord/services');
    return res.data;
  },

  createService: async (dto: CreateServiceDto): Promise<UtilityService> => {
    const res = await apiClient.post<UtilityService>('/api/v1/landlord/services', dto);
    return res.data;
  },

  updateService: async (id: string | number, dto: UpdateServiceDto): Promise<UtilityService> => {
    const res = await apiClient.put<UtilityService>(`/api/v1/landlord/services/${id}`, dto);
    return res.data;
  },

  deleteService: async (id: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/landlord/services/${id}`);
  },

  // 4. Khách thuê (UC 13 - 17)
  getTenants: async (params?: TenantFilterParams): Promise<PageResponse<Tenant>> => {
    const res = await apiClient.get<PageResponse<Tenant>>('/api/v1/landlord/tenants', {
      params: {
        buildingId: params?.buildingId,
        roomId: params?.roomId,
        keyword: params?.keyword,
        linkStatus: params?.linkStatus === 'ALL' ? undefined : params?.linkStatus,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getTenantById: async (id: string | number): Promise<Tenant> => {
    const res = await apiClient.get<Tenant>(`/api/v1/landlord/tenants/${id}`);
    return res.data;
  },

  getTenantContracts: async (id: string | number): Promise<RentalContract[]> => {
    const res = await apiClient.get<RentalContract[]>(`/api/v1/landlord/tenants/${id}/contracts`);
    return res.data;
  },

  createTenant: async (dto: CreateTenantDto): Promise<Tenant> => {
    const res = await apiClient.post<Tenant>('/api/v1/landlord/tenants', dto);
    return res.data;
  },

  updateTenant: async (id: string | number, dto: UpdateTenantDto): Promise<Tenant> => {
    const res = await apiClient.put<Tenant>(`/api/v1/landlord/tenants/${id}`, dto);
    return res.data;
  },

  deleteTenant: async (id: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/landlord/tenants/${id}`);
  },

  removeTenantFromContract: async (id: string | number, contractId: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/landlord/contracts/${contractId}/tenants/${id}`);
  },

  addTenantToContract: async (tenantId: string | number, contractId: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/landlord/contracts/${contractId}/tenants/${tenantId}`);
  },

  searchLinkableUsers: async (keyword: string, page = 0, size = 8): Promise<PageResponse<LinkableUser>> => {
    const res = await apiClient.get<PageResponse<LinkableUser>>('/api/v1/landlord/tenants/linkable-users', {
      params: { keyword, page, size },
    });
    return res.data;
  },

  inviteTenantLink: async (
    tenantId: string | number,
    payload: { userId?: string | number; searchKeyword?: string }
  ): Promise<void> => {
    await apiClient.post<void>(`/api/v1/landlord/tenants/${tenantId}/invite-link`, payload);
  },

  cancelTenantInvitation: async (tenantId: string | number): Promise<void> => {
    await apiClient.delete<void>(
      `/api/v1/landlord/tenants/${tenantId}/cancel-invitation`
    );
  },

  // 5. Hợp đồng thuê phòng (UC 18 - 21)
  getContracts: async (params?: ContractFilterParams): Promise<PageResponse<RentalContract>> => {
    const res = await apiClient.get<PageResponse<RentalContract>>('/api/v1/landlord/contracts', {
      params: {
        buildingId: params?.buildingId,
        tenantId: params?.tenantId,
        status: params?.status === 'ALL' ? undefined : params?.status,
        keyword: params?.keyword,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getContractById: async (id: string | number): Promise<RentalContract> => {
    const res = await apiClient.get<RentalContract>(`/api/v1/landlord/contracts/${id}`);
    return res.data;
  },

  getContractHistory: async (id: string | number): Promise<RentalContract[]> => {
    const res = await apiClient.get<RentalContract[]>(`/api/v1/landlord/contracts/${id}/history`);
    return res.data;
  },

  createContract: async (dto: CreateContractDto): Promise<RentalContract> => {
    const payload = {
      roomId: Number(dto.roomId),
      representativeTenantId: Number(dto.representativeTenantId),
      tenantIds: dto.tenantIds ? dto.tenantIds.map(Number) : undefined,
      startDate: dto.startDate,
      endDate: dto.endDate,
      rentPrice: Number(dto.rentPrice ?? 0),
      depositAmount: Number(dto.depositAmount ?? 0),
      paymentCycleDay: Number(dto.paymentCycleDay ?? 5),
      termsAndConditions: dto.termsAndConditions,
      services: dto.services?.map((s) => ({
        serviceId: Number(s.serviceId),
        initialIndex: Number(s.initialIndex || 0),
        appliedUnitPrice: s.appliedUnitPrice !== undefined ? Number(s.appliedUnitPrice) : undefined,
      })),
    };
    const res = await apiClient.post<RentalContract>('/api/v1/landlord/contracts', payload);
    return res.data;
  },

  amendContract: async (id: string | number, dto: AmendContractDto): Promise<RentalContract> => {
    const payload = {
      startDate: dto.startDate,
      endDate: dto.endDate,
      rentPrice: Number(dto.rentPrice),
      termsAndConditions: dto.termsAndConditions,
      amendmentReason: dto.amendmentReason,
      services: dto.services?.map((s) => ({
        contractServiceId: s.contractServiceId !== undefined ? Number(s.contractServiceId) : undefined,
        serviceId: s.serviceId !== undefined ? Number(s.serviceId) : undefined,
        appliedUnitPrice: s.appliedUnitPrice !== undefined ? Number(s.appliedUnitPrice) : undefined,
        initialIndex: s.initialIndex !== undefined ? Number(s.initialIndex) : undefined,
      })),
    };
    const res = await apiClient.post<RentalContract>(`/api/v1/landlord/contracts/${id}/amend`, payload);
    return res.data;
  },

  getTerminationPreview: async (id: string | number): Promise<TerminationPreview> => {
    const res = await apiClient.get<TerminationPreview>(
      `/api/v1/landlord/contracts/${id}/termination-preview`
    );
    return res.data;
  },

  terminateContract: async (
    id: string | number,
    dto: TerminateContractDto
  ): Promise<InvoiceResponse> => {
    const res = await apiClient.post<InvoiceResponse>(
      `/api/v1/landlord/contracts/${id}/terminate`,
      dto
    );
    return res.data;
  },

  // 6. Hóa đơn (UC 22 - 26)
  getInvoices: async (params?: InvoiceFilterParams): Promise<PageResponse<InvoiceResponse>> => {
    const res = await apiClient.get<PageResponse<InvoiceResponse>>('/api/v1/landlord/invoices', {
      params: {
        buildingId: params?.buildingId,
        billingPeriod: params?.billingPeriod === 'ALL' ? undefined : params?.billingPeriod,
        invoiceType: params?.invoiceType === 'ALL' ? undefined : params?.invoiceType,
        status: params?.status === 'ALL' ? undefined : params?.status,
        keyword: params?.keyword,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getPendingBillingContracts: async (
    params?: PendingBillingFilterParams
  ): Promise<PendingBillingContract[]> => {
    const res = await apiClient.get<PendingBillingContract[]>(
      '/api/v1/landlord/invoices/pending-contracts',
      {
        params: {
          billingPeriod: params?.billingPeriod,
          keyword: params?.keyword?.trim() || undefined,
        },
      }
    );
    return res.data;
  },

  getInvoiceById: async (id: string | number): Promise<InvoiceResponse> => {
    const res = await apiClient.get<InvoiceResponse>(`/api/v1/landlord/invoices/${id}`);
    return res.data;
  },

  createInvoice: async (dto: CreateInvoiceRequest): Promise<InvoiceResponse> => {
    const res = await apiClient.post<InvoiceResponse>('/api/v1/landlord/invoices', dto);
    return res.data;
  },

  publishInvoice: async (id: string | number): Promise<InvoiceResponse> => {
    const res = await apiClient.put<InvoiceResponse>(`/api/v1/landlord/invoices/${id}/publish`);
    return res.data;
  },

  updateInvoice: async (id: string | number, dto: UpdateInvoiceRequest): Promise<InvoiceResponse> => {
    const res = await apiClient.put<InvoiceResponse>(`/api/v1/landlord/invoices/${id}`, dto);
    return res.data;
  },

  cancelInvoice: async (id: string | number, cancelReason: string): Promise<InvoiceResponse> => {
    const res = await apiClient.post<InvoiceResponse>(`/api/v1/landlord/invoices/${id}/cancel`, { cancelReason });
    return res.data;
  },

  confirmPayment: async (id: string | number, dto: InvoicePaymentRequest): Promise<InvoiceResponse> => {
    const res = await apiClient.post<InvoiceResponse>(`/api/v1/landlord/invoices/${id}/payment`, dto);
    return res.data;
  },

  confirmRefund: async (id: string | number, dto?: InvoiceRefundRequest): Promise<InvoiceResponse> => {
    const res = await apiClient.post<InvoiceResponse>(
      `/api/v1/landlord/invoices/${id}/confirm-refund`,
      dto ?? {}
    );
    return res.data;
  },

  // 7. Khiếu nại (UC 27 - 28)
  getComplaints: async (params?: ComplaintFilterParams): Promise<PageResponse<Complaint>> => {
    const res = await apiClient.get<PageResponse<Complaint>>('/api/v1/landlord/complaints', {
      params: {
        buildingId: params?.buildingId,
        status: params?.status === 'ALL' ? undefined : params?.status,
        keyword: params?.keyword,
        page: params?.page,
        size: params?.size,
        sortBy: params?.sortBy,
        sortDirection: params?.sortDirection,
      },
    });
    return res.data;
  },

  getComplaintById: async (id: string | number): Promise<Complaint> => {
    const res = await apiClient.get<Complaint>(`/api/v1/landlord/complaints/${id}`);
    return res.data;
  },

  updateComplaintProgress: async (
    id: string | number,
    dto: UpdateComplaintProgressDto
  ): Promise<Complaint> => {
    const payload = {
      status: dto.status,
      resolutionNote: dto.resolutionNote || '',
    };
    const res = await apiClient.put<Complaint>(
      `/api/v1/landlord/complaints/${id}/handle`,
      payload
    );
    return res.data;
  },

  // 8. Dashboard (UC 29)
  getDashboardData: async (): Promise<LandlordDashboardData> => {
    const res = await apiClient.get<LandlordDashboardData>('/api/v1/landlord/dashboard');
    return res.data;
  },
};
