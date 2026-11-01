package com.doan.core.business.scheduler;

import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.repository.RoommatePostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoommatePostScheduler {

    private final RoommatePostRepository postRepository;

    /**
     * Tự động quét và đóng các tin đăng tìm bạn ở ghép đã quá hạn 30 ngày mà không được gia hạn.
     * Chạy mỗi ngày lúc 01:00 AM (cron = "0 0 1 * * ?")
     */
    @Scheduled(cron = "0 0 1 * * ?")
    @Transactional
    public void autoCloseExpiredPosts() {
        LocalDateTime now = LocalDateTime.now();
        log.info("Bắt đầu tiến trình kiểm tra tin đăng ở ghép hết hạn tại: {}", now);

        List<RoommatePost> expiredPosts = postRepository.findByStatusAndExpiresAtBefore(
                RoommatePostStatus.OPEN, now);

        if (expiredPosts.isEmpty()) {
            log.info("Không có bài đăng ở ghép nào hết hạn cần đóng.");
            return;
        }

        for (RoommatePost post : expiredPosts) {
            post.setStatus(RoommatePostStatus.CLOSED);
            log.info("Tự động đóng bài đăng postId={} ('{}') do đã quá hạn 30 ngày (hạn: {})",
                    post.getId(), post.getTitle(), post.getExpiresAt());
        }

        postRepository.saveAll(expiredPosts);
        log.info("Đã đóng thành công {} bài đăng ở ghép hết hạn.", expiredPosts.size());
    }
}
