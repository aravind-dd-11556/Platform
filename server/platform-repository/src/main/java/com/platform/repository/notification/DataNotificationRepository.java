package com.platform.repository.notification;

import com.platform.model.entity.DataNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DataNotificationRepository extends JpaRepository<DataNotification, Long> {

    /** Find notifications for a user, ordered by newest first */
    @Query("SELECT n FROM DataNotification n WHERE n.tenantId = :tenantId AND n.bigint01 = :userId " +
           "AND n.status <> :excludeStatus ORDER BY n.createdAt DESC")
    Page<DataNotification> findByRecipient(@Param("tenantId") Long tenantId,
                                           @Param("userId") Long userId,
                                           @Param("excludeStatus") String excludeStatus,
                                           Pageable pageable);

    /** Count unread notifications for a user */
    @Query("SELECT COUNT(n) FROM DataNotification n WHERE n.tenantId = :tenantId AND n.bigint01 = :userId " +
           "AND n.bigint03 = 0 AND n.status <> :excludeStatus")
    long countUnread(@Param("tenantId") Long tenantId,
                     @Param("userId") Long userId,
                     @Param("excludeStatus") String excludeStatus);

    /** Find single notification by ID for a specific user */
    @Query("SELECT n FROM DataNotification n WHERE n.id = :id AND n.tenantId = :tenantId " +
           "AND n.bigint01 = :userId AND n.status <> :excludeStatus")
    Optional<DataNotification> findByIdAndRecipient(@Param("id") Long id,
                                                     @Param("tenantId") Long tenantId,
                                                     @Param("userId") Long userId,
                                                     @Param("excludeStatus") String excludeStatus);

    /** Bulk mark all as read for a user */
    @Modifying
    @Query("UPDATE DataNotification n SET n.bigint03 = 1, n.bigint04 = :readAtEpoch " +
           "WHERE n.tenantId = :tenantId AND n.bigint01 = :userId AND n.bigint03 = 0 " +
           "AND n.status <> :excludeStatus")
    int markAllAsRead(@Param("tenantId") Long tenantId,
                      @Param("userId") Long userId,
                      @Param("readAtEpoch") Long readAtEpoch,
                      @Param("excludeStatus") String excludeStatus);
}
