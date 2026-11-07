package com.doan.core.business.repository;

import com.doan.core.business.entity.RoommatePostImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoommatePostImageRepository extends JpaRepository<RoommatePostImage, Long> {
    List<RoommatePostImage> findByPostIdOrderByDisplayOrderAsc(Long postId);
}
