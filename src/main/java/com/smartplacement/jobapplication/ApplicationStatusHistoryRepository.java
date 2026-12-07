package com.smartplacement.jobapplication;

import java.util.List;
import org.springframework.data.repository.Repository;

public interface ApplicationStatusHistoryRepository extends Repository<ApplicationStatusHistory, Long> {

    ApplicationStatusHistory save(ApplicationStatusHistory history);

    List<ApplicationStatusHistory> findAllByApplication_IdOrderByChangedAtAscIdAsc(Long applicationId);

    List<ApplicationStatusHistory> findAllByApplication_IdInOrderByChangedAtAscIdAsc(
            List<Long> applicationIds);
}
