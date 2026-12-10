package com.pecacm.backend.constants;

public class ErrorConstants {
    public static final String USER_NOT_FOUND = "User with provided email does not exist";
    public static final String USER_UNAUTHORIZED = "User Unauthorized";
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
}
