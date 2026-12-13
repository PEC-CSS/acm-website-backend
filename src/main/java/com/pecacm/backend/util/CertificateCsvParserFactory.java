package com.pecacm.backend.util;

import java.io.InputStream;

import com.pecacm.backend.entities.Event;

public final class CertificateCsvParserFactory {

    private CertificateCsvParserFactory() {
    }

    public static CertificateCsvParser create(InputStream csvStream, Event event) {
        return create(csvStream, event.isTeamEvent(), event.getTeamSize());
    }

    public static CertificateCsvParser create(InputStream csvStream, boolean teamEvent, Integer teamSize) {
        if (teamEvent) {
            return new TeamCertificateCsvParser(csvStream, teamSize);
        }
        return new IndividualCertificateCsvParser(csvStream);
    }
}
