package com.doan.core.business.scheduler;

import com.doan.core.business.entity.Invoice;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceOverdueScheduler {

    private final InvoiceRepository invoiceRepository;

    /**
     * Tự động quét và chuyển các hóa đơn UNPAID / PARTIALLY_PAID đã quá hạn nộp sang OVERDUE.
     * Chạy mỗi ngày lúc 00:05 AM (cron = "0 5 0 * * ?")
     */
    @Scheduled(cron = "0 5 0 * * ?")
    @Transactional
    public void markOverdueInvoices() {
        LocalDate today = LocalDate.now();
        log.info("Bắt đầu tiến trình kiểm tra hóa đơn quá hạn tại ngày: {}", today);

        List<Invoice> overdueInvoices = invoiceRepository.findByStatusInAndDueDateBefore(
                List.of(InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID), today);

        if (overdueInvoices.isEmpty()) {
            log.info("Không có hóa đơn nào quá hạn cần chuyển trạng thái.");
            return;
        }

        for (Invoice invoice : overdueInvoices) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
        }

        invoiceRepository.saveAll(overdueInvoices);
        log.info("Đã chuyển {} hóa đơn quá hạn sang trạng thái OVERDUE.", overdueInvoices.size());
    }
}
