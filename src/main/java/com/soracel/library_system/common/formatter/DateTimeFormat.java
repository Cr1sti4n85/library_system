package com.soracel.library_system.common.formatter;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class DateTimeFormat {
    public String formatDateTimeForUser(
            LocalDateTime date,
            String timeZone
    ) {
        return date
                .atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of(timeZone))
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
