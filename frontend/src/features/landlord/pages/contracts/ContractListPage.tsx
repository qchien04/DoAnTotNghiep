import React, { useState } from 'react';
import {
  useContracts,
  useCreateContract,
  useAmendContract,
  useTerminateContract,
} from '@/shared/hooks';
import {
  RentalContract,
  CreateContractDto,
  AmendContractDto,
  TerminateContractDto,
  ContractStatus,
} from '@/shared/types/landlord';
import { ContractFilter } from './components/ContractFilter';
import { ContractTable } from './components/ContractTable';
import { CreateContractModal } from './components/CreateContractModal';
import { AmendContractModal } from './components/AmendContractModal';
import { TerminateContractModal } from './components/TerminateContractModal';
import { ContractDetailModal } from './components/ContractDetailModal';

export const ContractListPage: React.FC = () => {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [statusFilter, setStatusFilter] = useState<ContractStatus | 'ALL'>('ALL');
  const [keyword, setKeyword] = useState('');

  const { pageInfo: contractsPageInfo, isLoading } = useContracts({
    page,
    size,
    status: statusFilter,
    keyword,
  });
  const { createContract, isCreating } = useCreateContract();
  const { amendContract, isAmending } = useAmendContract();
  const { terminateContract, isTerminating } = useTerminateContract();

  // Modals state
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [amendModalOpen, setAmendModalOpen] = useState(false);
  const [terminateModalOpen, setTerminateModalOpen] = useState(false);
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [selectedContract, setSelectedContract] = useState<RentalContract | null>(null);

  const handleOpenDetail = (contract: RentalContract) => {
    setSelectedContract(contract);
    setDetailModalOpen(true);
  };

  const handleOpenAmend = (contract: RentalContract) => {
    setSelectedContract(contract);
    setAmendModalOpen(true);
  };

  const handleOpenTerminate = (contract: RentalContract) => {
    setSelectedContract(contract);
    setTerminateModalOpen(true);
  };

  const handleCreateSubmit = async (values: CreateContractDto) => {
    try {
      await createContract(values);
      setCreateModalOpen(false);
    } catch {
      // Handled in mutation hook
    }
  };

  const handleAmendSubmit = async (contractId: number | string, dto: AmendContractDto) => {
    try {
      await amendContract({ id: contractId, dto });
      setAmendModalOpen(false);
    } catch {
      // Handled in mutation hook
    }
  };

  const handleTerminateSubmit = async (contractId: string | number, dto: TerminateContractDto) => {
    try {
      await terminateContract({ id: contractId, dto });
      setTerminateModalOpen(false);
    } catch {
      // Handled in mutation hook
    }
  };

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* Filter with integrated CTA */}

      <ContractFilter
        keyword={keyword}
        onKeywordChange={(k) => {
          setKeyword(k);
          setPage(0);
        }}
        statusFilter={statusFilter}
        onStatusFilterChange={(s) => {
          setStatusFilter(s);
          setPage(0);
        }}
        onOpenCreate={() => setCreateModalOpen(true)}
      />

      {/* Table */}
      <ContractTable
        pageInfo={contractsPageInfo}
        isLoading={isLoading}
        onPageChange={(p, s) => {
          setPage(p);
          setSize(s);
        }}
        onOpenDetail={handleOpenDetail}
        onOpenAmend={handleOpenAmend}
        onOpenTerminate={handleOpenTerminate}
      />

      {/* Create Modal */}
      <CreateContractModal
        open={createModalOpen}
        confirmLoading={isCreating}
        onCancel={() => setCreateModalOpen(false)}
        onSubmit={handleCreateSubmit}
      />

      {/* Amend / Clone Version Modal */}
      <AmendContractModal
        open={amendModalOpen}
        contract={selectedContract}
        confirmLoading={isAmending}
        onCancel={() => setAmendModalOpen(false)}
        onSubmit={handleAmendSubmit}
      />

      {/* Terminate Modal */}
      <TerminateContractModal
        open={terminateModalOpen}
        contract={selectedContract}
        confirmLoading={isTerminating}
        onCancel={() => setTerminateModalOpen(false)}
        onSubmit={handleTerminateSubmit}
      />

      {/* Detail Modal */}
      <ContractDetailModal
        open={detailModalOpen}
        contract={selectedContract}
        onCancel={() => setDetailModalOpen(false)}
        onOpenAmend={handleOpenAmend}
        onOpenTerminate={handleOpenTerminate}
      />
    </div>
  );
};
