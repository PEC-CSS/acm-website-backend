package com.pecacm.backend.constants;

public class ErrorConstants {
    /* Bean validation messages (used in annotations, so they must be constants) */
    public static final String OFFSET_NOT_NEGATIVE = "offset cannot be < 0";
    public static final String PAGE_SIZE_POSITIVE = "pageSize must be > 0";
    public static final String EVENT_TITLE_REQUIRED = "Event title is required";
    public static final String EVENT_DESCRIPTION_REQUIRED = "Event description is required";
    public static final String EVENT_END_AFTER_START = "Event end date must be after the start date";
    public static final String EVENT_TEAM_SIZE_REQUIRED = "Team event team size is required";
    public static final String EVENT_TEAM_SIZE_POSITIVE = "Team event team size must be greater than 0";
    public static final String EMAIL_SUBJECT_REQUIRED = "Email subject is required";
    public static final String EMAIL_BODY_REQUIRED = "Email body is required";
    public static final String CERTIFICATE_EMAIL_REQUIRED = "Recipient email is required";
    public static final String CERTIFICATE_EMAIL_INVALID_MESSAGE = "Not a valid email address";

    public static final String USER_NOT_FOUND = "User with provided email does not exist";
    public static final String USER_UNAUTHORIZED = "User Unauthorized";
    public static final String USER_NOT_AUTHENTICATED = "User not authenticated";
    public static final String AUTHENTICATED_USER_NOT_FOUND = "Authenticated user not found";
    public static final String QUESTION_NOT_FOUND = "Question does not exist with id : ";
    public static final String ANSWER_NOT_FOUND = "Answer does not exist with id : ";
    public static final String QUESTION_NOT_OWNED = "Question can only be modified by the user who asked it";
    public static final String ANSWER_NOT_OWNED = "Answer can only be modified by the user who wrote it";
    public static final String CONTENT_EMPTY = "Content cannot be blank or empty";
    public static final String USER_NOT_VERIFIED = "Only verified ACM members can use this feature, please verify your email first";
    public static final String QUESTION_ALREADY_UPVOTED = "Question has already been upvoted by this user";
    public static final String QUESTION_NOT_UPVOTED = "Question has not been upvoted by this user";
    public static final String QUESTION_ASKED_TOO_SOON = "Please wait before asking another question, only one question can be asked every ";
    public static final String ANSWER_POSTED_TOO_SOON = "Please wait before posting another answer, only one answer can be posted every ";

    public static final String SKILL_PROFILE_NOT_FOUND = "Skill profile not found";
    public static final String EVENT_NOT_FOUND = "Event not found";
    public static final String TEAM_NOT_FOUND = "Team not found";
    public static final String TEAM_REQUEST_NOT_FOUND = "Team request not found";
    public static final String TEAM_NAME_EXISTS = "A team with this name already exists for this hackathon";
    public static final String TEAM_FULL = "Team is already full";
    public static final String TEAM_NOT_OPEN = "Team is not accepting new members";
    public static final String HACKATHON_ALREADY_STARTED = "Hackathon has already started or ended and is no longer accepting team changes";
    public static final String ALREADY_IN_HACKATHON_TEAM = "User is already in a team for this hackathon";
    public static final String NOT_TEAM_LEAD = "Only the team lead can perform this action";
    public static final String NOT_TEAM_MEMBER = "User is not a member of this team";
    public static final String LEAD_CANNOT_LEAVE = "Team lead cannot leave the team; disband the team instead";
    public static final String PENDING_REQUEST_EXISTS = "A pending request or invitation already exists";
    public static final String REQUEST_NOT_PENDING = "This request has already been processed";
    public static final String REQUEST_ACTION_FORBIDDEN = "You are not authorized to act on this request";

    /* Certificate automation errors */
    public static final String EVENT_NOT_FOUND_BY_ID = EVENT_NOT_FOUND + " with id: ";
    public static final String NO_CERTIFICATES_FOR_EVENT = "No certificates found for this event.";
    public static final String NO_PARTICIPANTS_FOR_EVENT = "No registered participants found for this event.";
    public static final String CERTIFICATE_ALREADY_EXISTS = "A certificate already exists for %s in this event.";
    public static final String CERTIFICATE_NOT_FOUND = "Certificate does not exist with id: ";
    public static final String CERTIFICATE_TYPE_MISMATCH = "Certificate request type must match the certificate and event type";
    public static final String MASS_MAIL_IN_PROGRESS = "Mass mailing is already in progress for this event. Wait until it finishes before trying again.";
    public static final String TEAM_SYNC_REQUIRES_CSV = "Team events must be issued through the CSV upload so the team name is known.";
    public static final String CSV_DUPLICATE_EMAILS = "CSV contains duplicate recipient email(s): ";
    public static final String EVENT_HAS_CERTIFICATES = "Event has certificates and cannot be deleted. Delete its certificates first.";
    public static final String EVENT_DELETE_FAILED = "Event cannot be deleted because related records still reference it.";
    public static final String TEMPLATE_IN_USE = "Template is attached to an event and cannot be deleted. Detach it first.";
    public static final String TEMPLATE_NOT_FOUND = "Template does not exist with id: ";
    public static final String TEMPLATE_INVALID_PDF = "Template must be a valid PDF file.";
    public static final String TEMPLATE_MISSING_RECIPIENT_NAME = "Template PDF must contain a 'recipient_name' form field.";
    public static final String TEMPLATE_TOO_LARGE = "Template PDF is larger than the allowed size.";
    public static final String PHOTO_URL_NOT_PUBLIC_HTTPS = "Photo URL must be a public HTTPS URL.";
    public static final String PHOTO_URL_TOO_LONG = "Photo URL is too long.";
    public static final String PHOTO_TOO_LARGE = "Photo is larger than the allowed size.";
    public static final String MAIL_CREDENTIALS_MISSING = "Cannot send certificates: Gmail SMTP credentials are not configured. Set SMTP_EMAIL and SMTP_PASSWORD (app password).";

    public static final String CERTIFICATE_NAME_REQUIRED = "Recipient name is required";
    public static final String CERTIFICATE_EMAIL_INVALID = "Not a valid email address: ";
    public static final String CSV_INDIVIDUAL_COLUMNS_REQUIRED = "Expected at least Name, Email";
    public static final String CSV_TEAM_COLUMNS_REQUIRED = "Expected Team Name, Member Names, Emails";
    public static final String CSV_READ_FAILED = "Unable to read CSV: ";
    public static final String CSV_INVALID_ROWS = "CSV contains %d invalid row(s)";
    public static final String CSV_NO_CERTIFICATE_ROWS = "CSV did not contain any certificate rows";
    public static final String CSV_ROW_PREFIX = "Row ";

    public static final String TEAM_NAME_REQUIRED = "Team name is required";
    public static final String TEAM_MEMBERS_EMPTY = "Team '%s' has no member names";
    public static final String TEAM_MEMBER_EMAIL_MISMATCH = "Team '%s' has %d member(s) but %d email address(es)";
    public static final String TEAM_SIZE_MISMATCH = "Team '%s' has %d member(s) but this event is configured for teams of %d";
    public static final String TEAM_PHOTO_COUNT_MISMATCH = "Team '%s' has %d photo URL(s) but %d member(s). Provide one photo or one per member";

    public static final String TEMPLATE_NOT_ASSIGNED = "No template assigned to this event. Please upload a PDF template first.";
    public static final String TEMPLATE_PDF_MISSING = "Template PDF file missing or not uploaded.";
    public static final String TEMPLATE_UPLOAD_FAILED = "Template upload failed: ";
    public static final String PDF_PROCESSING_FAILED = "Internal PDF processing error";
    public static final String PHOTO_DOWNLOAD_FAILED = "Photo download failed with HTTP ";
}
