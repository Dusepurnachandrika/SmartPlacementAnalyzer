ALTER TABLE `application_status_history`
    DROP CHECK `ck_application_status_history_from_status`,
    DROP CHECK `ck_application_status_history_to_status`,
    ADD CONSTRAINT `ck_application_status_history_from_status`
        CHECK (`from_status` IS NULL OR `from_status` IN (
            'PENDING', 'APPLIED', 'ASSESSMENT', 'INTERVIEW',
            'SHORTLISTED', 'REJECTED', 'OFFER', 'WITHDRAWN'
        )),
    ADD CONSTRAINT `ck_application_status_history_to_status`
        CHECK (`to_status` IN (
            'PENDING', 'APPLIED', 'ASSESSMENT', 'INTERVIEW',
            'SHORTLISTED', 'REJECTED', 'OFFER', 'WITHDRAWN'
        ));
