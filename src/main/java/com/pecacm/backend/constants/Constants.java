package com.pecacm.backend.constants;

public class Constants {
    public static final String UPDATE_SUCCESS = "Successfully Updated";

    /* Cooldown between two posts by the same user, to prevent spam */
    public static final int QUESTION_COOLDOWN_MINUTES = 60;
    public static final int ANSWER_COOLDOWN_MINUTES = 2;

    /* Authorization Constants */
    public static final String OR = " or ";
    public static final String HAS_ROLE_ADMIN = "hasRole('Admin')";
    public static final String HAS_ROLE_CORE = "hasRole('Core')";
    public static final String HAS_ROLE_EB = "hasRole('ExecutiveBody')";
    public static final String HAS_ROLE_IB = "hasRole('ImplementationBody')";
    public static final String HAS_ROLE_MEMBER = "hasRole('Member')";
    public static final String HAS_ROLE_ANONYMOUS = "hasRole('ANONYMOUS')";
    public static final String HAS_ROLE_CORE_AND_ABOVE = HAS_ROLE_ADMIN + OR + HAS_ROLE_CORE;
    public static final String HAS_ROLE_EB_AND_ABOVE = HAS_ROLE_CORE_AND_ABOVE + OR + HAS_ROLE_EB;
    public static final String HAS_ROLE_IB_AND_ABOVE = HAS_ROLE_EB_AND_ABOVE + OR + HAS_ROLE_IB;
    public static final String HAS_ROLE_MEMBER_AND_ABOVE = HAS_ROLE_IB_AND_ABOVE + OR + HAS_ROLE_MEMBER;
    public static final String HAS_ANY_ROLE = HAS_ROLE_MEMBER_AND_ABOVE + OR + HAS_ROLE_ANONYMOUS;

    /* Certificate automation constants */
    public static final String CERTIFICATE_EMAIL_SUBJECT = "Your Certificate for ";
    public static final String CERTIFICATE_EMAIL_BODY =
            "Dear %s,\n\nPlease find your certificate for %s attached.\n\nBest regards,\nACM Team";
    public static final String CERTIFICATE_ATTACHMENT_PREFIX = "Certificate_";
    public static final String CERTIFICATE_DEFAULT_ATTACHMENT_NAME = "event";

    public static final String CERTIFICATE_IMPORT_SUCCESS = "Queued %d certificate(s).";
    public static final String CERTIFICATE_IMPORT_SKIPPED = " Skipped %d already-sent recipient(s).";
    public static final String CERTIFICATE_SYNC_SUCCESS = "Synced %d new certificate(s) from %d registered participant(s).";
    public static final String MASS_MAIL_STARTED = "Mass mail job started for %d recipients.";
    public static final String MASS_MAIL_RETRY_STARTED = "Retry job started for failed certificates of event %d.";
    public static final int CERTIFICATE_SEND_ERROR_MAX_LENGTH = 1000;

    /* Mass-mail time budget: base + per-certificate allowance, capped at the maximum. */
    public static final long MASS_MAIL_BASE_TIMEOUT_SECONDS = 120;
    public static final long MASS_MAIL_PER_CERTIFICATE_SECONDS = 10;
    public static final long MASS_MAIL_MAX_TIMEOUT_SECONDS = 3600;

    /* Certificate template uploads */
    public static final String TEMPLATE_NAME_PREFIX = "Template for ";
    public static final int TEMPLATE_MAX_BYTES = 10 * 1024 * 1024;

    /* Certificate photos may only be fetched from public HTTPS URLs */
    public static final int PHOTO_MAX_BYTES = 5 * 1024 * 1024;
    public static final String PHOTO_URL_PATTERN = "^https://.+$";

    /* Paging defaults */
    public static final int EVENTS_DEFAULT_PAGE_SIZE = 20;

    /* CSV parsing */
    public static final String CSV_MULTI_VALUE_DELIMITER = ";";
    public static final String CSV_HEADER_NAME = "name";
    public static final String CSV_HEADER_TEAM_NAME = "team name";
    public static final String CSV_HEADER_TEAM = "team";
    public static final String CSV_HEADER_MEMBER_NAME = "member name";
    public static final String CSV_HEADER_MEMBER_NAMES = "member names";

    /* PDF template field names */
    public static final String PDF_FIELD_RECIPIENT_NAME = "recipient_name";
    public static final String PDF_FIELD_EVENT_NAME = "event_name";
    public static final String PDF_FIELD_ISSUE_DATE = "issue_date";
    public static final String PDF_FIELD_CERTIFICATE_TYPE = "certificate_type";
    public static final String PDF_FIELD_TEAM_NAME = "team_name";
    public static final String PDF_FIELD_MEMBER_PHOTO = "member_photo";
}
