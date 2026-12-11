package com.pecacm.backend.util;

import java.io.InputStream;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.TeamEvent;

public final class CertificateCsvParserFactory {

    private CertificateCsvParserFactory() {
    }

    public static CertificateCsvParser create(InputStream csvStream, Event event) {
        if (event instanceof TeamEvent teamEvent) {
            return new TeamCertificateCsvParser(csvStream, teamEvent.getTeamSize());
        }
        return new IndividualCertificateCsvParser(csvStream);
    }
}
