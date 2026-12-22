package com.sprintsync.dto;

import com.sprintsync.dto.Dtos.UserDto;
import java.time.LocalDateTime;
import java.util.List;

public final class PeerEvaluationDtos {
    private PeerEvaluationDtos() {}

    public record RatingInput(Long rateeId, int effort, int quality, int communication, int reliability, String comment) {}
    public record SaveRequest(List<RatingInput> ratings) {}
    public record ExistingRating(int effort, int quality, int communication, int reliability, String comment) {}
    public record TeammateRating(UserDto teammate, ExistingRating rating) {}
    public record MineResponse(Long sprintId, String sprintName, List<TeammateRating> teammates) {}
    public record RatingDetail(UserDto rater, UserDto ratee, int effort, int quality, int communication,
                               int reliability, String comment, LocalDateTime updatedAt) {}
    public record MemberAverage(UserDto member, Double effortAverage, Double qualityAverage,
                                Double communicationAverage, Double reliabilityAverage, Double overallAverage,
                                Double peerScorePercent, int raterCount, List<String> receivedComments,
                                List<RatingDetail> ratings) {}
    public record RaterSubmission(UserDto member, int submittedCount, int expectedCount, boolean complete) {}
    public record SummaryResponse(Long sprintId, Long teamId, int completedSprintsCount,
                                  int submittedCount, int expectedSubmissions,
                                  List<RaterSubmission> submissionStatus, List<MemberAverage> members) {}
}
