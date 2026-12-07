package com.smartplacement.jobapplication;

import java.time.LocalDate;

public interface ApplicationAnalyticsRow {

    LocalDate getApplicationDate();

    ApplicationStatus getStatus();

    long getApplicationCount();
}
